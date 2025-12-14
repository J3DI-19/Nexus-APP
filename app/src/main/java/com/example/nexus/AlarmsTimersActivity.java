package com.example.nexus;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Calendar;
import java.util.List;

public class AlarmsTimersActivity extends AppCompatActivity
        implements AlarmTimerAdapter.OnEnableToggleListener {

    private static final String TAG = "AlarmsTimersActivity";

    private AlarmManager alarmManager;
    private RecyclerView alarmTimerRecyclerView;
    private AlarmTimerAdapter adapter;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 🔐 SAFETY CHECK
        if (!SecureDatabaseManager.getInstance().isUnlocked()) {
            startActivity(new Intent(this, SplashActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_alarmstimers);

        databaseHelper =
                SecureDatabaseManager
                        .getInstance()
                        .getDatabaseHelper();

        alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        alarmTimerRecyclerView = findViewById(R.id.alarmTimerRecyclerView);
        alarmTimerRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        checkExactAlarmPermission();
        loadAlarmsAndTimers();

        Button addTimerButton = findViewById(R.id.addTimerButton);
        addTimerButton.setOnClickListener(v -> {
            TimerDialog.show(this, (name, hours, minutes, seconds) -> {
                databaseHelper.insertTimer(name, hours, minutes, seconds, false);
                Toast.makeText(this, "Timer added. Enable it to start.", Toast.LENGTH_SHORT).show();
                loadAlarmsAndTimers();
            });
        });

        Button addAlarmButton = findViewById(R.id.addAlarmButton);
        addAlarmButton.setOnClickListener(v -> showAddAlarmDialog());
    }

    // --------------------------------------------------
    // Permissions
    // --------------------------------------------------

    private void checkExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "Enable Exact Alarm Permission", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
        }
    }

    // --------------------------------------------------
    // Load
    // --------------------------------------------------

    private void loadAlarmsAndTimers() {
        List<AlarmTimerAdapter.AlarmTimerItem> items =
                databaseHelper.getAllAlarmsAndTimers();

        Log.d(TAG, "Loaded " + items.size() + " alarms/timers");

        adapter = new AlarmTimerAdapter(this, items, databaseHelper, this);
        alarmTimerRecyclerView.setAdapter(adapter);
    }

    // --------------------------------------------------
    // Add Alarm
    // --------------------------------------------------

    private void showAddAlarmDialog() {
        AlarmDialog.show(this, (name,time, repeatDays) -> {

            long alarmId =
                    databaseHelper.insertAlarm(name, time, repeatDays, true);

            Log.d(TAG, "Inserted alarm ID: " + alarmId);

            AlarmTimerAdapter.AlarmTimerItem item =
                    new AlarmTimerAdapter.AlarmTimerItem(
                            alarmId,
                            time,
                            "Alarm",
                            repeatDays,
                            name,
                            true
                    );

            scheduleAlarmOrTimer(item);   // 🔥 CRITICAL FIX

            loadAlarmsAndTimers();
        });
    }

    // --------------------------------------------------
    // Enable / Disable
    // --------------------------------------------------

    @Override
    public void onEnableToggled(
            AlarmTimerAdapter.AlarmTimerItem item,
            boolean isEnabled
    ) {
        // ✅ UPDATE DB FIRST
        databaseHelper.updateEnabledStatus(item.getId(), isEnabled);

        // ✅ UPDATE IN-MEMORY MODEL
        item.setEnabled(isEnabled);

        // ✅ THEN schedule / cancel
        if (isEnabled) {
            scheduleAlarmOrTimer(item);
        } else {
            cancelAlarmOrTimer(item);
        }
    }


    @Override
    public void onDeleteRequested(AlarmTimerAdapter.AlarmTimerItem item) {
        item.setEnabled(true); // force cancel even if UI state desynced
        cancelAlarmOrTimer(item);
        databaseHelper.deleteAlarmOrTimer(item.getId());
        loadAlarmsAndTimers();
    }

    // --------------------------------------------------
    // Scheduling
    // --------------------------------------------------

    private void scheduleAlarmOrTimer(AlarmTimerAdapter.AlarmTimerItem item) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !alarmManager.canScheduleExactAlarms()) {
            requestExactAlarmPermission();
            return;
        }

        boolean isTimer = item.getType().equals("Timer");

        // 🔁 REPEATING ALARMS
        if (!isTimer &&
                item.getRepeatDays() != null &&
                !item.getRepeatDays().trim().isEmpty()) {

            scheduleRepeatingAlarm(item);

            Log.d(TAG, "Scheduled repeating alarm: " + item.getRepeatDays());
            return;
        }

        try {
            Intent intent = new Intent(
                    this,
                    isTimer ? TimerReceiver.class : AlarmReceiver.class
            );

            intent.setAction(
                    isTimer
                            ? "com.example.nexus.TIMER_ENDED"
                            : "com.example.nexus.ALARM_TRIGGERED"
            );

            if (isTimer) {
                intent.putExtra("TIMER_ID", item.getId());
            } else {
                intent.putExtra("alarm_id", item.getId());
                intent.putExtra("alarm_time", item.getTime());
                intent.putExtra("alarm_name", item.getName());
            }

            int requestCode = isTimer
                    ? (int) (item.getId() + 10_000)
                    : (int) item.getId();

            PendingIntent pendingIntent =
                    PendingIntent.getBroadcast(
                            this,
                            requestCode,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT |
                                    PendingIntent.FLAG_IMMUTABLE
                    );

            long triggerTime;

            if (isTimer) {
                String[] p = item.getTime().split(":");
                long millis =
                        (Integer.parseInt(p[0]) * 3600L +
                                Integer.parseInt(p[1]) * 60L +
                                (p.length > 2 ? Integer.parseInt(p[2]) : 0))
                                * 1000L;
                triggerTime = System.currentTimeMillis() + millis;
            } else {
                triggerTime = getTriggerTime(item.getTime());
            }

            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
            );

            Log.d(TAG, "Scheduled " + item.getType() + " at " + triggerTime);

        } catch (Exception e) {
            Log.e(TAG, "Schedule failed", e);
        }
    }

    // --------------------------------------------------
    // Cancel
    // --------------------------------------------------

    private void cancelAlarmOrTimer(AlarmTimerAdapter.AlarmTimerItem item) {

        boolean isTimer = item.getType().equals("Timer");

        try {
            if (isTimer) {
                Intent intent = new Intent(this, TimerReceiver.class);
                intent.setAction("com.example.nexus.TIMER_ENDED");
                Log.d("TIMER_DEBUG", "Canceling timer " + item.getId());


                PendingIntent pi =
                        PendingIntent.getBroadcast(
                                this,
                                (int) (item.getId() + 10_000),
                                intent,
                                PendingIntent.FLAG_UPDATE_CURRENT |
                                        PendingIntent.FLAG_IMMUTABLE
                        );
                alarmManager.cancel(pi);
                return;
            }

            if (item.getRepeatDays() != null &&
                    !item.getRepeatDays().trim().isEmpty()) {

                cancelRepeatingAlarm(item);

            } else {
                Intent intent = new Intent(this, AlarmReceiver.class);
                PendingIntent pi =
                        PendingIntent.getBroadcast(
                                this,
                                (int) item.getId(),
                                intent,
                                PendingIntent.FLAG_UPDATE_CURRENT |
                                        PendingIntent.FLAG_IMMUTABLE
                        );
                alarmManager.cancel(pi);
            }

            Log.d(TAG, "Canceled alarm ID=" + item.getId());

        } catch (Exception e) {
            Log.e(TAG, "Cancel failed", e);
        }
    }

    // --------------------------------------------------
    // Helpers
    // --------------------------------------------------

    private long getTriggerTime(String time) {
        String[] parts = time.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        Calendar alarmTime = Calendar.getInstance();
        alarmTime.set(Calendar.HOUR_OF_DAY, hour);
        alarmTime.set(Calendar.MINUTE, minute);
        alarmTime.set(Calendar.SECOND, 0);
        alarmTime.set(Calendar.MILLISECOND, 0);

        if (alarmTime.before(Calendar.getInstance())) {
            alarmTime.add(Calendar.DAY_OF_MONTH, 1);
        }

        return alarmTime.getTimeInMillis();
    }

    private void scheduleRepeatingAlarm(
            AlarmTimerAdapter.AlarmTimerItem item
    ) {
        String[] parts = item.getTime().split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        for (String day : item.getRepeatDays().split(", ")) {

            int dayOfWeek = getCalendarDayFromString(day);
            if (dayOfWeek == -1) continue;

            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.DAY_OF_WEEK, dayOfWeek);
            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, minute);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
                cal.add(Calendar.WEEK_OF_YEAR, 1);
            }

            int requestCode = (int) (item.getId() * 10 + dayOfWeek);

            Intent intent = new Intent(this, AlarmReceiver.class);
            intent.setAction("com.example.nexus.ALARM_TRIGGERED");
            intent.putExtra("alarm_id", item.getId());
            intent.putExtra("alarm_time", item.getTime());
            intent.putExtra("repeat_day", day);

            PendingIntent pi =
                    PendingIntent.getBroadcast(
                            this,
                            requestCode,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT |
                                    PendingIntent.FLAG_IMMUTABLE
                    );

            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    cal.getTimeInMillis(),
                    pi
            );

            Log.d(TAG, "Scheduled repeating alarm: " + day);
        }
    }

    private void cancelRepeatingAlarm(AlarmTimerAdapter.AlarmTimerItem item) {
        for (String day : item.getRepeatDays().split(", ")) {

            int dayOfWeek = getCalendarDayFromString(day);
            if (dayOfWeek == -1) continue;

            int requestCode = (int) (item.getId() * 10 + dayOfWeek);

            Intent intent = new Intent(this, AlarmReceiver.class);
            PendingIntent pi =
                    PendingIntent.getBroadcast(
                            this,
                            requestCode,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT |
                                    PendingIntent.FLAG_IMMUTABLE
                    );

            alarmManager.cancel(pi);
        }
    }

    private int getCalendarDayFromString(String day) {
        switch (day) {
            case "Sunday": return Calendar.SUNDAY;
            case "Monday": return Calendar.MONDAY;
            case "Tuesday": return Calendar.TUESDAY;
            case "Wednesday": return Calendar.WEDNESDAY;
            case "Thursday": return Calendar.THURSDAY;
            case "Friday": return Calendar.FRIDAY;
            case "Saturday": return Calendar.SATURDAY;
            default: return -1;
        }
    }


    private void requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAlarmsAndTimers();
    }
}
