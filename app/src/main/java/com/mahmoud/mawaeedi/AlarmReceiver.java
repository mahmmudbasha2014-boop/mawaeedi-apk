package com.mahmoud.mawaeedi;

import android.app.*;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Appt.sp(c).edit().putLong("last_fire", System.currentTimeMillis()).commit();
        long id = i.getLongExtra("id", -1);
        Diag.log(c, "المنبه وصل للتطبيق (id " + (id % 10000) + ")");
        Appt a = Appt.get(c, id);
        if (a == null) { Diag.log(c, "الموعد مش موجود"); return; }
        try {
            c.startForegroundService(new Intent(c, RingService.class).putExtra("id", id));
            Diag.log(c, "اتبعت أمر تشغيل الخدمة");
        } catch (Throwable t) {
            Diag.log(c, "فشل تشغيل الخدمة: " + t.getClass().getSimpleName() + " " + t.getMessage() + " . بجرب إشعار بديل");
            fallback(c, a, id);
        }
    }

    static void fallback(Context c, Appt a, long id) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            Uri snd = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            NotificationChannel ch = new NotificationChannel("ring_fb", "تنبيه المواعيد (بديل)", NotificationManager.IMPORTANCE_HIGH);
            ch.setSound(snd, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
            ch.enableVibration(true);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
            Intent full = new Intent(c, RingActivity.class).putExtra("id", id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent fpi = PendingIntent.getActivity(c, 2, full, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = new Notification.Builder(c, "ring_fb").setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(a.title.isEmpty() ? "موعد" : a.title)
                .setContentText(a.notes.isEmpty() ? "حان وقت موعدك" : a.notes)
                .setCategory(Notification.CATEGORY_ALARM).setContentIntent(fpi).setFullScreenIntent(fpi, true).setAutoCancel(true).build();
            nm.notify(78, n);
            Diag.log(c, "اتعرض الإشعار البديل");
        } catch (Throwable t2) { Diag.log(c, "فشل الإشعار البديل: " + t2.getMessage()); }
    }
}
