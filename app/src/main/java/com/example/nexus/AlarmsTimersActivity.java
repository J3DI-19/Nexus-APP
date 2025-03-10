package com.example.nexus;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TimePicker;
import android.widget.Toast;
import android.widget.ToggleButton;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Calendar;

public class AlarmsTimersActivity extends AppCompatActivity {
    private TimePicker alarmTimePicker;
    private PendingIntent pendingIntent;
    private AlarmManager alarmManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarmstimers);

        alarmTimePicker = findViewById(R.id.timePicker);
        alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
    }

    public void OnToggleClicked(View view) {
        long time;
        ToggleButton toggleButton = (ToggleButton) view;

        if (toggleButton.isChecked()) {
            Toast.makeText(AlarmsTimersActivity.this, "ALARM ON", Toast.LENGTH_SHORT).show();
            Calendar calendar = Calendar.getInstance();

            // Get time from TimePicker
            calendar.set(Calendar.HOUR_OF_DAY, alarmTimePicker.getHour());
            calendar.set(Calendar.MINUTE, alarmTimePicker.getMinute());
            calendar.set(Calendar.SECOND, 0);

            // Create intent for AlarmReceiver
            Intent intent = new Intent(this, AlarmReceiver.class);
            pendingIntent = PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT);

            time = calendar.getTimeInMillis();
            if (System.currentTimeMillis() > time) {
                time += 24 * 60 * 60 * 1000; // Set for next day if time has already passed
            }

            // Set alarm
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, time, pendingIntent);
        } else {
            // Cancel alarm
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent);
                Toast.makeText(AlarmsTimersActivity.this, "ALARM OFF", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
