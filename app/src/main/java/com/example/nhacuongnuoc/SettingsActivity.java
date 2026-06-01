package com.example.nhacuongnuoc;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "WaterPrefs";
    private static final String KEY_START_HOUR = "startHour";
    private static final String KEY_START_MINUTE = "startMinute";
    private static final String KEY_END_HOUR = "endHour";
    private static final String KEY_END_MINUTE = "endMinute";
    private static final String KEY_REMINDER_TIMES = "reminderTimes";
    private static final String DEFAULT_REMINDER_TIMES = "07:00,10:00,13:00,16:00,20:00";
    private static final String CHANNEL_ID = "water";
    private static final String ACTION_WATER_REMINDER = "com.example.nhacuongnuoc.WATER_REMINDER";
    private static final int REQUEST_NOTIFICATION_PERMISSION = 21;
    private static final int REQUEST_CODE_BASE = 5000;

    TextView txtSettingGender, txtSettingWeight;
    TextView txtSettingActivity, txtSettingGoal;
    TextView txtReminderTime, txtReminderList;
    Button btnSetReminderFrame, btnAddReminderTime, btnClearReminderTimes;
    Button btnResetToday, btnResetAll, btnClose;

    SharedPreferences prefs;
    int startHour = 7, startMinute = 0;
    int endHour = 22, endMinute = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        txtSettingGender = findViewById(R.id.txtSettingGender);
        txtSettingWeight = findViewById(R.id.txtSettingWeight);
        txtSettingActivity = findViewById(R.id.txtSettingActivity);
        txtSettingGoal = findViewById(R.id.txtSettingGoal);
        txtReminderTime = findViewById(R.id.txtReminderTime);
        txtReminderList = findViewById(R.id.txtReminderList);
        btnSetReminderFrame = findViewById(R.id.btnSetReminderFrame);
        btnAddReminderTime = findViewById(R.id.btnAddReminderTime);
        btnClearReminderTimes = findViewById(R.id.btnClearReminderTimes);
        btnResetToday = findViewById(R.id.btnResetToday);
        btnResetAll = findViewById(R.id.btnResetAll);
        btnClose = findViewById(R.id.btnCloseSettings);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        startHour = prefs.getInt(KEY_START_HOUR, 7);
        startMinute = prefs.getInt(KEY_START_MINUTE, 0);
        endHour = prefs.getInt(KEY_END_HOUR, 22);
        endMinute = prefs.getInt(KEY_END_MINUTE, 0);

        if (!prefs.contains(KEY_REMINDER_TIMES)) {
            prefs.edit().putString(KEY_REMINDER_TIMES, DEFAULT_REMINDER_TIMES).apply();
        }

        loadSettings();
        requestNotificationPermissionIfNeeded();
        scheduleAllReminders();

        btnClose.setOnClickListener(v -> finish());
        txtReminderTime.setOnClickListener(v -> showFrameDialog());
        btnSetReminderFrame.setOnClickListener(v -> showFrameDialog());
        txtReminderList.setOnClickListener(v -> showRemoveReminderDialog());
        btnAddReminderTime.setOnClickListener(v -> showAddReminderDialog());
        btnClearReminderTimes.setOnClickListener(v -> clearReminderTimes());

        btnResetToday.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Xac nhan")
                        .setMessage("Xoa het du lieu hom nay?")
                        .setPositiveButton("Co", (d, w) -> {
                            DatabaseHelper.getInstance(this).deleteTodayHistory();
                            Toast.makeText(this, "Da reset!", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Khong", null)
                        .show());

        btnResetAll.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Xac nhan")
                        .setMessage("Quay lai man hinh thiet lap?")
                        .setPositiveButton("Co", (d, w) -> {
                            prefs.edit().putBoolean("setupDone", false).apply();
                            Intent i = new Intent(this, SetupActivity.class);
                            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(i);
                        })
                        .setNegativeButton("Khong", null)
                        .show());
    }

    private void loadSettings() {
        txtSettingGender.setText("Gioi tinh: " + prefs.getString("gender", "Nam gioi"));
        txtSettingWeight.setText("Can nang: " + prefs.getInt("weight", 60) + "kg");
        txtSettingActivity.setText("Hoat dong: " + prefs.getString("activity", "Tuong doi"));
        txtSettingGoal.setText("Muc tieu: " + prefs.getInt("goal", 2000) + "ml");
        updateReminderViews();
    }

    private void updateReminderViews() {
        txtReminderTime.setText("Khung gio: " + formatTime(startHour, startMinute)
                + " - " + formatTime(endHour, endMinute) + " (nhan de doi)");

        ArrayList<String> times = getReminderTimes(prefs);
        if (times.isEmpty()) {
            txtReminderList.setText("Chua co gio nhac nao. Nhan Them gio nhac de tao.");
        } else {
            txtReminderList.setText("Gio nhac: " + joinTimes(times) + "\nNhan vao day de xoa tung gio.");
        }
    }

    private void showFrameDialog() {
        TimePicker startPicker = new TimePicker(this);
        startPicker.setIs24HourView(true);
        startPicker.setHour(startHour);
        startPicker.setMinute(startMinute);

        new AlertDialog.Builder(this)
                .setTitle("Chon gio bat dau")
                .setView(startPicker)
                .setPositiveButton("Tiep", (dialog, which) -> {
                    int newStartHour = startPicker.getHour();
                    int newStartMinute = startPicker.getMinute();
                    showEndFrameDialog(newStartHour, newStartMinute);
                })
                .setNegativeButton("Huy", null)
                .show();
    }

    private void showEndFrameDialog(int newStartHour, int newStartMinute) {
        TimePicker endPicker = new TimePicker(this);
        endPicker.setIs24HourView(true);
        endPicker.setHour(endHour);
        endPicker.setMinute(endMinute);

        new AlertDialog.Builder(this)
                .setTitle("Chon gio ket thuc")
                .setView(endPicker)
                .setPositiveButton("Luu", (dialog, which) -> {
                    startHour = newStartHour;
                    startMinute = newStartMinute;
                    endHour = endPicker.getHour();
                    endMinute = endPicker.getMinute();

                    prefs.edit()
                            .putInt(KEY_START_HOUR, startHour)
                            .putInt(KEY_START_MINUTE, startMinute)
                            .putInt(KEY_END_HOUR, endHour)
                            .putInt(KEY_END_MINUTE, endMinute)
                            .apply();

                    updateReminderViews();
                    scheduleAllReminders();
                    Toast.makeText(this, "Da cap nhat khung gio nhac", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Huy", null)
                .show();
    }

    private void showAddReminderDialog() {
        Calendar now = Calendar.getInstance();
        TimePicker picker = new TimePicker(this);
        picker.setIs24HourView(true);
        picker.setHour(now.get(Calendar.HOUR_OF_DAY));
        picker.setMinute(now.get(Calendar.MINUTE));

        new AlertDialog.Builder(this)
                .setTitle("Them gio nhac uong nuoc")
                .setView(picker)
                .setPositiveButton("Them", (dialog, which) -> {
                    int hour = picker.getHour();
                    int minute = picker.getMinute();
                    String time = formatTime(hour, minute);

                    if (!isTimeInsideFrame(hour, minute, startHour, startMinute, endHour, endMinute)) {
                        Toast.makeText(this, "Gio nay nam ngoai khung gio nhac", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    ArrayList<String> times = getReminderTimes(prefs);
                    if (times.contains(time)) {
                        Toast.makeText(this, "Gio nhac nay da ton tai", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    times.add(time);
                    Collections.sort(times);
                    saveReminderTimes(times);
                    updateReminderViews();
                    scheduleAllReminders();
                    Toast.makeText(this, "Da them gio nhac " + time, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Huy", null)
                .show();
    }

    private void showRemoveReminderDialog() {
        ArrayList<String> times = getReminderTimes(prefs);
        if (times.isEmpty()) {
            Toast.makeText(this, "Chua co gio nhac de xoa", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] items = times.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Chon gio muon xoa")
                .setItems(items, (dialog, which) -> {
                    String removed = times.remove(which);
                    saveReminderTimes(times);
                    updateReminderViews();
                    scheduleAllReminders();
                    Toast.makeText(this, "Da xoa gio nhac " + removed, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Dong", null)
                .show();
    }

    private void clearReminderTimes() {
        new AlertDialog.Builder(this)
                .setTitle("Xac nhan")
                .setMessage("Xoa tat ca gio nhac uong nuoc?")
                .setPositiveButton("Xoa", (dialog, which) -> {
                    saveReminderTimes(new ArrayList<>());
                    updateReminderViews();
                    cancelAllReminderAlarms(this);
                    Toast.makeText(this, "Da xoa tat ca gio nhac", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Khong", null)
                .show();
    }

    private void saveReminderTimes(ArrayList<String> times) {
        prefs.edit().putString(KEY_REMINDER_TIMES, joinTimes(times)).apply();
    }

    private void scheduleAllReminders() {
        cancelAllReminderAlarms(this);
        for (String time : getReminderTimes(prefs)) {
            int[] parts = parseTime(time);
            if (parts != null && isTimeInsideFrame(parts[0], parts[1], startHour, startMinute, endHour, endMinute)) {
                scheduleReminder(this, parts[0], parts[1], false);
            }
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATION_PERMISSION);
        }
    }

    private static ArrayList<String> getReminderTimes(SharedPreferences prefs) {
        String saved = prefs.getString(KEY_REMINDER_TIMES, DEFAULT_REMINDER_TIMES);
        ArrayList<String> result = new ArrayList<>();

        if (saved == null || saved.trim().isEmpty()) {
            return result;
        }

        String[] items = saved.split(",");
        for (String item : items) {
            String time = item.trim();
            if (parseTime(time) != null && !result.contains(time)) {
                result.add(time);
            }
        }

        Collections.sort(result);
        return result;
    }

    private static String joinTimes(ArrayList<String> times) {
        StringBuilder builder = new StringBuilder();

        for (int i = 0; i < times.size(); i++) {
            if (i > 0) {
                builder.append(",");
            }
            builder.append(times.get(i));
        }

        return builder.toString();
    }

    private static int[] parseTime(String time) {
        try {
            String[] parts = time.split(":");
            if (parts.length != 2) {
                return null;
            }

            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
                return null;
            }

            return new int[]{hour, minute};
        } catch (Exception e) {
            return null;
        }
    }

    private static String formatTime(int hour, int minute) {
        return String.format(Locale.US, "%02d:%02d", hour, minute);
    }

    private static boolean isTimeInsideFrame(int hour, int minute,
                                             int startHour, int startMinute,
                                             int endHour, int endMinute) {
        int current = hour * 60 + minute;
        int start = startHour * 60 + startMinute;
        int end = endHour * 60 + endMinute;

        if (start == end) {
            return true;
        }

        if (start < end) {
            return current >= start && current <= end;
        }

        return current >= start || current <= end;
    }

    private static void scheduleReminder(Context context, int hour, int minute, boolean forceTomorrow) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        Intent intent = new Intent(context, WaterReminderReceiver.class);
        intent.setAction(ACTION_WATER_REMINDER);
        intent.putExtra("hour", hour);
        intent.putExtra("minute", minute);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCodeForTime(hour, minute),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        if (forceTomorrow || calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        long triggerAt = calendar.getTimeInMillis();

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
            }
        } catch (SecurityException e) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
        }
    }

    private static void cancelAllReminderAlarms(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        Intent oldIntent = new Intent(context, WaterReminderReceiver.class);
        PendingIntent oldPendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                oldIntent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);

        if (oldPendingIntent != null) {
            alarmManager.cancel(oldPendingIntent);
            oldPendingIntent.cancel();
        }

        for (int hour = 0; hour < 24; hour++) {
            for (int minute = 0; minute < 60; minute++) {
                Intent intent = new Intent(context, WaterReminderReceiver.class);
                intent.setAction(ACTION_WATER_REMINDER);

                PendingIntent pendingIntent = PendingIntent.getBroadcast(
                        context,
                        requestCodeForTime(hour, minute),
                        intent,
                        PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);

                if (pendingIntent != null) {
                    alarmManager.cancel(pendingIntent);
                    pendingIntent.cancel();
                }
            }
        }
    }

    private static int requestCodeForTime(int hour, int minute) {
        return REQUEST_CODE_BASE + hour * 60 + minute;
    }

    public static class WaterReminderReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            int hour = intent.getIntExtra("hour", -1);
            int minute = intent.getIntExtra("minute", -1);

            if (hour < 0 || minute < 0) {
                return;
            }

            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String time = formatTime(hour, minute);

            if (!getReminderTimes(prefs).contains(time)) {
                return;
            }

            int startHour = prefs.getInt(KEY_START_HOUR, 7);
            int startMinute = prefs.getInt(KEY_START_MINUTE, 0);
            int endHour = prefs.getInt(KEY_END_HOUR, 22);
            int endMinute = prefs.getInt(KEY_END_MINUTE, 0);

            if (!isTimeInsideFrame(hour, minute, startHour, startMinute, endHour, endMinute)) {
                return;
            }

            showWaterNotification(context);
            scheduleReminder(context, hour, minute, true);
        }

        private void showWaterNotification(Context context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID,
                        "Nhac uong nuoc",
                        NotificationManager.IMPORTANCE_HIGH);

                NotificationManager manager = context.getSystemService(NotificationManager.class);
                if (manager != null) {
                    manager.createNotificationChannel(channel);
                }
            }

            Intent openAppIntent = new Intent(context, MainActivity.class);
            PendingIntent openAppPendingIntent = PendingIntent.getActivity(
                    context,
                    1001,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            NotificationCompat.Builder builder =
                    new NotificationCompat.Builder(context, CHANNEL_ID)
                            .setSmallIcon(android.R.drawable.ic_dialog_info)
                            .setContentTitle("Da den luc uong nuoc!")
                            .setContentText("Uong 1 ly nuoc de giu suc khoe nhe!")
                            .setPriority(NotificationCompat.PRIORITY_HIGH)
                            .setContentIntent(openAppPendingIntent)
                            .setAutoCancel(true);

            NotificationManager manager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

            if (manager != null) {
                manager.notify(1001, builder.build());
            }
        }
    }
}