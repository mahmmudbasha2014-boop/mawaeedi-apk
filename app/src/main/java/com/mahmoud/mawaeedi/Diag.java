package com.mahmoud.mawaeedi;

import android.content.Context;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Diag {
    public static synchronized void log(Context c, String m) {
        try {
            String t = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
            String old = Appt.sp(c).getString("diag", "");
            String[] ls = old.isEmpty() ? new String[0] : old.split("\n");
            StringBuilder sb = new StringBuilder();
            int from = Math.max(0, ls.length - 19);
            for (int i = from; i < ls.length; i++) sb.append(ls[i]).append("\n");
            sb.append(t).append("  ").append(m);
            Appt.sp(c).edit().putString("diag", sb.toString()).commit();
        } catch (Throwable ignored) { }
    }
    public static String get(Context c) {
        String s = Appt.sp(c).getString("diag", "");
        return s.isEmpty() ? "لسه مفيش أي تنبيه ضرب" : s;
    }
}
