package com.mahmoud.mawaeedi;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;

public class RingActivity extends Activity {
    BroadcastReceiver closer = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { finish(); } };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        long id = getIntent().getLongExtra("id", -1);
        Appt a = Appt.get(this, id);
        String title = a == null || a.title.isEmpty() ? "موعد" : a.title;
        String notes = a == null ? "" : a.notes;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(Ui.dp(this, 28), Ui.dp(this, 40), Ui.dp(this, 28), Ui.dp(this, 40));
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF0B3D3A, 0xFF14A58F});
        root.setBackground(g);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView bell = Ui.text(this, "⏰", 72, Color.WHITE, false);
        bell.setGravity(Gravity.CENTER);
        TextView t = Ui.text(this, title, 30, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        TextView tm = Ui.text(this, a == null ? "" : Ui.timeOnly(a.time), 20, 0xFFF5C451, true);
        tm.setGravity(Gravity.CENTER);
        TextView n = Ui.text(this, notes, 17, 0xFFDDF3EF, false);
        n.setGravity(Gravity.CENTER);
        root.addView(bell); root.addView(t); root.addView(tm); root.addView(n);

        View sp = new View(this);
        root.addView(sp, new LinearLayout.LayoutParams(1, Ui.dp(this, 48)));

        Button stop = Ui.button(this, "إيقاف", 0xFFF5C451, 0xFF0B3D3A);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 58));
        lp.setMargins(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        root.addView(stop, lp);
        stop.setOnClickListener(v -> { startService(new Intent(this, RingService.class).setAction("STOP")); finish(); });
        TextView sl = Ui.text(this, "غفوة", 15, 0xFFDDF3EF, false);
        sl.setGravity(Gravity.CENTER);
        root.addView(sl);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        for (int m : new int[]{5, 10, 15, 30}) {
            Button sb = Ui.button(this, m + " د", 0x33FFFFFF, Color.WHITE);
            sb.setTextSize(16);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1);
            slp.setMargins(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), 0);
            row.addView(sb, slp);
            sb.setOnClickListener(v -> { startService(new Intent(this, RingService.class).setAction("SNOOZE").putExtra("id", id).putExtra("min", m)); finish(); });
        }
        root.addView(row, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(closer, new IntentFilter("com.mahmoud.mawaeedi.CLOSE"), Context.RECEIVER_NOT_EXPORTED); else registerReceiver(closer, new IntentFilter("com.mahmoud.mawaeedi.CLOSE"));
    }
    @Override protected void onDestroy() { try { unregisterReceiver(closer); } catch (Exception e) { } super.onDestroy(); }
}
