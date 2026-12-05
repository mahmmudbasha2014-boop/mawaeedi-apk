package com.mahmoud.mawaeedi;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public class NextWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { for (int id : ids) m.updateAppWidget(id, build(c)); }

    static RemoteViews build(Context c) {
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_next);
        Appt best = null;
        long now = System.currentTimeMillis();
        for (Appt a : Appt.all(c)) if (a.enabled && a.time > now && (best == null || a.time < best.time)) best = a;
        if (best == null) { rv.setTextViewText(R.id.w_title, "مفيش مواعيد جاية"); rv.setTextViewText(R.id.w_time, "اضغط لإضافة موعد"); }
        else {
            rv.setTextViewText(R.id.w_title, best.title.isEmpty() ? "موعد" : best.title);
            rv.setTextViewText(R.id.w_time, Ui.full(best.time) + " • " + Ui.timeOnly(best.time));
        }
        rv.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, 11, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return rv;
    }

    public static void refresh(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, NextWidget.class));
            for (int id : ids) m.updateAppWidget(id, build(c));
        } catch (Throwable t) { }
    }
}
