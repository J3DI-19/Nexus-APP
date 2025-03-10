package com.example.nexus;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class AlarmsTimersActivity extends AppCompatActivity {

    private Button addAlarmButton, addTimerButton, backButton, stopAlarmsButton;
    private ListView alarmTimerListView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarmstimers);

        addAlarmButton = findViewById(R.id.addAlarmButton);
        addTimerButton = findViewById(R.id.addTimerButton);
        backButton = findViewById(R.id.backButton);
        stopAlarmsButton = findViewById(R.id.stopAlarmsButton);
        alarmTimerListView = findViewById(R.id.alarmTimerListView);

        addAlarmButton.setOnClickListener(v -> showAddAlarmDialog());
        addTimerButton.setOnClickListener(v -> showAddTimerDialog());
        backButton.setOnClickListener(v -> finish());
        stopAlarmsButton.setOnClickListener(v -> stopAllAlarms());
    }

    private void showAddAlarmDialog() {
        // Implement alarm setting logic
        Toast.makeText(this, "Add Alarm Clicked!", Toast.LENGTH_SHORT).show();
    }

    private void showAddTimerDialog() {
        TimerInputDialog.showTimerDialog(this, (hours, minutes, seconds) -> {
            Toast.makeText(this, "Timer Set: " + hours + "h " + minutes + "m " + seconds + "s", Toast.LENGTH_SHORT).show();
        });
    }

    private void stopAllAlarms() {
        AlarmReceiver.stopAlarm();
        Toast.makeText(this, "All alarms stopped!", Toast.LENGTH_SHORT).show();
    }
}
