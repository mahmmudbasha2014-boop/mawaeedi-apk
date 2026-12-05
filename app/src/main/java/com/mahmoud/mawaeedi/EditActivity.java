package com.mahmoud.mawaeedi;

import android.app.*;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Calendar;

public class EditActivity extends Activity {
    Appt a;
    boolean isNew;
    EditText title, notes;
    TextView dateV, timeV, soundV, repV, earlyV, catV;
    Calendar cal = Calendar.getInstance();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        long id = getIntent().getLongExtra("id", -1);
        a = id == -1 ? null : Appt.get(this, id);
        isNew = a == null;
        if (isNew) {
            a = new Appt();
            a.id = System.currentTimeMillis();
            cal.add(Calendar.HOUR_OF_DAY, 1);
            cal.set(Calendar.MINUTE, 0);
        } else cal.setTimeInMillis(a.time);
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF4F7F6);
        TextView head = Ui.text(this, isNew ? "موعد جديد" : "تعديل الموعد", 24, Color.WHITE, true);
        head.setPadding(Ui.dp(this, 22), Ui.dp(this, 34), Ui.dp(this, 22), Ui.dp(this, 20));
        head.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{0xFF0B3D3A, 0xFF14A58F}));
        root.addView(head);

        ScrollView sv = new ScrollView(this);
        LinearLayout f = new LinearLayout(this);
        f.setOrientation(LinearLayout.VERTICAL);
        f.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 30));
        sv.addView(f);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 14));
        root.addView(bottom);

        title = field("عنوان الموعد", a.title, false);
        notes = field("ملاحظات (اختياري)", a.notes, true);
        f.addView(title); f.addView(notes);
        dateV = row(f, "التاريخ");
        timeV = row(f, "الوقت");
        repV = row(f, "التكرار");
        catV = row(f, "التصنيف");
        catV.setOnClickListener(v -> new AlertDialog.Builder(this).setItems(Appt.CAT, (d, w) -> { a.cat = w; upd(); }).show());
        earlyV = row(f, "تنبيه مبكر قبل الموعد");
        soundV = row(f, "نغمة التنبيه");
        earlyV.setOnClickListener(v -> new AlertDialog.Builder(this).setItems(new String[]{"بدون", "قبلها بـ ٥ دقايق", "قبلها بـ ١٠ دقايق", "قبلها بـ ١٥ دقيقة", "قبلها بنص ساعة"}, (d, w) -> { a.early = new int[]{0, 5, 10, 15, 30}[w]; upd(); }).show());
        dateV.setOnClickListener(v -> new DatePickerDialog(this, (dp, y, m, d) -> { cal.set(y, m, d); upd(); }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show());
        timeV.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, mi) -> { cal.set(Calendar.HOUR_OF_DAY, h); cal.set(Calendar.MINUTE, mi); upd(); }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show());
        repV.setOnClickListener(v -> new AlertDialog.Builder(this).setItems(new String[]{"مرة واحدة", "كل يوم", "كل أسبوع", "كل شهر"}, (d, w) -> { a.repeat = w; upd(); }).show());
        soundV.setOnClickListener(v -> new AlertDialog.Builder(this).setItems(new String[]{"اختيار من نغمات الموبايل", "اختيار ملف صوت من الموبايل", "النغمة الافتراضية"}, (d, w) -> {
            if (w == 0) {
                Intent i = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
                i.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM | RingtoneManager.TYPE_RINGTONE | RingtoneManager.TYPE_NOTIFICATION);
                i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
                i.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "نغمة التنبيه");
                if (!a.sound.isEmpty()) i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(a.sound));
                startActivityForResult(i, 10);
            } else if (w == 1) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                startActivityForResult(i, 11);
            } else { a.sound = ""; a.soundName = ""; upd(); }
        }).show());

        CheckBox cb = new CheckBox(this);
        cb.setText("تنبيه احتياطي في تطبيق الساعة (لو الموعد خلال ٢٤ ساعة)");
        cb.setTextSize(15); cb.setChecked(a.backup);
        cb.setOnCheckedChangeListener((bv, on) -> a.backup = on);
        f.addView(cb);
        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.VERTICAL);
        Button save = Ui.button(this, "حفظ", 0xFF0F8B7F, Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 56));
        lp.topMargin = Ui.dp(this, 18);
        bottom.addView(save, lp);
        if (!isNew) {
            Button del = Ui.button(this, "حذف الموعد", 0xFFFDE4E1, 0xFFC0392B);
            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
            lp2.topMargin = Ui.dp(this, 10);
            bottom.addView(del, lp2);
            del.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage("حذف هذا الموعد؟").setPositiveButton("حذف", (d, w) -> {
                Scheduler.cancel(this, a.id); Appt.remove(this, a.id); finish();
            }).setNegativeButton("إلغاء", null).show());
        }
        save.setOnClickListener(v -> save());
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(root);
        upd();
    }

    EditText field(String hint, String val, boolean multi) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setText(val); e.setTextSize(18);
        e.setBackground(Ui.round(Color.WHITE, 14, this));
        e.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        e.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        if (multi) { e.setMinLines(2); e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE); }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 12);
        e.setLayoutParams(lp);
        return e;
    }
    TextView row(LinearLayout parent, String label) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setBackground(Ui.round(Color.WHITE, 14, this));
        r.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 12);
        TextView l = Ui.text(this, label, 13, 0xFF7B8A87, false);
        TextView v = Ui.text(this, "", 18, 0xFF16302D, true);
        r.addView(l); r.addView(v);
        parent.addView(r, lp);
        r.setOnClickListener(x -> v.performClick());
        return v;
    }
    void upd() {
        dateV.setText(Ui.full(cal.getTimeInMillis()));
        timeV.setText(Ui.timeOnly(cal.getTimeInMillis()));
        repV.setText(Ui.repeatName(a.repeat));
        catV.setText("● " + Appt.CAT[a.cat]); catV.setTextColor(Appt.CATC[a.cat]);
        earlyV.setText(a.early == 0 ? "بدون" : "قبل الموعد بـ " + a.early + " دقيقة");
        soundV.setText(a.soundName.isEmpty() ? "النغمة الافتراضية للمنبه" : a.soundName);
    }
    @Override protected void onActivityResult(int req, int res, Intent d) {
        if (res != RESULT_OK || d == null) return;
        if (req == 10) {
            Uri u = d.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            if (u == null) { a.sound = ""; a.soundName = ""; }
            else {
                a.sound = u.toString();
                try { a.soundName = RingtoneManager.getRingtone(this, u).getTitle(this); } catch (Exception e) { a.soundName = "نغمة مختارة"; }
            }
        } else if (req == 11) {
            Uri u = d.getData();
            if (u != null) {
                try { getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception e) { }
                a.sound = u.toString();
                a.soundName = "ملف: " + fileName(u);
            }
        }
        upd();
    }
    String fileName(Uri u) {
        try (Cursor c = getContentResolver().query(u, null, null, null, null)) {
            if (c != null && c.moveToFirst()) { int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (i >= 0) return c.getString(i); }
        } catch (Exception e) { }
        return "صوت";
    }
    void save() {
        if (cal.getTimeInMillis() <= System.currentTimeMillis() && a.repeat == 0) {
            Toast.makeText(this, "الوقت ده عدّى. اختار وقت جاي", Toast.LENGTH_LONG).show();
            return;
        }
        a.title = title.getText().toString().trim();
        a.notes = notes.getText().toString().trim();
        a.time = cal.getTimeInMillis();
        a.enabled = true;
        a.snoozeAt = 0;
        if (a.repeat != 0) {
            int fld = Appt.field(a.repeat);
            Calendar c = (Calendar) cal.clone();
            while (c.getTimeInMillis() <= System.currentTimeMillis()) c.add(fld, 1);
            a.time = c.getTimeInMillis();
        }
        Appt.put(this, a);
        Scheduler.schedule(this, a);
        if (a.backup && a.time - System.currentTimeMillis() < 24L * 3600000L) {
            try {
                Calendar bc = Calendar.getInstance(); bc.setTimeInMillis(a.time);
                Intent ai = new Intent(android.provider.AlarmClock.ACTION_SET_ALARM)
                    .putExtra(android.provider.AlarmClock.EXTRA_HOUR, bc.get(Calendar.HOUR_OF_DAY))
                    .putExtra(android.provider.AlarmClock.EXTRA_MINUTES, bc.get(Calendar.MINUTE))
                    .putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, a.title.isEmpty() ? "موعد" : a.title)
                    .putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true);
                startActivity(ai);
            } catch (Exception e) { }
        }
        Toast.makeText(this, "تم الحفظ. هيرن " + Ui.full(a.time) + " الساعة " + Ui.timeOnly(a.time), Toast.LENGTH_LONG).show();
        finish();
    }
}
