package com.mahmoud.mawaeedi;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class PermActivity extends Activity {
    LinearLayout box;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFFF4F7F6);
        sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 30), Ui.dp(this, 16), Ui.dp(this, 30));
        sv.addView(box);
        setContentView(sv);
        if (Build.VERSION.SDK_INT >= 33 && !notifOk(this) && !Appt.sp(this).getBoolean("asked_notif", false)) {
            Appt.sp(this).edit().putBoolean("asked_notif", true).commit();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override protected void onResume() { super.onResume(); render(); }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] r) { render(); }

    // ---- status checks (also used by MainActivity)
    static boolean notifOk(Activity a) {
        NotificationManager nm = (NotificationManager) a.getSystemService(NOTIFICATION_SERVICE);
        return nm.areNotificationsEnabled();
    }
    static boolean fullScreenOk(Activity a) {
        if (Build.VERSION.SDK_INT >= 34) return ((NotificationManager) a.getSystemService(NOTIFICATION_SERVICE)).canUseFullScreenIntent();
        return true;
    }
    static boolean exactOk(Activity a) {
        if (Build.VERSION.SDK_INT >= 31) return ((AlarmManager) a.getSystemService(ALARM_SERVICE)).canScheduleExactAlarms();
        return true;
    }
    static boolean overlayOk(Activity a) { return Settings.canDrawOverlays(a); }
    static boolean batteryOk(Activity a) {
        try { return ((PowerManager) a.getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(a.getPackageName()); }
        catch (Throwable t) { return true; }
    }
    static boolean isMiui() {
        String m = Build.MANUFACTURER.toLowerCase();
        return m.contains("xiaomi") || m.contains("redmi") || m.contains("poco");
    }
    /** Returns the list of missing detectable permissions (Arabic names). */
    static java.util.List<String> missing(Activity a) {
        java.util.List<String> l = new java.util.ArrayList<>();
        if (!notifOk(a)) l.add("الإشعارات");
        if (!fullScreenOk(a)) l.add("الإشعار بملء الشاشة");
        if (!exactOk(a)) l.add("المنبه الدقيق");
        if (!overlayOk(a)) l.add("الظهور فوق التطبيقات");
        if (!batteryOk(a)) l.add("البطارية بدون قيود");
        if (isMiui()) {
            if (!Appt.sp(a).getBoolean("done_autostart", false)) l.add("التشغيل التلقائي (شاومي)");
            if (!Appt.sp(a).getBoolean("done_popup", false)) l.add("النوافذ المنبثقة في الخلفية (شاومي)");
        }
        return l;
    }

    void render() {
        box.removeAllViews();
        TextView h = Ui.text(this, "أذونات التنبيه", 26, 0xFF0B3D3A, true);
        box.addView(h);
        TextView sub = Ui.text(this, "كل إذن هنا محتاجه عشان التنبيه يضرب في وقته والتطبيق مقفول أو الشاشة مقفولة. اضغط الزر قدام كل إذن ناقص.", 14, 0xFF5E6F6C, false);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 14));
        box.addView(sub);

        row("الإشعارات", "من غيرها مفيش تنبيه يظهر خالص.", notifOk(this), () -> {
            if (Build.VERSION.SDK_INT >= 33 && !Appt.sp(this).getBoolean("asked_notif", false)) {
                Appt.sp(this).edit().putBoolean("asked_notif", true).commit();
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            } else open(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        });
        row("الإشعار بملء الشاشة", "عشان شاشة التنبيه تفتح والموبايل مقفول.", fullScreenOk(this), () -> {
            if (Build.VERSION.SDK_INT >= 34) open(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + getPackageName())));
        });
        row("المنبه الدقيق", "عشان التنبيه يضرب في الثانية المظبوطة.", exactOk(this), () -> {
            if (Build.VERSION.SDK_INT >= 31) open(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
        });
        row("الظهور فوق التطبيقات", "عشان شاشة التنبيه تظهر فوق أي تطبيق مفتوح.", overlayOk(this), () ->
            open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
        row("البطارية بدون قيود", "عشان النظام ما يقفلش التطبيق في الخلفية. اختار «بدون قيود».", batteryOk(this), () -> {
            try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); }
            catch (Throwable t) { open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
        });
        if (isMiui()) {
            miuiRow("التشغيل التلقائي (شاومي)", "فعّل «مواعيدي» في القائمة.", "done_autostart", () -> {
                Intent i = new Intent().setComponent(new ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"));
                open(i);
            });
            miuiRow("النوافذ المنبثقة في الخلفية (شاومي)", "افتح «أذونات أخرى» وفعّل «عرض النوافذ المنبثقة أثناء التشغيل في الخلفية» و«الشاشة المقفولة». ولو فيه «توفير البطارية» اختار «بدون قيود».", "done_popup", () -> {
                Intent i = new Intent("miui.intent.action.APP_PERM_EDITOR");
                i.setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity");
                i.putExtra("extra_pkgname", getPackageName());
                open(i);
            });
        }

        Button diag = Ui.button(this, "حالة آخر تنبيه", 0xFFE3EFEC, 0xFF0B3D3A);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
        lp.setMargins(0, Ui.dp(this, 14), 0, 0);
        box.addView(diag, lp);
        diag.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("سجل آخر تنبيه").setMessage(Diag.get(this)).setPositiveButton("تمام", null).show());
        Button back = Ui.button(this, "رجوع", 0xFF0F8B7F, Color.WHITE);
        box.addView(back, lp);
        back.setOnClickListener(v -> finish());
    }

    void open(Intent i) {
        try { startActivity(i); }
        catch (Throwable t) {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
            catch (Throwable t2) { }
        }
    }

    LinearLayout card(String title, String desc, String status, int statusColor) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        c.setBackground(Ui.round(Color.WHITE, 16, this));
        c.setElevation(Ui.dp(this, 2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, Ui.dp(this, 10));
        c.setLayoutParams(lp);
        c.addView(Ui.text(this, title + "   " + status, 17, statusColor, true));
        TextView d = Ui.text(this, desc, 13, 0xFF5E6F6C, false);
        d.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));
        c.addView(d);
        box.addView(c);
        return c;
    }

    void row(String title, String desc, boolean ok, Runnable fix) {
        LinearLayout c = card(title, desc, ok ? "✓ تمام" : "✗ ناقص", ok ? 0xFF0F8B7F : 0xFFC0392B);
        if (!ok) {
            Button bt = Ui.button(this, "اضبطه دلوقتي", 0xFF0F8B7F, Color.WHITE);
            c.addView(bt, new LinearLayout.LayoutParams(-1, Ui.dp(this, 46)));
            bt.setOnClickListener(v -> fix.run());
        }
    }

    void miuiRow(String title, String desc, String key, Runnable fix) {
        boolean done = Appt.sp(this).getBoolean(key, false);
        LinearLayout c = card(title, desc, done ? "✓ اتضبط" : "؟ ماقدرش أتأكد", done ? 0xFF0F8B7F : 0xFFB9770E);
        Button bt = Ui.button(this, "افتح الإعداد", done ? 0xFFE3EFEC : 0xFF0F8B7F, done ? 0xFF0B3D3A : Color.WHITE);
        c.addView(bt, new LinearLayout.LayoutParams(-1, Ui.dp(this, 46)));
        bt.setOnClickListener(v -> {
            fix.run();
            Appt.sp(this).edit().putBoolean(key, true).commit();
        });
    }
}
