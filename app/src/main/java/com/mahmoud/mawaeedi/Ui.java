package com.mahmoud.mawaeedi;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Ui {
    static final Locale AR = new Locale("ar", "EG");
    static int dp(Context c, int v) { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); }
    static TextView text(Context c, String s, int sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    static GradientDrawable round(int color, int radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(c, radiusDp));
        return g;
    }
    static Button button(Context c, String s, int bg, int fg) {
        Button b = new Button(c);
        b.setText(s); b.setTextColor(fg); b.setTextSize(17); b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(round(bg, 16, c));
        b.setStateListAnimator(null);
        return b;
    }
    static String full(long t) { return new SimpleDateFormat("EEEE d MMMM yyyy", AR).format(new Date(t)); }
    static String timeOnly(long t) { return new SimpleDateFormat("h:mm a", AR).format(new Date(t)); }
    static String repeatName(int r) { return r == 1 ? "كل يوم" : r == 2 ? "كل أسبوع" : r == 3 ? "كل شهر" : "مرة واحدة"; }
}
