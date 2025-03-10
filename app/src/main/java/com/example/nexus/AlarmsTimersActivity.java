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
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AlarmsTimersActivity extends AppCompatActivity {

    private AlarmManager alarmManager;
    private RecyclerView alarmTimerRecyclerView;
    private AlarmTimerAdapter adapter;
    private DatabaseManager databaseManager;
    private static final String TAG = "AlarmsTimersActivity"; // Debugging tag

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarmstimers);

        databaseManager = new DatabaseManager(this);
        alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        alarmTimerRecyclerView = findViewById(R.id.alarmTimerRecyclerView);
        alarmTimerRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        loadAlarmsAndTimers();

        Button addTimerButton = findViewById(R.id.addTimerButton);
        Button addAlarmButton = findViewById(R.id.addAlarmButton);

        addTimerButton.setOnClickListener(view -> showAddTimerDialog());
        addAlarmButton.setOnClickListener(view -> showAddAlarmDialog());
    }

    private void loadAlarmsAndTimers() {
        List<AlarmTimerItem> items = databaseManager.getAllAlarmsAndTimers();
        Log.d(TAG, "Loading alarms and timers: " + items.size() + " items found");
        adapter = new AlarmTimerAdapter(this, items, databaseManager);
        alarmTimerRecyclerView.setAdapter(adapter);
    }

    private void showAddTimerDialog() {
        TimerDialog.show(this, (hours, minutes, seconds) -> {
            long timerId = databaseManager.insertTimer(hours, minutes, seconds, true);
            Log.d(TAG, "Inserted timer into DB. ID: " + timerId);
            loadAlarmsAndTimers();

            // Schedule the timer
            long triggerTime = System.currentTimeMillis() + (hours * 3600000L) + (minutes * 60000L) + (seconds * 1000L);
            Log.d(TAG, "Setting timer at: " + triggerTime);
            setExactAlarm(triggerTime);
        });
    }

    public void requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
            startActivity(intent);
            Toast.makeText(this, "Enable 'Alarms & Reminders' permission for Nexus!", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "Not required for this Android version", Toast.LENGTH_SHORT).show();
        }
    }

    public void setExactAlarm(long triggerTime) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.e(TAG, "Exact alarm permission is NOT granted!");
                Toast.makeText(this, "Grant exact alarm permission in settings!", Toast.LENGTH_LONG).show();
                requestExactAlarmPermission();
                return;
            }
        }

        Intent intent = new Intent(this, AlarmReceiver.class);
        intent.setAction("com.example.nexus.ALARM_TRIGGERED");
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, (int) triggerTime, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Log.d(TAG, "Scheduling exact alarm at: " + formatTime(triggerTime));

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            }
            Log.d(TAG, "Alarm set successfully!");
        } catch (SecurityException e) {
            Log.e(TAG, "SecurityException when setting alarm: " + e.getMessage());
        }
    }

    private void showAddAlarmDialog() {
        AlarmDialog.show(this, (time, repeatDays) -> {
            long alarmId = databaseManager.addAlarm(time, repeatDays, true);
            Log.d(TAG, "Inserted alarm into DB. ID: " + alarmId);
            loadAlarmsAndTimers();

            long triggerTime = getTriggerTime(time);
            Log.d(TAG, "Setting exact alarm at: " + triggerTime);
            setExactAlarm(triggerTime);
        });
    }

    private long getTriggerTime(String time) {
        String[] parts = time.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        Calendar now = Calendar.getInstance();
        Calendar alarmTime = Calendar.getInstance();
        alarmTime.set(Calendar.HOUR_OF_DAY, hour);
        alarmTime.set(Calendar.MINUTE, minute);
        alarmTime.set(Calendar.SECOND, 0);
        alarmTime.set(Calendar.MILLISECOND, 0);

        if (alarmTime.before(now)) {
            alarmTime.add(Calendar.DAY_OF_MONTH, 1); // If time has passed, schedule for next day
        }

        long triggerTimeMillis = alarmTime.getTimeInMillis();
        Log.d(TAG, "Parsed time: " + hour + ":" + minute + " -> Trigger time: " + formatTime(triggerTimeMillis));
        return triggerTimeMillis;
    }

    private String formatTime(long millis) {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        return sdf.format(millis);
    }
}
