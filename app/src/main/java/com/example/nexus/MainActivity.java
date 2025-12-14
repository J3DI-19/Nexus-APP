package com.example.nexus;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import androidx.appcompat.app.AppCompatActivity;
import com.example.nexus.SettingsActivity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.os.Build;
import android.util.Log;


public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!SecureDatabaseManager.getInstance().isUnlocked()) {
            // Safety net: DB must never be accessed without unlock
            startActivity(new Intent(this, SplashActivity.class));
            finish();
            return;
        }


        setContentView(R.layout.activity_main);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        1001
                );
            }
        }


        // TEMP: Manually trigger the notification logic for testing
       // MidnightTaskNotifier.triggerTestNotification(this);

        scheduleMidnightTaskNotification();

        // Buttons
        Button calendarButton = findViewById(R.id.calendarButton);
        Button notesButton = findViewById(R.id.notesButton);
        Button alarmsTimersButton = findViewById(R.id.alarmsTimersButton);
        Button quickAddButton = findViewById(R.id.quickAddButton);
        Button upcomingButton = findViewById(R.id.upcomingButton);

        // Icons
        ImageButton settingsButton = findViewById(R.id.settingsButton);
        ImageButton historyButton = findViewById(R.id.historyButton);

        // Calendar Button Click
        calendarButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, CalendarActivity.class);
            startActivity(intent);
        });


        // Notes Button Click
        notesButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, NotesActivity.class);
            startActivity(intent);
        });

        // Alarms & Timers Button Click
        alarmsTimersButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AlarmsTimersActivity.class);
            startActivity(intent);
        });

        // Quick Add Button Click
        quickAddButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, QuickAddActivity.class);
            startActivity(intent);
        });

        // Upcoming Button Click (Highlighted)
        upcomingButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, UpcomingActivity.class);
            startActivity(intent);
        });

        // Settings Button Click
        settingsButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(intent);
        });

        // History/Log Button Click
        historyButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, LogActivity.class);
            startActivity(intent);
        });
    }

    private void scheduleMidnightTaskNotification() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, MidnightTaskNotifier.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                9999,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );


        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);
        calendar.set(java.util.Calendar.MINUTE, 0);
        calendar.set(java.util.Calendar.SECOND, 0);
        calendar.set(java.util.Calendar.MILLISECOND, 0);

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1);
        }

        try {
            boolean canScheduleExact = true;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                canScheduleExact = alarmManager.canScheduleExactAlarms();
                if (!canScheduleExact) {
                    Intent exactAlarmIntent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    exactAlarmIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(exactAlarmIntent);
                    return; // Wait for user to allow, then try again later
                }
            }

            if (canScheduleExact) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
                Log.d("MidnightTask", "Exact alarm scheduled for " + calendar.getTime());
            }

        } catch (SecurityException e) {
            Log.e("MidnightTask", "Cannot schedule exact alarm: " + e.getMessage());
        }
    }


}
