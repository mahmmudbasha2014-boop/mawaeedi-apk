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
    int filter = -1;
    LinearLayout chips;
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
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(chips);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.setMargins(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        inner.addView(hs, hp);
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
        LinearLayout links = new LinearLayout(this);
        links.setOrientation(LinearLayout.HORIZONTAL);
        links.setPadding(0, Ui.dp(this, 6), 0, 0);
        TextView lg = Ui.text(this, "إظهار السجل", 14, 0xFF0B3D3A, true);
        lg.setGravity(Gravity.CENTER); lg.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        lg.setBackground(Ui.round(0xFFE3EFEC, 12, this));
        TextView pm = Ui.text(this, "الأذونات", 14, 0xFF0B3D3A, true);
        pm.setGravity(Gravity.CENTER); pm.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        pm.setBackground(Ui.round(0xFFE3EFEC, 12, this));
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, -2, 1); l1.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        TextView bk = Ui.text(this, "نسخ احتياطي", 14, 0xFF0B3D3A, true);
        bk.setGravity(Gravity.CENTER); bk.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        bk.setBackground(Ui.round(0xFFE3EFEC, 12, this));
        links.addView(lg, l1); links.addView(pm, l1); links.addView(bk, l1);
        bk.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setItems(new String[]{"تصدير المواعيد لملف", "استيراد من ملف"}, (d, w) -> {
            if (w == 0) {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE, "mawaeedi-backup.json");
                startActivityForResult(i, 21);
            } else {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                startActivityForResult(i, 22);
            }
        }).show());
        bar.addView(links);
        lg.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("سجل التنبيه").setMessage(Diag.get(this)).setPositiveButton("تمام", null).show());
        pm.setOnClickListener(v -> startActivity(new Intent(this, PermActivity.class)));
        root.addView(bar, bp);
        add.setOnClickListener(v -> startActivity(new Intent(this, EditActivity.class)));
        test.setOnClickListener(v -> {
            if (!PermActivity.notifOk(this)) {
                Toast.makeText(this, "الإشعارات مقفولة. فعّلها الأول", Toast.LENGTH_LONG).show();
                startActivity(new Intent(this, PermActivity.class));
                return;
            }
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
        if (!sp.getBoolean("intro2", false)) {
            sp.edit().putBoolean("intro2", true).commit();
            startActivity(new Intent(this, PermActivity.class));
        }
    }

    android.os.Handler ah = new android.os.Handler(android.os.Looper.getMainLooper());
    Runnable auto = new Runnable() { @Override public void run() { try { refreshList(); } catch (Throwable t) { } ah.postDelayed(this, 3000); } };
    @Override protected void onResume() { super.onResume(); Diag.log(this, "فتحت التطبيق"); try { refresh(); } catch (Throwable t) { } GuardService.ensure(this); ah.removeCallbacks(auto); ah.post(auto); }
    @Override protected void onPause() { super.onPause(); ah.removeCallbacks(auto); }

    @Override protected void onActivityResult(int req, int res, Intent d) {
        if (res != RESULT_OK || d == null || d.getData() == null) return;
        Uri u = d.getData();
        try {
            if (req == 21) {
                java.io.OutputStream os = getContentResolver().openOutputStream(u, "wt");
                os.write(Appt.sp(this).getString("list", "[]").getBytes("UTF-8")); os.close();
                Toast.makeText(this, "اتصدّر " + Appt.all(this).size() + " موعد", Toast.LENGTH_LONG).show();
                Diag.log(this, "تصدير " + Appt.all(this).size() + " موعد");
            } else if (req == 22) {
                java.io.InputStream is = getContentResolver().openInputStream(u);
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192]; int n; while ((n = is.read(buf)) > 0) bo.write(buf, 0, n); is.close();
                org.json.JSONArray arr = new org.json.JSONArray(bo.toString("UTF-8"));
                int added = 0;
                for (int i = 0; i < arr.length(); i++) {
                    Appt a = Appt.fromJson(arr.getJSONObject(i));
                    if (a.id == 0 || Appt.get(this, a.id) != null) continue;
                    Appt.put(this, a); Scheduler.schedule(this, a); added++;
                }
                Toast.makeText(this, "اتستورد " + added + " موعد جديد", Toast.LENGTH_LONG).show();
                Diag.log(this, "استيراد " + added + " موعد");
                refresh();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "الملف ده مش نسخة احتياطية صالحة", Toast.LENGTH_LONG).show();
            Diag.log(this, "فشل النسخ الاحتياطي: " + t.getClass().getSimpleName());
        }
    }

    void refresh() { Scheduler.rescheduleAll(this); refreshList(); }

    void refreshList() {
        List<Appt> l = Appt.all(this);
        Collections.sort(l, (x, y) -> {
            if (x.enabled != y.enabled) return x.enabled ? -1 : 1;
            return Long.compare(x.time, y.time);
        });
        boolean anyCat = false;
        for (Appt a : l) if (a.cat != 0) anyCat = true;
        chips.removeAllViews();
        if (anyCat || filter != -1) {
            for (int c = -1; c < Appt.CAT.length; c++) {
                final int cc = c;
                TextView ch = Ui.text(this, c == -1 ? "الكل" : Appt.CAT[c], 14, filter == c ? Color.WHITE : 0xFF16302D, true);
                ch.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
                ch.setBackground(Ui.round(filter == c ? (c == -1 ? 0xFF0F8B7F : Appt.CATC[c]) : 0xFFE3EFEC, 20, this));
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
                cp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
                chips.addView(ch, cp);
                ch.setOnClickListener(v -> { filter = cc; refreshList(); });
            }
        }
        List<Appt> shown = new ArrayList<>();
        for (Appt a : l) if (filter == -1 || a.cat == filter) shown.add(a);
        list.removeAllViews();
        empty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        for (Appt a : shown) list.addView(card(a));
        checkWarn();
    }

    void checkWarn() {
        java.util.List<String> m = PermActivity.missing(this);
        if (m.isEmpty()) { warn.setVisibility(View.GONE); return; }
        warn.setText("• لسه ناقص: " + android.text.TextUtils.join("، ", m) + ".\nاضغط هنا واضبطهم عشان التنبيه يضرب في وقته.");
        warn.setVisibility(View.VISIBLE);
        warn.setOnClickListener(v -> startActivity(new Intent(this, PermActivity.class)));
    }

    View card(Appt a) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14));
        android.graphics.drawable.GradientDrawable cbg = Ui.round(Color.WHITE, 18, this);
        if (a.cat != 0) cbg.setStroke(Ui.dp(this, 2), Appt.CATC[a.cat]);
        c.setBackground(cbg);
        c.setElevation(Ui.dp(this, 2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, Ui.dp(this, 12));
        c.setLayoutParams(lp);

        boolean past = !a.enabled && a.repeat == 0 && a.time < System.currentTimeMillis();
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.text(this, a.title.isEmpty() ? "موعد بدون عنوان" : a.title, 19, a.enabled ? 0xFF16302D : 0xFF9AA7A4, true);
        TextView d = Ui.text(this, Ui.full(a.time), 14, 0xFF5E6F6C, false);
        TextView tm = Ui.text(this, Ui.timeOnly(a.time) + "  •  " + Ui.repeatName(a.repeat) + (a.cat != 0 ? "  •  " + Appt.CAT[a.cat] : "") + (past ? "  •  انتهى" : ""), 15, a.enabled ? 0xFF0F8B7F : 0xFF9AA7A4, true);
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
