package app.pillreminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/** Ставит и снимает будильники для напоминаний. */
public final class AlarmScheduler {
    public static final String ACTION_ALARM = "app.pillreminder.ALARM";
    public static final String ACTION_SNOOZE_FIRE = "app.pillreminder.SNOOZE_FIRE";
    public static final String EXTRA_ID = "id";

    private AlarmScheduler() {}

    /** Ставит ежедневный будильник на ближайшее время приёма (или снимает, если выключено). */
    public static void schedule(Context c, Reminder r) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = pending(c, ACTION_ALARM, r.id);
        if (!r.enabled) {
            am.cancel(pi);
            cancelSnooze(c, r.id);
            return;
        }
        setExact(c, am, nextTime(r), pi);
    }

    public static void rescheduleAll(Context c) {
        for (Reminder r : Storage.load(c)) schedule(c, r);
    }

    public static void snooze(Context c, int id, int minutes) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        setExact(c, am, System.currentTimeMillis() + minutes * 60_000L,
                pending(c, ACTION_SNOOZE_FIRE, id));
    }

    public static void cancelSnooze(Context c, int id) {
        c.getSystemService(AlarmManager.class).cancel(pending(c, ACTION_SNOOZE_FIRE, id));
    }

    public static void cancel(Context c, int id) {
        c.getSystemService(AlarmManager.class).cancel(pending(c, ACTION_ALARM, id));
        cancelSnooze(c, id);
    }

    public static boolean canScheduleExact(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        return c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }

    static long nextTime(Reminder r) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, r.hour);
        cal.set(Calendar.MINUTE, r.minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return cal.getTimeInMillis();
    }

    private static void setExact(Context c, AlarmManager am, long when, PendingIntent pi) {
        try {
            if (canScheduleExact(c)) {
                // setAlarmClock срабатывает точно даже в режиме энергосбережения (Doze).
                PendingIntent show = PendingIntent.getActivity(c, 0,
                        new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, show), pi);
                return;
            }
        } catch (SecurityException ignored) {
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
    }

    private static PendingIntent pending(Context c, String action, int id) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(action).putExtra(EXTRA_ID, id);
        return PendingIntent.getBroadcast(c, id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
