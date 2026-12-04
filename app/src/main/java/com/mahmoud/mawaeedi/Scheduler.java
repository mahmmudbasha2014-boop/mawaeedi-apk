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
    static PendingIntent pi2(Context c, long id) {
        Intent i = new Intent(c, AlarmReceiver.class).putExtra("id", id);
        i.setData(android.net.Uri.parse("mawaeedi://appt2/" + id));
        return PendingIntent.getBroadcast(c, (int) (id % 100000) + 1000000, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    public static void schedule(Context c, Appt a) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pi(c, a.id));
        am.cancel(pi2(c, a.id));
        if (!a.enabled) return;
        if (a.time <= System.currentTimeMillis() - 60000 && a.repeat == 0) return;
        PendingIntent show = PendingIntent.getActivity(c, 1, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        // setAlarmClock: exact, allowed in Doze, no special permission needed
        long when = Math.max(a.time, System.currentTimeMillis() + 1000);
        try {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, show), pi(c, a.id));
            String can = android.os.Build.VERSION.SDK_INT >= 31 ? String.valueOf(am.canScheduleExactAlarms()) : "n/a";
            AlarmManager.AlarmClockInfo nx = am.getNextAlarmClock();
            Diag.log(c, "اتسجل منبه للموعد '" + a.title + "' الساعة " + new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(new java.util.Date(when)) + " (بعد " + (when - System.currentTimeMillis()) / 1000 + " ث) | دقيق مسموح=" + can + " | النظام شايف منبه جاي=" + (nx != null));
        } catch (Throwable t) {
            Diag.log(c, "alarmClock فشل: " + t.getMessage());
            try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi(c, a.id)); } catch (Throwable t2) { }
        }
        try { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when + 2000, pi2(c, a.id)); }
        catch (Throwable t) { try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when + 2000, pi2(c, a.id)); } catch (Throwable t2) { } }
        GuardService.ensure(c);
    }
    public static void cancel(Context c, long id) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pi(c, id)); am.cancel(pi2(c, id));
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
