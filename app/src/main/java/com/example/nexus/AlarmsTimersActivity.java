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

public class AlarmsTimersActivity extends AppCompatActivity {
    private AlarmManager alarmManager;
    private RecyclerView alarmTimerRecyclerView;
    private AlarmTimerAdapter adapter;
    private DatabaseHelper databaseHelper;
    private static final String TAG = "AlarmsTimersActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarmstimers);

        Button addTimerButton = findViewById(R.id.addTimerButton);
        addTimerButton.setOnClickListener(v -> {
            TimerDialog.show(this, (hours, minutes, seconds) -> {
                long totalMillis = (hours * 3600L + minutes * 60L + seconds) * 1000L;
                DatabaseHelper db = new DatabaseHelper(this);
                db.insertTimer(hours, minutes, seconds, true);

                AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
                Intent intent = new Intent(this, AlarmReceiver.class);
                intent.setAction("com.example.nexus.ALARM_TRIGGERED");

                PendingIntent pendingIntent = PendingIntent.getBroadcast(
                        this,
                        (int) System.currentTimeMillis(),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (!alarmManager.canScheduleExactAlarms()) {
                        Toast.makeText(this, "Enable exact alarm permission in settings", Toast.LENGTH_LONG).show();
                        startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
                        return;
                    }
                }

                try {
                    long triggerTime = System.currentTimeMillis() + totalMillis;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
                    } else {
                        alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
                    }

                    Toast.makeText(this, "Timer set successfully!", Toast.LENGTH_SHORT).show();
                    loadAlarmsAndTimers(); // Refresh the list
                } catch (SecurityException e) {
                    Toast.makeText(this, "Exact alarm permission not granted", Toast.LENGTH_LONG).show();
                    e.printStackTrace();
                }
            });

        });

        databaseHelper = new DatabaseHelper(this);
        alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        alarmTimerRecyclerView = findViewById(R.id.alarmTimerRecyclerView);
        alarmTimerRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        checkExactAlarmPermission(); // ✅ Check permission right at start
        loadAlarmsAndTimers();       // Load existing alarms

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
        adapter = new AlarmTimerAdapter(this, items, databaseHelper);
        alarmTimerRecyclerView.setAdapter(adapter);
    }

    private void showAddAlarmDialog() {
        AlarmDialog.show(this, (time, repeatDays) -> {
            long alarmId = databaseHelper.insertAlarm(time, repeatDays, true);
            Log.d(TAG, "Inserted alarm into DB. ID: " + alarmId);
            loadAlarmsAndTimers(); // Refresh the UI

            long triggerTime = getTriggerTime(time);
            setExactAlarm(triggerTime);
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

    private void setExactAlarm(long triggerTime) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.e(TAG, "Exact alarm permission is NOT granted!");
                Toast.makeText(this, "Grant exact alarm permission in settings!", Toast.LENGTH_LONG).show();
                requestExactAlarmPermission();
                return;
            }
        }

        try {
            Intent intent = new Intent(this, AlarmReceiver.class);
            intent.setAction("com.example.nexus.ALARM_TRIGGERED");
            PendingIntent pendingIntent = PendingIntent.getBroadcast(this, (int) triggerTime, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Log.d(TAG, "Scheduling exact alarm at: " + triggerTime);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            }

            Log.d(TAG, "Alarm set successfully!");
            loadAlarmsAndTimers();
        } catch (SecurityException e) {
            Log.e(TAG, "SecurityException when setting alarm: " + e.getMessage());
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
        loadAlarmsAndTimers(); // Refresh when returning
    }

}

