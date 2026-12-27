package io.github.dombisa.clock;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.os.*;
import android.view.*;
import java.io.*;
import java.lang.Process; // not android.os.Process

public class ClockService extends Service {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private ClockView view;
    private volatile Process sampler;

    private final BroadcastReceiver tick = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { if (view != null) view.invalidate(); }
    };

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("clock", 0); }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("c", "Clock", NotificationManager.IMPORTANCE_MIN));
        startForeground(1, new Notification.Builder(this, "c").setContentTitle("Adaptive Clock")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm).build());
        wm = getSystemService(WindowManager.class);
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK); // once a minute
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(tick, f);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        remove();
        new Thread(() -> {
            if (!android.provider.Settings.canDrawOverlays(this)) grantOverlay();
            ui.post(this::show);
        }).start();
        return START_STICKY;
    }

    private void grantOverlay() {
        try {
            new ProcessBuilder("su", "0", "sh", "-c",
                    "appops set " + getPackageName() + " SYSTEM_ALERT_WINDOW allow").start().waitFor();
        } catch (Exception e) { status("su: " + e.getMessage()); }
    }

    private void show() {
        remove();
        SharedPreferences s = prefs(this);
        int corner = s.getInt("corner", 1); // 0 TL, 1 TR, 2 BL, 3 BR
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-2, -2,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = (corner < 2 ? Gravity.TOP : Gravity.BOTTOM) | (corner % 2 == 0 ? Gravity.LEFT : Gravity.RIGHT);
        lp.x = 30;
        lp.y = 20;
        ClockView v = new ClockView(this, s.getInt("size", 48));
        try { wm.addView(v, lp); } catch (Exception e) { status("Нет разрешения на оверлей: " + e.getMessage()); return; }
        view = v;
        v.postDelayed(() -> startSampler(v, corner < 2), 500);
    }

    /** Samples a strip next to the digits, so the clock never measures itself. */
    private void startSampler(ClockView v, boolean top) {
        if (v != view) return;
        int[] at = new int[2];
        v.getLocationOnScreen(at);
        int h = v.getHeight() / 2;
        int y = top ? at[1] + v.getHeight() + 2 : at[1] - h - 2;
        String cmd = "CLASSPATH='" + getPackageCodePath() + "' exec app_process /system/bin "
                + Sampler.class.getName() + " " + at[0] + " " + y + " " + (at[0] + v.getWidth()) + " " + (y + h);
        try {
            Process p = new ProcessBuilder("su", "0", "sh", "-c", cmd).redirectErrorStream(true).start();
            sampler = p;
            new Thread(() -> read(p, v)).start();
        } catch (Exception e) { status("su: " + e.getMessage()); }
    }

    private void read(Process p, ClockView v) {
        String error = "замер остановился";
        try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            for (String line; (line = in.readLine()) != null; ) {
                try {
                    float luma = Float.parseFloat(line.trim());
                    status("замер работает, яркость " + luma);
                    ui.post(() -> v.setLuma(luma));
                } catch (NumberFormatException e) { error = line; }
            }
        } catch (IOException e) { error = e.getMessage(); }
        if (p == sampler) status(error);
    }

    private void status(String s) { prefs(this).edit().putString("status", s).apply(); }

    private void remove() {
        Process p = sampler;
        sampler = null;
        if (p != null) p.destroy(); // closes stdin, the root helper exits
        if (view != null) { wm.removeView(view); view = null; }
    }

    @Override public void onDestroy() {
        remove();
        unregisterReceiver(tick);
    }
}
