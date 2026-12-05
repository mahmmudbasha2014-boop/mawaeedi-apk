package com.mahmoud.mawaeedi;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class Appt {
    public long id;
    public String title = "";
    public String notes = "";
    public long time;          // millis of next/first occurrence
    public String sound = "";  // uri string, empty = default alarm
    public String soundName = "";
    public int repeat = 0;     // 0 none, 1 daily, 2 weekly
    public boolean enabled = true;
    public boolean backup = false;
    public int cat = 0;         // 0 none, 1 work, 2 personal, 3 health, 4 other
    static final String[] CAT = {"بدون تصنيف", "شغل", "شخصي", "صحة", "أخرى"};
    static final int[] CATC = {0xFFB0BEBB, 0xFF2F6FDE, 0xFF8E44AD, 0xFFD9534F, 0xFFE0A100};
    public int early = 0;       // minutes before to give a heads-up, 0 = none
    public long snoozeAt = 0;   // when a snoozed ring should come back, 0 = none
    static int field(int r) { return r == 1 ? Calendar.DAY_OF_YEAR : r == 2 ? Calendar.WEEK_OF_YEAR : Calendar.MONTH; }

    JSONObject toJson() throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", id); o.put("title", title); o.put("notes", notes); o.put("time", time);
        o.put("sound", sound); o.put("soundName", soundName); o.put("repeat", repeat); o.put("enabled", enabled); o.put("backup", backup); o.put("early", early); o.put("cat", cat); o.put("snoozeAt", snoozeAt);
        return o;
    }
    static Appt fromJson(JSONObject o) {
        Appt a = new Appt();
        a.id = o.optLong("id"); a.title = o.optString("title"); a.notes = o.optString("notes");
        a.time = o.optLong("time"); a.sound = o.optString("sound"); a.soundName = o.optString("soundName");
        a.repeat = o.optInt("repeat"); a.enabled = o.optBoolean("enabled", true); a.backup = o.optBoolean("backup", false); a.early = o.optInt("early", 0); a.cat = o.optInt("cat", 0); a.snoozeAt = o.optLong("snoozeAt", 0);
        return a;
    }

    static SharedPreferences sp(Context c) {
        return c.getApplicationContext().createDeviceProtectedStorageContext().getSharedPreferences("appts", Context.MODE_PRIVATE);
    }
    public static synchronized List<Appt> all(Context c) {
        List<Appt> l = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp(c).getString("list", "[]"));
            for (int i = 0; i < arr.length(); i++) l.add(fromJson(arr.getJSONObject(i)));
        } catch (Exception e) { }
        return l;
    }
    static synchronized void saveAll(Context c, List<Appt> l) {
        try {
            JSONArray arr = new JSONArray();
            for (Appt a : l) arr.put(a.toJson());
            sp(c).edit().putString("list", arr.toString()).commit();
            NextWidget.refresh(c);
        } catch (Exception e) { }
    }
    public static Appt get(Context c, long id) {
        for (Appt a : all(c)) if (a.id == id) return a;
        return null;
    }
    public static void put(Context c, Appt a) {
        List<Appt> l = all(c);
        boolean f = false;
        for (int i = 0; i < l.size(); i++) if (l.get(i).id == a.id) { l.set(i, a); f = true; }
        if (!f) l.add(a);
        saveAll(c, l);
    }
    public static void remove(Context c, long id) {
        List<Appt> l = all(c);
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).id == id) l.remove(i);
        saveAll(c, l);
    }
    /** After it rang: move repeating ones forward, disable one-shot ones. */
    public static void advance(Context c, Appt a) {
        if (a.repeat == 0) { a.enabled = false; }
        else {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(a.time);
            long now = System.currentTimeMillis();
            int field = field(a.repeat);
            while (cal.getTimeInMillis() <= now) cal.add(field, 1);
            a.time = cal.getTimeInMillis();
        }
        put(c, a);
    }
}
