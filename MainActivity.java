package com.example.tappilot;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.widget.*;

public class MainActivity extends Activity {
  private LinearLayout root;
  private EditText interval, repeat;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    SharedPreferences p = getSharedPreferences("s", MODE_PRIVATE);
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    int d = (int) (20 * getResources().getDisplayMetrics().density);
    root.setPadding(d, d * 2, d, d);
    text(getString(R.string.app_name), 30);
    text("1. Turn on the service under Installed apps.\n2. Show the controls.\n3. Drag the targets, then press ▶.", 16);
    button("Open accessibility settings", () ->
        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    text("Delay between actions (ms, at least 40)", 14);
    interval = number(p.getInt("interval", 500));
    text("Number of rounds (0 = until stopped)", 14);
    repeat = number(p.getInt("repeat", 0));
    button("Save and show controls", () -> {
      if (value(interval, 500) < 40) {
        interval.setText("40");
        Toast.makeText(this, "Under 40 ms isn't allowed, so it's set to 40", Toast.LENGTH_LONG).show();
        return;
      }
      save();
      if (ClickService.instance == null) {
        Toast.makeText(this, "Turn on the accessibility service first", Toast.LENGTH_LONG).show();
      } else {
        ClickService.instance.showControls();
        moveTaskToBack(true);
      }
    });
    ScrollView s = new ScrollView(this);
    s.setBackgroundColor(Color.rgb(27, 20, 56));
    s.addView(root);
    setContentView(s);
  }

  @Override protected void onPause() { save(); super.onPause(); }

  private void save() {
    getSharedPreferences("s", MODE_PRIVATE).edit()
        .putInt("interval", Math.max(40, value(interval, 500)))
        .putInt("repeat", value(repeat, 0)).apply();
  }
  private int value(EditText e, int def) {
    try { return Integer.parseInt(e.getText().toString()); }
    catch (NumberFormatException x) { return def; }
  }
  private void text(String s, int size) {
    TextView t = new TextView(this);
    t.setText(s); t.setTextSize(size); t.setTextColor(Color.WHITE);
    t.setPadding(0, 24, 0, 12);
    root.addView(t);
  }
  private EditText number(int v) {
    EditText e = new EditText(this);
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setTextColor(Color.WHITE);
    e.setText(String.valueOf(v));
    root.addView(e);
    return e;
  }
  private void button(String s, Runnable r) {
    Button x = new Button(this);
    x.setText(s); x.setAllCaps(false);
    x.setOnClickListener(v -> r.run());
    root.addView(x);
  }
}
