package io.github.dombisa.clock;

import android.content.*;

public class Boot extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()) && ClockService.prefs(c).getBoolean("on", false))
            c.startForegroundService(new Intent(c, ClockService.class));
    }
}
