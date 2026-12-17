package app.pillreminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Срабатывает в момент приёма: показывает уведомление и ставит будильник на завтра. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        int id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, -1);
        Reminder r = Storage.find(c, id);
        if (r == null || !r.enabled) return;

        // Если уже отметили «Принял» сегодня заранее — не беспокоим.
        if (!r.takenToday()) {
            Notifications.show(c, r);
        }
        AlarmScheduler.schedule(c, r);
    }
}
