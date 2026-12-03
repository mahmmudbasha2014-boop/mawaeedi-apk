package com.mahmoud.mawaeedi;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        long id = i.getLongExtra("id", -1);
        Appt a = Appt.get(c, id);
        if (a == null) return;
        Intent s = new Intent(c, RingService.class).putExtra("id", id);
        c.startForegroundService(s);
    }
}
