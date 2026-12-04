package com.mahmoud.mawaeedi;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.*;

/** Always-on foreground service that keeps its own clock, so alarms still ring if the system drops AlarmManager. */
public class GuardService extends Service {
    Handler h = new Handler(Looper.getMainLooper());
    PowerManager.WakeLock wl;
    Runnable tick = this::doTick;

    public static void ensure(Context c) {
        try { c.startForegroundService(new Intent(c, GuardService.class)); }
        catch (Throwable t) { Diag.log(c, "الحارس ما اشتغلش: " + t.getClass().getSimpleName() + " " + t.getMessage()); }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel("guard", "المواعيد شغالة", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
            PendingIntent open = PendingIntent.getActivity(this, 9, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = new Notification.Builder(this, "guard").setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("مواعيدي شغال").setContentText("بيراقب مواعيدك عشان التنبيه يضرب في وقته")
                .setOngoing(true).setContentIntent(open).build();
            if (Build.VERSION.SDK_INT >= 34) startForeground(88, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(88, n);
        } catch (Throwable t) { Diag.log(this, "الحارس startForeground: " + t.getClass().getSimpleName() + " " + t.getMessage()); }
        Diag.log(this, "الحارس شغال");
        h.removeCallbacks(tick);
        h.post(tick);
        return START_STICKY;
    }

    void early(Appt a, long now) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel("early", "تنبيه مبكر", NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(ch);
            long mins = Math.max(1, (a.time - now + 30000) / 60000);
            PendingIntent open = PendingIntent.getActivity(this, 10, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = new Notification.Builder(this, "early").setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("بعد " + mins + " دقيقة: " + (a.title.isEmpty() ? "موعد" : a.title))
                .setContentText(a.notes.isEmpty() ? "موعدك قرّب" : a.notes)
                .setAutoCancel(true).setContentIntent(open).build();
            nm.notify((int) (a.id % 100000) + 5000, n);
            Diag.log(this, "تنبيه مبكر: " + a.title + " بعد " + mins + " د");
        } catch (Throwable t) { Diag.log(this, "التنبيه المبكر فشل: " + t.getMessage()); }
    }

    void ring(Appt a, String why) {
        Diag.log(this, "الحارس: " + why + " (" + a.title + ")");
        try { startForegroundService(new Intent(this, RingService.class).putExtra("id", a.id).putExtra("src", "guard")); }
        catch (Throwable t) { Diag.log(this, "الحارس: فشل تشغيل الرنين " + t.getMessage()); }
    }

    void doTick() {
        long now = System.currentTimeMillis();
        long next = Long.MAX_VALUE;
        for (Appt a : Appt.all(this)) {
            if (a.snoozeAt > 0) {
                if (now >= a.snoozeAt) { a.snoozeAt = 0; Appt.put(this, a); ring(a, "انتهت الغفوة"); }
                else next = Math.min(next, a.snoozeAt);
            }
            if (!a.enabled) continue;
            if (a.early > 0) {
                long et = a.time - a.early * 60000L;
                String key = "early_" + a.id + "_" + a.time;
                if (now >= et && now < a.time - 5000 && Appt.sp(this).getLong(key, 0) == 0) {
                    Appt.sp(this).edit().putLong(key, now).commit();
                    early(a, now);
                } else if (now < et) next = Math.min(next, et);
            }
            if (a.time <= now + 800 && a.time > now - 90000) ring(a, "وقت الموعد وصل");
            else if (a.time > now) next = Math.min(next, a.time);
        }
        if (next == Long.MAX_VALUE) {
            h.postDelayed(() -> {
                long t = System.currentTimeMillis();
                boolean any = false;
                for (Appt a : Appt.all(this)) if ((a.enabled && a.time > t) || a.snoozeAt > t) any = true;
                if (any) doTick(); else { Diag.log(this, "الحارس وقف (مفيش مواعيد جاية)"); stopSelf(); }
            }, 5000);
            return;
        }
        long wait = next - now;
        try {
            if (wait < 25000) { if (wl == null) wl = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mawaeedi:guard"); if (!wl.isHeld()) wl.acquire(40000L); }
        } catch (Throwable t) { }
        h.postDelayed(tick, wait < 20000 ? Math.max(200, Math.min(wait, 1000)) : Math.min(wait - 15000, 30000));
    }

    @Override public void onDestroy() {
        h.removeCallbacks(tick);
        try { if (wl != null && wl.isHeld()) wl.release(); } catch (Throwable t) { }
        super.onDestroy();
    }
}
