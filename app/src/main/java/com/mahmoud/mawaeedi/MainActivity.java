package com.mahmoud.mawaeedi;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    LinearLayout list;
    TextView empty, warn;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { build(b); }
        catch (Throwable t) {
            java.io.StringWriter sw = new java.io.StringWriter();
            t.printStackTrace(new java.io.PrintWriter(sw));
            TextView tv = new TextView(this);
            tv.setPadding(30, 60, 30, 30); tv.setTextSize(12); tv.setTextIsSelectable(true);
            tv.setText("حصل خطأ. صوّر الشاشة دي وابعتها:\n\n" + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + " Android " + android.os.Build.VERSION.RELEASE + "\n" + sw);
            ScrollView sv = new ScrollView(this); sv.addView(tv); setContentView(sv);
        }
    }

    void build(Bundle b) {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFFF4F7F6);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(Ui.dp(this, 22), Ui.dp(this, 34), Ui.dp(this, 22), Ui.dp(this, 22));
        head.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{0xFF0B3D3A, 0xFF14A58F}));
        TextView h1 = Ui.text(this, "مواعيدي", 30, Color.WHITE, true);
        TextView h2 = Ui.text(this, "كل مواعيدك بتنبيه بصوت في وقتها بالظبط", 14, 0xFFDDF3EF, false);
        head.addView(h1); head.addView(h2);
        col.addView(head, new LinearLayout.LayoutParams(-1, -2));

        ScrollView sv = new ScrollView(this);
        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 110));
        warn = Ui.text(this, "", 14, 0xFF7A4B00, false);
        warn.setBackground(Ui.round(0xFFFFE9B8, 14, this));
        warn.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        warn.setVisibility(View.GONE);
        inner.addView(warn);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        inner.addView(list);
        empty = Ui.text(this, "لا توجد مواعيد بعد\nاضغط + لإضافة أول موعد", 18, 0xFF7B8A87, false);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(0, Ui.dp(this, 80), 0, 0);
        inner.addView(empty);
        sv.addView(inner);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        bar.setPadding(Ui.dp(this, 18), 0, Ui.dp(this, 18), Ui.dp(this, 18));
        Button add = Ui.button(this, "+  موعد جديد", 0xFF0F8B7F, Color.WHITE);
        add.setElevation(Ui.dp(this, 6));
        bar.addView(add, new LinearLayout.LayoutParams(-1, Ui.dp(this, 58)));
        TextView test = Ui.text(this, "تجربة التنبيه بعد ١٠ ثواني", 14, 0xFF0F8B7F, true);
        test.setGravity(Gravity.CENTER);
        test.setPadding(0, Ui.dp(this, 10), 0, 0);
        bar.addView(test);
        root.addView(bar, bp);
        add.setOnClickListener(v -> startActivity(new Intent(this, EditActivity.class)));
        test.setOnClickListener(v -> {
            Appt a = new Appt();
            a.id = System.currentTimeMillis();
            a.title = "تجربة التنبيه";
            a.notes = "لو سمعت الصوت يبقى التنبيه شغال";
            a.time = System.currentTimeMillis() + 10000;
            Appt.put(this, a);
            Scheduler.schedule(this, a);
            Toast.makeText(this, "هيرن بعد ١٠ ثواني. اقفل الشاشة لو عايز تجرب وهي مقفولة", Toast.LENGTH_LONG).show();
            refresh();
        });
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(root);

        android.content.SharedPreferences sp = Appt.sp(this);
        if (!sp.getBoolean("intro", false)) {
            sp.edit().putBoolean("intro", true).commit();
            new android.app.AlertDialog.Builder(this).setTitle("عشان التنبيه يشتغل في معاده")
                .setMessage("١) اسمح بالإشعارات.\n٢) اضغط «ضبط البطارية» ووافق على «بدون قيود».\n٣) في موبايل شاومي: فعّل «التشغيل التلقائي» للتطبيق.\n\nبعدها جرّب زر «تجربة التنبيه بعد ١٠ ثواني».")
                .setPositiveButton("ضبط البطارية", (dd, w) -> { askBattery(); })
                .setNegativeButton("لاحقاً", null).show();
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    void refresh() {
        Scheduler.rescheduleAll(this);
        List<Appt> l = Appt.all(this);
        Collections.sort(l, (x, y) -> {
            if (x.enabled != y.enabled) return x.enabled ? -1 : 1;
            return Long.compare(x.time, y.time);
        });
        list.removeAllViews();
        empty.setVisibility(l.isEmpty() ? View.VISIBLE : View.GONE);
        for (Appt a : l) list.addView(card(a));
        checkWarn();
    }

    void checkWarn() {
        StringBuilder sb = new StringBuilder();
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (!nm.areNotificationsEnabled()) sb.append("• الإشعارات مقفولة. فعّلها من إعدادات التطبيق عشان التنبيه يظهر.\n");
        if (Build.VERSION.SDK_INT >= 34 && !nm.canUseFullScreenIntent()) sb.append("• فعّل «الإشعارات بملء الشاشة» عشان شاشة التنبيه تظهر والموبايل مقفول.\n");
        if (Build.MANUFACTURER.toLowerCase().contains("xiaomi") || Build.MANUFACTURER.toLowerCase().contains("redmi") || Build.MANUFACTURER.toLowerCase().contains("poco"))
            sb.append("• موبايل شاومي: فعّل «التشغيل التلقائي» وخلي توفير البطارية «بدون قيود» للتطبيق. اضغط هنا.");
        try {
            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
            if (!pm.isIgnoringBatteryOptimizations(getPackageName())) sb.append("• البطارية: اضغط هنا واختار «بدون قيود» عشان النظام ما يوقفش التنبيه.\n");
        } catch (Exception e) { }
        if (sb.length() == 0) { warn.setVisibility(View.GONE); return; }
        warn.setText(sb.toString().trim());
        warn.setVisibility(View.VISIBLE);
        warn.setOnClickListener(v -> openFix());
    }

    void askBattery() {
        try {
            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
            if (!pm.isIgnoringBatteryOptimizations(getPackageName()))
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
        } catch (Exception e) { }
    }

    void openFix() {
        askBattery();
        try {
            Intent i = new Intent();
            i.setComponent(new ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"));
            startActivity(i);
            Toast.makeText(this, "فعّل «مواعيدي» في القائمة، وبعدها خلّي البطارية بدون قيود", Toast.LENGTH_LONG).show();
            return;
        } catch (Exception e) { }
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        } catch (Exception e) { }
    }

    View card(Appt a) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14));
        c.setBackground(Ui.round(Color.WHITE, 18, this));
        c.setElevation(Ui.dp(this, 2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, Ui.dp(this, 12));
        c.setLayoutParams(lp);

        boolean past = !a.enabled && a.repeat == 0 && a.time < System.currentTimeMillis();
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.text(this, a.title.isEmpty() ? "موعد بدون عنوان" : a.title, 19, a.enabled ? 0xFF16302D : 0xFF9AA7A4, true);
        TextView d = Ui.text(this, Ui.full(a.time), 14, 0xFF5E6F6C, false);
        TextView tm = Ui.text(this, Ui.timeOnly(a.time) + "  •  " + Ui.repeatName(a.repeat) + (past ? "  •  انتهى" : ""), 15, a.enabled ? 0xFF0F8B7F : 0xFF9AA7A4, true);
        tx.addView(t); tx.addView(d); tx.addView(tm);
        c.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));

        Switch sw = new Switch(this);
        sw.setChecked(a.enabled);
        sw.setOnCheckedChangeListener((bv, on) -> {
            if (on && a.repeat == 0 && a.time < System.currentTimeMillis()) {
                Toast.makeText(this, "الوقت عدّى. عدّل الموعد وحدد وقت جديد", Toast.LENGTH_SHORT).show();
                bv.setChecked(false);
                return;
            }
            a.enabled = on;
            Appt.put(this, a);
            if (on) Scheduler.schedule(this, a); else Scheduler.cancel(this, a.id);
            refresh();
        });
        c.addView(sw);
        c.setOnClickListener(v -> startActivity(new Intent(this, EditActivity.class).putExtra("id", a.id)));
        c.setOnLongClickListener(v -> {
            new android.app.AlertDialog.Builder(this).setMessage("حذف هذا الموعد؟")
                .setPositiveButton("حذف", (dd, w) -> { Scheduler.cancel(this, a.id); Appt.remove(this, a.id); refresh(); })
                .setNegativeButton("إلغاء", null).show();
            return true;
        });
        return c;
    }
}
