package com.example.nexus;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class QuickAddActivity extends AppCompatActivity {

    private EditText dateInput, titleInput, descriptionInput;
    private RadioGroup typeGroup;
    private Spinner prioritySpinner;

    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 🔐 SAFETY CHECK: DB must be unlocked
        if (!SecureDatabaseManager.getInstance().isUnlocked()) {
            startActivity(new Intent(this, SplashActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_quick_add);

        dateInput = findViewById(R.id.dateInput);
        titleInput = findViewById(R.id.titleInput);
        descriptionInput = findViewById(R.id.descriptionInput);
        typeGroup = findViewById(R.id.typeGroup);
        prioritySpinner = findViewById(R.id.prioritySpinner);
        Button submitButton = findViewById(R.id.submitButton);

        // ✅ Get DB helper from SecureDatabaseManager
        databaseHelper =
                SecureDatabaseManager
                        .getInstance()
                        .getDatabaseHelper();

        // Pre-fill today's date (yyyy-MM-dd)
        dateInput.setText(
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.getDefault()
                ).format(new Date())
        );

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

        submitButton.setOnClickListener(v -> saveTask());
    }

    private void saveTask() {

        String date = dateInput.getText().toString().trim();
        String title = titleInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();
        String priority = prioritySpinner.getSelectedItem().toString();

        int selectedId = typeGroup.getCheckedRadioButtonId();

        if (date.isEmpty() || title.isEmpty() ||
                description.isEmpty() || selectedId == -1) {
            Toast.makeText(this,
                    "Please fill in all fields",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        // yyyy-MM-dd validation
        if (!date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            Toast.makeText(this,
                    "Enter date in yyyy-MM-dd format",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String type =
                ((RadioButton) findViewById(selectedId))
                        .getText()
                        .toString();

        long result = databaseHelper.insertTask(
                date,
                title,
                description,
                priority,
                type
        );

        if (result != -1) {
            Toast.makeText(this,
                    "Task Saved!",
                    Toast.LENGTH_SHORT
            ).show();
            finish();
        } else {
            Toast.makeText(this,
                    "Failed to save task",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}
