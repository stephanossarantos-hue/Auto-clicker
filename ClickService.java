package com.example.tappilot;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.AlertDialog;
import android.text.InputType;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
import java.util.ArrayList;

public class ClickService extends AccessibilityService {
  static ClickService instance;
  private static final int RED = 0xFFFF3B30;
  private WindowManager wm;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final ArrayList<View[]> steps = new ArrayList<>(); // 1 view = tap, 2 = swipe
  private LinearLayout bar;
  private TextView play;
  private boolean running;
  private int run, index, round;

  @Override protected void onServiceConnected() {
    instance = this;
    wm = (WindowManager) getSystemService(WINDOW_SERVICE);
  }
  @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
  @Override public void onInterrupt() { stop(); }
  @Override public boolean onUnbind(Intent i) { hideControls(); instance = null; return false; }

  private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

  private WindowManager.LayoutParams params(int x, int y) {
    WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT);
    p.gravity = Gravity.TOP | Gravity.LEFT;
    p.x = x; p.y = y;
    return p;
  }

  private GradientDrawable shape(int fill, int radius) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(fill);
    g.setCornerRadius(dp(radius));
    return g;
  }

  void showControls() {
    if (bar != null) return;
    bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.VERTICAL);
    bar.setBackground(shape(0x80333333, 10)); // dark grey, half transparent
    bar.setPadding(0, dp(2), 0, dp(2));
    WindowManager.LayoutParams p = params(0, dp(180));
    play = item("\u25B6\uFE0E", p, () -> { if (running) stop(); else start(); });
    item("+", p, () -> addStep(1));
    item("\u2195\uFE0E", p, () -> addStep(2));
    item("\u2212", p, this::removeLast);
    item("\u2699\uFE0E", p, () -> {
      stop();
      startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    });
    item("\u2715", p, this::hideControls).setTextColor(RED);
    wm.addView(bar, p);
  }

  // Every button is also a handle: tap to use it, drag to move the whole bar.
  private TextView item(String label, WindowManager.LayoutParams p, Runnable r) {
    TextView t = new TextView(this);
    t.setText(label); t.setTextSize(18); t.setTextColor(Color.WHITE);
    t.setGravity(Gravity.CENTER);
    bar.addView(t, dp(36), dp(34));
    drag(t, bar, p, r);
    return t;
  }

  private void drag(View handle, View window, WindowManager.LayoutParams p, Runnable tap) {
    float[] s = new float[5]; // start x, y, window x, y, moved
    int slop = ViewConfiguration.get(this).getScaledTouchSlop();
    handle.setOnTouchListener((v, e) -> {
      if (e.getAction() == MotionEvent.ACTION_DOWN) {
        s[0] = e.getRawX(); s[1] = e.getRawY(); s[2] = p.x; s[3] = p.y; s[4] = 0;
      } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
        if (Math.hypot(e.getRawX() - s[0], e.getRawY() - s[1]) > slop) s[4] = 1;
        if (s[4] == 0) return true;
        p.x = (int) (s[2] + e.getRawX() - s[0]);
        p.y = (int) (s[3] + e.getRawY() - s[1]);
        wm.updateViewLayout(window, p);
      } else if (e.getAction() == MotionEvent.ACTION_UP && s[4] == 0 && tap != null) {
        tap.run();
      }
      return true;
    });
  }

  private void addStep(int points) {
    if (running) return;
    View[] step = new View[points];
    int n = steps.size() + 1;
    for (int i = 0; i < points; i++) {
      TextView t = new TextView(this);
      t.setText(points == 1 ? "" + n : n + (i == 0 ? "a" : "b"));
      t.setTextSize(14); t.setTextColor(Color.WHITE); t.setGravity(Gravity.CENTER);
      GradientDrawable g = shape(0x80333333, 30);
      g.setStroke(dp(2), points == 1 ? Color.WHITE : RED);
      t.setBackground(g);
      t.setMinWidth(dp(44)); t.setMinHeight(dp(44));
      WindowManager.LayoutParams p = params(dp(150 + (n % 5) * 30), dp(points == 1 ? 250 + (n % 6) * 40 : 400 - i * 130));
      drag(t, t, p, () -> editDelay(step, n));
      wm.addView(t, p);
      step[i] = t;
    }
    step[0].setTag(Math.max(40, getSharedPreferences("s", MODE_PRIVATE).getInt("interval", 500)));
    steps.add(step);
  }

  private void editDelay(View[] step, int n) {
    EditText input = new EditText(new ContextThemeWrapper(this, android.R.style.Theme_DeviceDefault_Dialog_Alert));
    input.setInputType(InputType.TYPE_CLASS_NUMBER);
    input.setText(String.valueOf(step[0].getTag()));
    AlertDialog d = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        .setTitle("Target " + n + ": delay after it (ms)")
        .setView(input)
        .setPositiveButton("Save", null)
        .setNegativeButton("Cancel", null)
        .create();
    d.getWindow().setType(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY);
    d.show();
    d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
      int ms;
      try { ms = Integer.parseInt(input.getText().toString()); }
      catch (NumberFormatException x) { ms = 0; }
      if (ms < 40) {
        input.setError("Not allowed under 40 ms, it could freeze your screen");
        return;
      }
      step[0].setTag(ms);
      d.dismiss();
    });
  }

  private void removeLast() {
    if (running || steps.isEmpty()) return;
    for (View v : steps.remove(steps.size() - 1)) wm.removeView(v);
  }

  private void hideControls() {
    stop();
    while (!steps.isEmpty()) removeLast();
    if (bar != null) wm.removeView(bar);
    bar = null;
  }

  // Targets must let touches through while running, or they swallow their own taps.
  private void setTouchable(boolean on) {
    for (View[] step : steps) for (View v : step) {
      WindowManager.LayoutParams p = (WindowManager.LayoutParams) v.getLayoutParams();
      if (on) p.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
      else p.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
      wm.updateViewLayout(v, p);
    }
  }

  private void start() {
    if (steps.isEmpty()) { Toast.makeText(this, "Add a target with +", Toast.LENGTH_SHORT).show(); return; }
    running = true; index = 0; round = 0;
    play.setText("\u25A0");
    play.setTextColor(RED);
    setTouchable(false);
    int id = ++run;
    handler.postDelayed(() -> next(id), 300);
  }

  private void stop() {
    if (!running) return;
    running = false; run++;
    handler.removeCallbacksAndMessages(null);
    play.setText("\u25B6\uFE0E");
    play.setTextColor(Color.WHITE);
    setTouchable(true);
  }

  private void next(int id) {
    if (!running || id != run) return;
    SharedPreferences s = getSharedPreferences("s", MODE_PRIVATE);
    View[] step = steps.get(index);
    float[] x = new float[step.length], y = new float[step.length];
    for (int i = 0; i < step.length; i++) {
      int[] l = new int[2];
      step[i].getLocationOnScreen(l);
      x[i] = Math.max(0, l[0] + step[i].getWidth() / 2f);
      y[i] = Math.max(0, l[1] + step[i].getHeight() / 2f);
    }
    GestureDescription.Builder builder = new GestureDescription.Builder();
    Path path = new Path();
    path.moveTo(x[0], y[0]);
    if (step.length == 1) {
      builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 40));
    } else {
      // Swipe from a to b (up), lift, then swipe from b back to a (down).
      path.lineTo(x[1], y[1]);
      Path back = new Path();
      back.moveTo(x[1], y[1]);
      back.lineTo(x[0], y[0]);
      builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 300));
      builder.addStroke(new GestureDescription.StrokeDescription(back, 450, 300));
    }
    GestureDescription g = builder.build();
    boolean sent = dispatchGesture(g, new GestureResultCallback() {
      @Override public void onCompleted(GestureDescription d) { after(id, s); }
      @Override public void onCancelled(GestureDescription d) { after(id, s); }
    }, null);
    if (!sent) stop();
  }

  private void after(int id, SharedPreferences s) {
    if (!running || id != run) return;
    int delay = (Integer) steps.get(index)[0].getTag();
    if (++index >= steps.size()) {
      index = 0; round++;
      int max = s.getInt("repeat", 0);
      if (max > 0 && round >= max) { stop(); return; }
    }
    handler.postDelayed(() -> next(id), delay);
  }
}
