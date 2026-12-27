package io.github.dombisa.clock;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

public class Main extends Activity {
    private static final String[] CORNERS = {"слева сверху", "справа сверху", "слева снизу", "справа снизу"};
    private LinearLayout box;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        setContentView(box);
        SharedPreferences s = ClockService.prefs(this);
        add("Включить часы", () -> { s.edit().putBoolean("on", true).apply(); restart(); });
        add("Выключить часы", () -> {
            s.edit().putBoolean("on", false).apply();
            stopService(new Intent(this, ClockService.class));
        });
        add("Переместить в другой угол", () -> {
            int c = (s.getInt("corner", 1) + 1) % 4;
            s.edit().putInt("corner", c).apply();
            Toast.makeText(this, CORNERS[c], Toast.LENGTH_SHORT).show();
            restart();
        });
        add("Размер +", () -> resize(8));
        add("Размер −", () -> resize(-8));
        add("Статус замера", () -> Toast.makeText(this, s.getString("status", "нет данных"), Toast.LENGTH_LONG).show());
    }

    private void resize(int d) {
        SharedPreferences s = ClockService.prefs(this);
        s.edit().putInt("size", Math.max(24, Math.min(160, s.getInt("size", 48) + d))).apply();
        restart();
    }

    private void restart() {
        if (ClockService.prefs(this).getBoolean("on", false))
            startForegroundService(new Intent(this, ClockService.class));
    }

    private void add(String text, Runnable r) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> r.run());
        box.addView(b, new LinearLayout.LayoutParams(600, -2));
    }
}
