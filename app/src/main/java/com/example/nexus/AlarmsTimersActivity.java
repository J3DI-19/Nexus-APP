package com.example.nexus;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.Calendar;

public class AlarmsTimersActivity extends AppCompatActivity {

    private Button addAlarmButton, addTimerButton, backButton;
    private ListView alarmTimerListView;
    private ArrayAdapter<String> adapter;
    private ArrayList<String> alarmTimerList = new ArrayList<>();

    private AlarmManager alarmManager;
    private ArrayList<PendingIntent> alarmIntents = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarmstimers);

        addAlarmButton = findViewById(R.id.addAlarmButton);
        addTimerButton = findViewById(R.id.addTimerButton);
        backButton = findViewById(R.id.backButton);
        alarmTimerListView = findViewById(R.id.alarmTimerListView);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, alarmTimerList);
        alarmTimerListView.setAdapter(adapter);

        alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        addAlarmButton.setOnClickListener(view -> showAlarmDialog());
        addTimerButton.setOnClickListener(view -> showTimerDialog());
        backButton.setOnClickListener(view -> finish());

        alarmTimerListView.setOnItemClickListener((parent, view, position, id) -> showDeleteDialog(position));
    }

    private void showAlarmDialog() {
        Calendar calendar = Calendar.getInstance();
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
            calendar.set(Calendar.MINUTE, minute);
            calendar.set(Calendar.SECOND, 0);

            setAlarm(calendar);
            String alarmText = String.format("Alarm set for %02d:%02d", hourOfDay, minute);
            alarmTimerList.add(alarmText);
            adapter.notifyDataSetChanged();
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show();
    }

    private void setAlarm(Calendar calendar) {
        Intent intent = new Intent(this, AlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, alarmIntents.size(), intent, PendingIntent.FLAG_UPDATE_CURRENT);
        alarmIntents.add(pendingIntent);
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        Toast.makeText(this, "Alarm Set!", Toast.LENGTH_SHORT).show();
    }

    private void showTimerDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.timer_input_dialog, null);
        builder.setView(dialogView);
        builder.setTitle("Set Timer");

        TextView inputHours = dialogView.findViewById(R.id.inputHours);
        TextView inputMinutes = dialogView.findViewById(R.id.inputMinutes);
        TextView inputSeconds = dialogView.findViewById(R.id.inputSeconds);
        Button confirmButton = dialogView.findViewById(R.id.confirmButton);

        AlertDialog dialog = builder.create();
        confirmButton.setOnClickListener(v -> {
            int hours = Integer.parseInt(inputHours.getText().toString());
            int minutes = Integer.parseInt(inputMinutes.getText().toString());
            int seconds = Integer.parseInt(inputSeconds.getText().toString());

            long totalMillis = (hours * 3600 + minutes * 60 + seconds) * 1000;
            startTimer(totalMillis);
            String timerText = String.format("Timer set for %02d:%02d:%02d", hours, minutes, seconds);
            alarmTimerList.add(timerText);
            adapter.notifyDataSetChanged();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void startTimer(long durationMillis) {
        new android.os.CountDownTimer(durationMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long secondsLeft = millisUntilFinished / 1000;
                long hours = secondsLeft / 3600;
                long minutes = (secondsLeft % 3600) / 60;
                long seconds = secondsLeft % 60;
                String timerText = String.format("Timer Running: %02d:%02d:%02d", hours, minutes, seconds);
                runOnUiThread(() -> Toast.makeText(AlarmsTimersActivity.this, timerText, Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onFinish() {
                Toast.makeText(AlarmsTimersActivity.this, "Timer Finished!", Toast.LENGTH_SHORT).show();
            }
        }.start();
    }

    private void showDeleteDialog(int position) {
        new AlertDialog.Builder(this)
                .setTitle("Delete")
                .setMessage("Do you want to delete this alarm/timer?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    alarmTimerList.remove(position);
                    adapter.notifyDataSetChanged();
                    cancelAlarm(position);
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void cancelAlarm(int position) {
        if (position < alarmIntents.size()) {
            alarmManager.cancel(alarmIntents.get(position));
            alarmIntents.remove(position);
            Toast.makeText(this, "Alarm Cancelled!", Toast.LENGTH_SHORT).show();
        }
    }
}
