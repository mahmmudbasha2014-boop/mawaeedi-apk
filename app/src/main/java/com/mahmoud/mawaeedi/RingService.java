package com.mahmoud.mawaeedi;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.net.Uri;
import android.os.*;

public class RingService extends Service {
    static final String CH = "ring";
    MediaPlayer mp;
    Vibrator vib;
    PowerManager.WakeLock wl;
    long curId = -1;
    Handler h = new Handler(Looper.getMainLooper());
    Runnable autoStop = () -> stopSelf();

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        String act = in == null ? null : in.getAction();
        if ("STOP".equals(act)) { finishRing(); return START_NOT_STICKY; }
        if ("SNOOZE".equals(act)) {
            long id = in.getLongExtra("id", -1);
            Appt a = Appt.get(this, id);
            if (a != null) {
                Appt s = a;
                int mins = in.getIntExtra("min", 10);
                long t = System.currentTimeMillis() + mins * 60000L;
                a.snoozeAt = t; Appt.put(this, a); GuardService.ensure(this);
                Diag.log(this, "غفوة " + mins + " دقيقة");
                AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
                PendingIntent show = PendingIntent.getActivity(this, 1, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
                try { am.setAlarmClock(new AlarmManager.AlarmClockInfo(t, show), Scheduler.pi(this, id)); }
                catch (Throwable e) { try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, Scheduler.pi(this, id)); } catch (Throwable e2) { } }
            }
            finishRing();
            return START_NOT_STICKY;
        }
        long id = in == null ? -1 : in.getLongExtra("id", -1);
        Appt a = Appt.get(this, id);
        if (a == null) { Diag.log(this, "الخدمة: الموعد مش موجود"); stopSelf(); return START_NOT_STICKY; }
        long nowT = System.currentTimeMillis();
        long lastR = Appt.sp(this).getLong("ring_" + id, 0);
        if (nowT - lastR < 40000L) { Diag.log(this, "تجاهل تشغيل مكرر (مسار تاني رنّ فعلاً)"); if (curId == -1) {
                try {
                    NotificationChannel c0 = new NotificationChannel("guard", "المواعيد شغالة", NotificationManager.IMPORTANCE_LOW);
                    ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c0);
                    startForeground(79, new Notification.Builder(this, "guard").setSmallIcon(R.drawable.ic_stat).setContentTitle("مواعيدي").build());
                } catch (Throwable t) { }
                stopSelf();
            }
            return START_NOT_STICKY; }
        Appt.sp(this).edit().putLong("ring_" + id, nowT).commit();
        curId = id;
        Diag.log(this, "الخدمة بدأت" + (in.getStringExtra("src") != null ? " (من الحارس)" : ""));
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        NotificationChannel ch = new NotificationChannel(CH, "تنبيه المواعيد", NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);

        Intent full = new Intent(this, RingActivity.class).putExtra("id", id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent fpi = PendingIntent.getActivity(this, 2, full, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop = PendingIntent.getService(this, 3, new Intent(this, RingService.class).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent snooze = PendingIntent.getService(this, 4, new Intent(this, RingService.class).setAction("SNOOZE").putExtra("id", id), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n;
        try {
          n = new Notification.Builder(this, CH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(a.title.isEmpty() ? "موعد" : a.title)
                .setContentText(a.notes.isEmpty() ? "حان وقت موعدك" : a.notes)
                .setCategory(Notification.CATEGORY_ALARM)
                .setOngoing(true)
                .setContentIntent(fpi)
                .setFullScreenIntent(fpi, true)
                .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_stat), "إيقاف", stop).build())
                .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_stat), "غفوة ١٠ دقائق", snooze).build())
                .build();
        } catch (Throwable t) {
          n = new Notification.Builder(this, CH).setSmallIcon(R.drawable.ic_stat).setContentTitle(a.title.isEmpty() ? "موعد" : a.title).setContentIntent(fpi).setFullScreenIntent(fpi, true).build();
        }
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(77, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            else startForeground(77, n);
            Diag.log(this, "الإشعار ظهر (إشعارات مفعّلة: " + nm.areNotificationsEnabled() + ")");
        } catch (Throwable t) {
            Diag.log(this, "فشل startForeground: " + t.getClass().getSimpleName() + " " + t.getMessage());
        }

        // also try opening the ring screen directly (works when app allowed to show over lock screen)
        try { startActivity(full); Diag.log(this, "فتحت شاشة التنبيه"); } catch (Throwable e) { Diag.log(this, "شاشة التنبيه ما اتفتحتش: " + e.getMessage()); }

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mawaeedi:ring");
        wl.acquire(3 * 60000L);

        try {
            PowerManager.WakeLock sc = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP | PowerManager.ON_AFTER_RELEASE, "mawaeedi:screen");
            sc.acquire(20000L);
            Diag.log(this, "صحّيت الشاشة");
        } catch (Throwable t) { Diag.log(this, "تصحية الشاشة فشلت: " + t.getMessage()); }
        play(a);
        // reschedule or disable
        if (a.time <= System.currentTimeMillis() + 60000L) Appt.advance(this, a);
        Appt fresh = Appt.get(this, id);
        if (fresh != null) Scheduler.schedule(this, fresh);
        h.removeCallbacks(autoStop);
        h.postDelayed(autoStop, 2 * 60000L);
        return START_NOT_STICKY;
    }

    void play(Appt a) {
        Uri u = null;
        try { if (!a.sound.isEmpty()) u = Uri.parse(a.sound); } catch (Exception e) { }
        if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        boolean ok = tryPlay(u);
        if (!ok) ok = tryPlay(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
        if (!ok) ok = tryPlay(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE));
        if (!ok) ok = tryPlay(Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.alarm_fallback));
        Diag.log(this, ok ? "الصوت اشتغل" : "الصوت فشل");
        if (!ok) AlarmReceiver.fallback(this, a, a.id);
        try { AudioManager am0 = (AudioManager) getSystemService(AUDIO_SERVICE); Diag.log(this, "مستوى صوت المنبه " + am0.getStreamVolume(AudioManager.STREAM_ALARM) + "/" + am0.getStreamMaxVolume(AudioManager.STREAM_ALARM)); } catch (Throwable t) { }
        vib = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        try { if (vib != null) vib.vibrate(VibrationEffect.createWaveform(new long[]{0, 700, 500}, 0)); } catch (Throwable t) { }
    }

    boolean tryPlay(Uri u) {
        try {
            if (mp != null) { mp.release(); mp = null; }
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            mp.setDataSource(this, u);
            mp.setLooping(true);
            mp.prepare();
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            int max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM);
            if (am.getStreamVolume(AudioManager.STREAM_ALARM) < max * 0.6) am.setStreamVolume(AudioManager.STREAM_ALARM, (int) Math.ceil(max * 0.7), 0);
            mp.start();
            return true;
        } catch (Throwable e) {
            Diag.log(this, "مشغّل الصوت: " + e.getClass().getSimpleName() + " " + e.getMessage());
            try { if (mp != null) mp.release(); } catch (Exception x) { }
            mp = null;
            return false;
        }
    }

    void finishRing() {
        sendBroadcast(new Intent("com.mahmoud.mawaeedi.CLOSE").setPackage(getPackageName()));
        stopSelf();
    }

    @Override public void onDestroy() {
        h.removeCallbacks(autoStop);
        try { if (mp != null) { mp.stop(); mp.release(); } } catch (Exception e) { }
        try { if (vib != null) vib.cancel(); } catch (Exception e) { }
        try { if (wl != null && wl.isHeld()) wl.release(); } catch (Exception e) { }
        sendBroadcast(new Intent("com.mahmoud.mawaeedi.CLOSE").setPackage(getPackageName()));
        super.onDestroy();
    }
}
