package app.pillreminder;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Хранит список напоминаний на телефоне (SharedPreferences, JSON). */
public final class Storage {
    private static final String PREFS = "pills";
    private static final String KEY_ITEMS = "items";
    private static final String KEY_NEXT_ID = "next_id";

    private Storage() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized List<Reminder> load(Context c) {
        List<Reminder> list = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs(c).getString(KEY_ITEMS, "[]"));
            for (int i = 0; i < a.length(); i++) {
                list.add(Reminder.fromJson(a.getJSONObject(i)));
            }
        } catch (JSONException ignored) {
        }
        list.sort(Comparator.comparingInt(r -> r.hour * 60 + r.minute));
        return list;
    }

    private static void save(Context c, List<Reminder> list) {
        JSONArray a = new JSONArray();
        for (Reminder r : list) {
            try {
                a.put(r.toJson());
            } catch (JSONException ignored) {
            }
        }
        prefs(c).edit().putString(KEY_ITEMS, a.toString()).commit();
    }

    public static synchronized Reminder find(Context c, int id) {
        for (Reminder r : load(c)) if (r.id == id) return r;
        return null;
    }

    public static synchronized void upsert(Context c, Reminder r) {
        List<Reminder> list = load(c);
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == r.id) {
                list.set(i, r);
                replaced = true;
                break;
            }
        }
        if (!replaced) list.add(r);
        save(c, list);
    }

    public static synchronized void delete(Context c, int id) {
        List<Reminder> list = load(c);
        list.removeIf(r -> r.id == id);
        save(c, list);
    }

    public static synchronized int nextId(Context c) {
        int n = prefs(c).getInt(KEY_NEXT_ID, 1);
        prefs(c).edit().putInt(KEY_NEXT_ID, n + 1).commit();
        return n;
    }
}
