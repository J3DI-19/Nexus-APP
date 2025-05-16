package com.example.nexus;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import androidx.appcompat.app.AppCompatActivity;
import com.example.nexus.SettingsActivity;


public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Buttons
        Button calendarButton = findViewById(R.id.calendarButton);
        Button checklistButton = findViewById(R.id.checklistButton);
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

        // Checklist Button Click
        checklistButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ChecklistActivity.class);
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

        // History Button Click
//        historyButton.setOnClickListener(v -> {
//            Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
//            startActivity(intent);
//        });
    }
}
