package app.pillreminder;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

/** Одно напоминание: лекарство + время приёма (каждый день). */
public class Reminder {
    public int id;
    public String name = "";
    public String dose = "";
    public int hour = 9;
    public int minute = 0;
    public boolean enabled = true;
    /** Когда последний раз отмечено «Принял» (мс), 0 — никогда. */
    public long lastTaken = 0;

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("name", name);
        o.put("dose", dose);
        o.put("hour", hour);
        o.put("minute", minute);
        o.put("enabled", enabled);
        o.put("lastTaken", lastTaken);
        return o;
    }

    public static Reminder fromJson(JSONObject o) {
        Reminder r = new Reminder();
        r.id = o.optInt("id");
        r.name = o.optString("name", "");
        r.dose = o.optString("dose", "");
        r.hour = o.optInt("hour", 9);
        r.minute = o.optInt("minute", 0);
        r.enabled = o.optBoolean("enabled", true);
        r.lastTaken = o.optLong("lastTaken", 0);
        return r;
    }

    public String timeText() {
        return formatTime(hour, minute);
    }

    public static String formatTime(int h, int m) {
        return String.format(Locale.US, "%02d:%02d", h, m);
    }

    public boolean takenToday() {
        if (lastTaken == 0) return false;
        Calendar now = Calendar.getInstance();
        Calendar t = Calendar.getInstance();
        t.setTimeInMillis(lastTaken);
        return now.get(Calendar.YEAR) == t.get(Calendar.YEAR)
                && now.get(Calendar.DAY_OF_YEAR) == t.get(Calendar.DAY_OF_YEAR);
    }

    /** Наступило ли уже сегодняшнее время приёма. */
    public boolean isDueToday() {
        Calendar now = Calendar.getInstance();
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        return nowMin >= hour * 60 + minute;
    }

    public String takenTimeText() {
        Calendar t = Calendar.getInstance();
        t.setTimeInMillis(lastTaken);
        return formatTime(t.get(Calendar.HOUR_OF_DAY), t.get(Calendar.MINUTE));
    }
}
