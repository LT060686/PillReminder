package app.pillreminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Кнопки в уведомлении: «Принял» и «Через 10 мин». */
public class ActionReceiver extends BroadcastReceiver {
    public static final String ACTION_TAKEN = "app.pillreminder.TAKEN";
    public static final String ACTION_SNOOZE = "app.pillreminder.SNOOZE";
    public static final int SNOOZE_MINUTES = 10;

    @Override
    public void onReceive(Context c, Intent intent) {
        int id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, -1);
        Notifications.cancel(c, id);
        Reminder r = Storage.find(c, id);
        if (r == null) return;

        if (ACTION_TAKEN.equals(intent.getAction())) {
            r.lastTaken = System.currentTimeMillis();
            Storage.upsert(c, r);
            AlarmScheduler.cancelSnooze(c, id);
        } else if (ACTION_SNOOZE.equals(intent.getAction())) {
            AlarmScheduler.snooze(c, id, SNOOZE_MINUTES);
        }
    }
}
