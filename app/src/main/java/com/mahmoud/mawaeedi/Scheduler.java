package com.mahmoud.mawaeedi;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

public class Scheduler {
    static PendingIntent pi(Context c, long id) {
        Intent i = new Intent(c, AlarmReceiver.class).putExtra("id", id);
        i.setData(android.net.Uri.parse("mawaeedi://appt/" + id));
        return PendingIntent.getBroadcast(c, (int) (id % 100000), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    public static void schedule(Context c, Appt a) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pi(c, a.id));
        if (!a.enabled) return;
        if (a.time <= System.currentTimeMillis() - 60000 && a.repeat == 0) return;
        PendingIntent show = PendingIntent.getActivity(c, 1, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        // setAlarmClock: exact, allowed in Doze, no special permission needed
        long when = Math.max(a.time, System.currentTimeMillis() + 1000);
        try {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, show), pi(c, a.id));
        } catch (Throwable t) {
            try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi(c, a.id)); } catch (Throwable t2) { }
        }
    }
    public static void cancel(Context c, long id) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pi(c, id));
    }
    public static void rescheduleAll(Context c) {
        long now = System.currentTimeMillis();
        for (Appt a : Appt.all(c)) {
            if (a.enabled && a.time < now - 5 * 60000L) {
                // missed while phone was off
                if (a.repeat != 0) Appt.advance(c, a);
                else { a.enabled = false; Appt.put(c, a); continue; }
            }
            schedule(c, a);
        }
    }
}
