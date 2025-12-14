package com.example.nexus;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class CalendarActivity extends AppCompatActivity {

    private CalendarView calendarView;
    private EditText titleInput, descriptionInput;
    private RadioGroup typeGroup;
    private Spinner prioritySpinner;
    private Button submitButton;

    private String selectedDate = "2025-01-01";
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

        setContentView(R.layout.calendar_activity);

        calendarView = findViewById(R.id.calendarView);
        titleInput = findViewById(R.id.titleInput);
        descriptionInput = findViewById(R.id.descriptionInput);
        typeGroup = findViewById(R.id.typeGroup);
        prioritySpinner = findViewById(R.id.prioritySpinner);
        submitButton = findViewById(R.id.submitButton);

        // ✅ Get DB helper safely
        databaseHelper =
                SecureDatabaseManager
                        .getInstance()
                        .getDatabaseHelper();

        // Populate Priority Spinner
        ArrayAdapter<CharSequence> adapter =
                ArrayAdapter.createFromResource(
                        this,
                        R.array.priority_options,
                        android.R.layout.simple_spinner_item
                );
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );
        prioritySpinner.setAdapter(adapter);

        // Date selection
        calendarView.setOnDateChangeListener((view, year, month, day) ->
                selectedDate = year + "-" +
                        String.format("%02d", month + 1) + "-" +
                        String.format("%02d", day)
        );

        submitButton.setOnClickListener(v -> saveTask());
    }

    private void saveTask() {
        String title = titleInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();
        String priority = prioritySpinner.getSelectedItem().toString();
        int selectedId = typeGroup.getCheckedRadioButtonId();

        if (selectedId == -1 || title.isEmpty() || description.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        String type =
                ((RadioButton) findViewById(selectedId))
                        .getText()
                        .toString();

        long result =
                databaseHelper.insertTask(
                        selectedDate,
                        title,
                        description,
                        priority,
                        type
                );

        if (result != -1) {
            Toast.makeText(this, "Task Saved!", Toast.LENGTH_SHORT).show();
            titleInput.setText("");
            descriptionInput.setText("");
        } else {
            Toast.makeText(this, "Failed to save task", Toast.LENGTH_SHORT).show();
        }
    }
}
