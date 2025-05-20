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

public class AlarmsTimersActivity extends AppCompatActivity implements AlarmTimerAdapter.OnEnableToggleListener {
    private static final String TAG = "AlarmsTimersActivity";

    private AlarmManager alarmManager;
    private RecyclerView alarmTimerRecyclerView;
    private AlarmTimerAdapter adapter;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarmstimers);

        databaseHelper = new DatabaseHelper(this);
        alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        alarmTimerRecyclerView = findViewById(R.id.alarmTimerRecyclerView);
        alarmTimerRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        checkExactAlarmPermission(); // Check permission

        loadAlarmsAndTimers(); // Load and show existing alarms/timers

        Button addTimerButton = findViewById(R.id.addTimerButton);
        addTimerButton.setOnClickListener(v -> {
            TimerDialog.show(this, (hours, minutes, seconds) -> {
                long totalMillis = (hours * 3600L + minutes * 60L + seconds) * 1000L;
                databaseHelper.insertTimer(hours, minutes, seconds, true);

                Toast.makeText(this, "Timer added. Enable it to start.", Toast.LENGTH_SHORT).show();

                loadAlarmsAndTimers(); // Refresh UI
            });
        });

        Button addAlarmButton = findViewById(R.id.addAlarmButton);
        addAlarmButton.setOnClickListener(v -> showAddAlarmDialog());
    }

    private void checkExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Toast.makeText(this, "Enable Exact Alarm Permission", Toast.LENGTH_LONG).show();
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(intent);
            }
        }
    }

    private void loadAlarmsAndTimers() {
        List<AlarmTimerAdapter.AlarmTimerItem> items = databaseHelper.getAllAlarmsAndTimers();
        Log.d(TAG, "Loading alarms and timers: " + items.size() + " items found");

        adapter = new AlarmTimerAdapter(this, items, databaseHelper, this);
        alarmTimerRecyclerView.setAdapter(adapter);
    }

    private void showAddAlarmDialog() {
        AlarmDialog.show(this, (time, repeatDays) -> {
            long alarmId = databaseHelper.insertAlarm(time, repeatDays, true);
            Log.d(TAG, "Inserted alarm into DB. ID: " + alarmId);
            loadAlarmsAndTimers(); // Refresh UI
        });
    }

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

    // Called when user toggles enable checkbox in adapter
    @Override
    public void onEnableToggled(AlarmTimerAdapter.AlarmTimerItem item, boolean isEnabled) {
        if (isEnabled) {
            scheduleAlarmOrTimer(item);
        } else {
            cancelAlarmOrTimer(item);
        }
    }

    // Called when user deletes alarm/timer in adapter
    @Override
    public void onDeleteRequested(AlarmTimerAdapter.AlarmTimerItem item) {
        if (item.isEnabled()) {
            cancelAlarmOrTimer(item);
        }
    }

    private void scheduleAlarmOrTimer(AlarmTimerAdapter.AlarmTimerItem item) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "Please grant exact alarm permission", Toast.LENGTH_LONG).show();
            requestExactAlarmPermission();
            return;
        }

        try {
            Intent intent = new Intent(this, AlarmReceiver.class);
            intent.setAction("com.example.nexus.ALARM_TRIGGERED");

            // Use unique request code based on item ID for pending intent
            PendingIntent pendingIntent = PendingIntent.getBroadcast(this, (int) item.getId(), intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            long triggerTime;

            if (item.getType().equals("Timer")) {
                // For timers, calculate triggerTime as current + duration
                String[] parts = item.getTime().split(":");
                int hours = Integer.parseInt(parts[0]);
                int minutes = Integer.parseInt(parts[1]);
                int seconds = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;

                long totalMillis = (hours * 3600L + minutes * 60L + seconds) * 1000L;
                triggerTime = System.currentTimeMillis() + totalMillis;
            } else {
                // For alarms, calculate triggerTime based on time string
                triggerTime = getTriggerTime(item.getTime());
            }

            Log.d(TAG, "Scheduling alarm/timer (ID " + item.getId() + ") at: " + triggerTime);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            }

            Toast.makeText(this, item.getType() + " enabled", Toast.LENGTH_SHORT).show();

        } catch (SecurityException e) {
            Log.e(TAG, "Failed to schedule alarm/timer: " + e.getMessage());
            Toast.makeText(this, "Permission denied to set alarm/timer", Toast.LENGTH_LONG).show();
        }
    }

    private void cancelAlarmOrTimer(AlarmTimerAdapter.AlarmTimerItem item) {
        try {
            Intent intent = new Intent(this, AlarmReceiver.class);
            intent.setAction("com.example.nexus.ALARM_TRIGGERED");

            PendingIntent pendingIntent = PendingIntent.getBroadcast(this, (int) item.getId(), intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            alarmManager.cancel(pendingIntent);

            Toast.makeText(this, item.getType() + " disabled", Toast.LENGTH_SHORT).show();

            Log.d(TAG, "Canceled alarm/timer with ID " + item.getId());
        } catch (Exception e) {
            Log.e(TAG, "Failed to cancel alarm/timer: " + e.getMessage());
        }
    }

    private void requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
            startActivity(intent);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAlarmsAndTimers(); // Refresh UI in case user granted permissions or changed alarms
    }
}
