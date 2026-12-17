package app.pillreminder;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.media.AudioAttributes;
import android.media.RingtoneManager;

public final class Notifications {
    public static final String CHANNEL = "pills";

    private Notifications() {}

    public static void createChannel(Context c) {
        NotificationChannel ch = new NotificationChannel(CHANNEL,
                c.getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription(c.getString(R.string.channel_desc));
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[]{0, 500, 250, 500});
        ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .build());
        c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    public static void show(Context c, Reminder r) {
        createChannel(c);

        Intent openIntent = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent open = PendingIntent.getActivity(c, r.id, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String text = r.dose.isEmpty() ? c.getString(R.string.notif_default_text) : r.dose;
        Icon icon = Icon.createWithResource(c, R.drawable.ic_notification);

        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(0xFF2E7D6B)
                .setContentTitle(c.getString(R.string.notif_title, r.name))
                .setContentText(text)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(open)
                .setAutoCancel(true)
                .addAction(new Notification.Action.Builder(icon,
                        c.getString(R.string.action_taken),
                        action(c, ActionReceiver.ACTION_TAKEN, r.id)).build())
                .addAction(new Notification.Action.Builder(icon,
                        c.getString(R.string.action_snooze),
                        action(c, ActionReceiver.ACTION_SNOOZE, r.id)).build())
                .build();

        c.getSystemService(NotificationManager.class).notify(r.id, n);
    }

    public static void cancel(Context c, int id) {
        c.getSystemService(NotificationManager.class).cancel(id);
    }

    public static boolean enabled(Context c) {
        return c.getSystemService(NotificationManager.class).areNotificationsEnabled();
    }

    private static PendingIntent action(Context c, String action, int id) {
        Intent i = new Intent(c, ActionReceiver.class)
                .setAction(action)
                .putExtra(AlarmScheduler.EXTRA_ID, id);
        return PendingIntent.getBroadcast(c, id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
