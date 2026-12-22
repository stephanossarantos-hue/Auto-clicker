package com.example.tappilot;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
  private static final int BG = 0xFF111114, CARD = 0xFF1E1E23, RED = 0xFFFF3B30, GREY = 0xFFB0B0B8;
  private final Typeface black = Typeface.create("sans-serif-black", Typeface.NORMAL);
  private final Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);

  @Override protected void onCreate(Bundle b) {
    setTheme(android.R.style.Theme_DeviceDefault_NoActionBar); // removes the top label
    super.onCreate(b);
    getWindow().setStatusBarColor(BG);
    getWindow().setNavigationBarColor(BG);

    LinearLayout root = column();
    root.setPadding(dp(24), dp(24), dp(24), dp(24));
    root.setFitsSystemWindows(true);

    LinearLayout top = new LinearLayout(this);
    top.setGravity(Gravity.CENTER_VERTICAL);
    top.addView(label("NeClicker", 36, Color.WHITE, black), new LinearLayout.LayoutParams(0, -2, 1));
    TextView gear = label("\u2699\uFE0E", 28, Color.WHITE, bold);
    gear.setGravity(Gravity.CENTER);
    gear.setBackground(shape(CARD, 28));
    gear.setContentDescription("Settings");
    gear.setOnClickListener(v -> showSettings());
    top.addView(gear, dp(56), dp(56));
    root.addView(top);
    root.addView(label("Automatic taps and swipes", 16, GREY, bold));

    LinearLayout card = column();
    card.setPadding(dp(20), dp(10), dp(20), dp(10));
    card.setBackground(shape(CARD, 22));
    step(card, "1", "Turn on NeClicker in accessibility settings");
    step(card, "2", "Show the controls");
    step(card, "3", "Drag the targets, then press \u25B6\uFE0E");
    space(root, card, 28);

    space(root, button("Show controls", RED, () -> {
      if (ClickService.instance == null) {
        Toast.makeText(this, "Turn on the accessibility service first", Toast.LENGTH_LONG).show();
      } else {
        ClickService.instance.showControls();
        moveTaskToBack(true);
      }
    }), 28);
    space(root, button("Accessibility settings", CARD, () ->
        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))), 12);

    ScrollView scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    scroll.setBackgroundColor(BG);
    scroll.addView(root);
    setContentView(scroll);
  }

  private void showSettings() {
    SharedPreferences p = getSharedPreferences("s", MODE_PRIVATE);
    LinearLayout box = column();
    box.setPadding(dp(24), dp(8), dp(24), 0);
    EditText interval = field(box, "Click speed in ms (40 is fastest)", p.getInt("interval", 500));
    EditText repeat = field(box, "Number of rounds (0 = until stopped)", p.getInt("repeat", 0));
    AlertDialog d = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        .setTitle("Settings")
        .setView(box)
        .setPositiveButton("Save", null)
        .setNegativeButton("Cancel", null)
        .create();
    d.show();
    d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
      int ms = value(interval, 0);
      if (ms < 40) { interval.setError("40 ms or more"); return; }
      p.edit().putInt("interval", ms).putInt("repeat", value(repeat, 0)).apply();
      d.dismiss();
    });
  }

  private EditText field(LinearLayout box, String name, int current) {
    box.addView(label(name, 15, Color.WHITE, bold));
    EditText e = new EditText(box.getContext());
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setTextColor(Color.WHITE);
    e.setTypeface(bold);
    e.setText(String.valueOf(current));
    box.addView(e);
    return e;
  }

  private int value(EditText e, int def) {
    try { return Integer.parseInt(e.getText().toString()); }
    catch (NumberFormatException x) { return def; }
  }

  private void step(LinearLayout card, String number, String words) {
    LinearLayout row = new LinearLayout(this);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(0, dp(10), 0, dp(10));
    TextView n = label(number, 15, Color.WHITE, black);
    n.setGravity(Gravity.CENTER);
    n.setBackground(shape(RED, 16));
    row.addView(n, dp(32), dp(32));
    TextView t = label(words, 17, Color.WHITE, bold);
    t.setPadding(dp(14), 0, 0, 0);
    row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    card.addView(row);
  }

  private TextView button(String words, int color, Runnable r) {
    TextView t = label(words, 18, Color.WHITE, black);
    t.setGravity(Gravity.CENTER);
    t.setPadding(dp(16), dp(18), dp(16), dp(18));
    t.setBackground(shape(color, 18));
    t.setOnClickListener(v -> r.run());
    return t;
  }

  private TextView label(String words, int size, int color, Typeface face) {
    TextView t = new TextView(this);
    t.setText(words); t.setTextSize(size); t.setTextColor(color); t.setTypeface(face);
    return t;
  }

  private void space(LinearLayout parent, View child, int above) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.topMargin = dp(above);
    parent.addView(child, p);
  }

  private LinearLayout column() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }

  private GradientDrawable shape(int fill, int radius) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(fill);
    g.setCornerRadius(dp(radius));
    return g;
  }

  private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
