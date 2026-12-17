package app.pillreminder;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private final List<Reminder> items = new ArrayList<>();
    private ReminderAdapter adapter;
    private TextView banner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ListView list = findViewById(R.id.list);
        list.setEmptyView(findViewById(R.id.empty));
        adapter = new ReminderAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, id) -> showEditDialog(items.get(pos)));
        list.setOnItemLongClickListener((p, v, pos, id) -> {
            confirmDelete(items.get(pos));
            return true;
        });

        banner = findViewById(R.id.banner);
        findViewById(R.id.add).setOnClickListener(v -> showEditDialog(null));

        Notifications.createChannel(this);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        AlarmScheduler.rescheduleAll(this);
        refresh();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        refresh();
    }

    private void refresh() {
        items.clear();
        items.addAll(Storage.load(this));
        adapter.notifyDataSetChanged();
        updateBanner();
    }

    private void updateBanner() {
        if (!Notifications.enabled(this)) {
            banner.setText(R.string.banner_notifications);
            banner.setVisibility(View.VISIBLE);
            banner.setOnClickListener(v -> startActivity(
                    new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())));
        } else if (!AlarmScheduler.canScheduleExact(this) && Build.VERSION.SDK_INT >= 31) {
            banner.setText(R.string.banner_exact);
            banner.setVisibility(View.VISIBLE);
            banner.setOnClickListener(v -> startActivity(
                    new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + getPackageName()))));
        } else {
            banner.setVisibility(View.GONE);
        }
    }

    // ---------- Добавление / редактирование ----------

    private void showEditDialog(Reminder existing) {
        final boolean isNew = existing == null;
        final Reminder r = isNew ? new Reminder() : existing;
        final int[] time = {r.hour, r.minute};

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_edit, null);
        EditText name = view.findViewById(R.id.edit_name);
        EditText dose = view.findViewById(R.id.edit_dose);
        Button timeBtn = view.findViewById(R.id.edit_time);

        name.setText(r.name);
        dose.setText(r.dose);
        timeBtn.setText(getString(R.string.time_button, Reminder.formatTime(time[0], time[1])));
        timeBtn.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            time[0] = h;
            time[1] = m;
            timeBtn.setText(getString(R.string.time_button, Reminder.formatTime(h, m)));
        }, time[0], time[1], DateFormat.is24HourFormat(this)).show());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isNew ? R.string.dialog_add : R.string.dialog_edit)
                .setView(view)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            if (n.isEmpty()) {
                name.setError(getString(R.string.error_name));
                return;
            }
            boolean timeChanged = r.hour != time[0] || r.minute != time[1];
            if (isNew) r.id = Storage.nextId(this);
            r.name = n;
            r.dose = dose.getText().toString().trim();
            r.hour = time[0];
            r.minute = time[1];
            if (timeChanged && !isNew) r.lastTaken = 0;
            Storage.upsert(this, r);
            AlarmScheduler.schedule(this, r);
            dialog.dismiss();
            refresh();
            Toast.makeText(this, getString(R.string.saved_toast, r.timeText()),
                    Toast.LENGTH_SHORT).show();
        });
    }

    private void confirmDelete(Reminder r) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.delete_title, r.name))
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    AlarmScheduler.cancel(this, r.id);
                    Notifications.cancel(this, r.id);
                    Storage.delete(this, r.id);
                    refresh();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void markTaken(Reminder r) {
        r.lastTaken = System.currentTimeMillis();
        Storage.upsert(this, r);
        AlarmScheduler.cancelSnooze(this, r.id);
        Notifications.cancel(this, r.id);
        refresh();
    }

    // ---------- Список ----------

    private class ReminderAdapter extends BaseAdapter {
        @Override public int getCount() { return items.size(); }
        @Override public Reminder getItem(int position) { return items.get(position); }
        @Override public long getItemId(int position) { return items.get(position).id; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView != null ? convertView
                    : LayoutInflater.from(MainActivity.this)
                    .inflate(R.layout.item_reminder, parent, false);
            Reminder r = getItem(position);

            TextView time = v.findViewById(R.id.item_time);
            TextView name = v.findViewById(R.id.item_name);
            TextView dose = v.findViewById(R.id.item_dose);
            TextView status = v.findViewById(R.id.item_status);
            Switch sw = v.findViewById(R.id.item_enabled);
            Button take = v.findViewById(R.id.item_take);

            time.setText(r.timeText());
            name.setText(r.name);
            dose.setText(r.dose);
            dose.setVisibility(r.dose.isEmpty() ? View.GONE : View.VISIBLE);

            boolean taken = r.takenToday();
            if (!r.enabled) {
                status.setText(R.string.status_off);
                status.setTextColor(0xFF9E9E9E);
            } else if (taken) {
                status.setText(getString(R.string.status_taken, r.takenTimeText()));
                status.setTextColor(0xFF2E7D32);
            } else if (r.isDueToday()) {
                status.setText(R.string.status_due);
                status.setTextColor(0xFFD84315);
            } else {
                status.setText(R.string.status_waiting);
                status.setTextColor(0xFF757575);
            }
            float alpha = r.enabled ? 1f : 0.5f;
            time.setAlpha(alpha);
            name.setAlpha(alpha);

            take.setVisibility(r.enabled && !taken ? View.VISIBLE : View.GONE);
            take.setOnClickListener(x -> markTaken(r));

            sw.setOnCheckedChangeListener(null);
            sw.setChecked(r.enabled);
            sw.setOnCheckedChangeListener((b, checked) -> {
                r.enabled = checked;
                Storage.upsert(MainActivity.this, r);
                AlarmScheduler.schedule(MainActivity.this, r);
                if (!checked) Notifications.cancel(MainActivity.this, r.id);
                refresh();
            });
            return v;
        }
    }
}
