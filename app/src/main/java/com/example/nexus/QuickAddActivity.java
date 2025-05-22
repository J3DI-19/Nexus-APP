package com.example.nexus;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class QuickAddActivity extends AppCompatActivity {

    private EditText dateInput, titleInput, descriptionInput;
    private RadioGroup typeGroup;
    private Spinner prioritySpinner;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quick_add);

        dateInput = findViewById(R.id.dateInput);

// Pre-fill today's date in yyyy-MM-dd format
        dateInput.setText(new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                .format(new java.util.Date()));


        titleInput = findViewById(R.id.titleInput);
        descriptionInput = findViewById(R.id.descriptionInput);
        typeGroup = findViewById(R.id.typeGroup);
        prioritySpinner = findViewById(R.id.prioritySpinner);
        Button submitButton = findViewById(R.id.submitButton);
        databaseHelper = new DatabaseHelper(this);

        // Populate Priority Spinner
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.priority_options, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        prioritySpinner.setAdapter(adapter);

        submitButton.setOnClickListener(v -> saveTaskToDatabase());
    }

    private void saveTaskToDatabase() {
        String date = dateInput.getText().toString().trim();
        String title = titleInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();
        String priority = prioritySpinner.getSelectedItem().toString();
        int selectedId = typeGroup.getCheckedRadioButtonId();

        if (date.isEmpty() || title.isEmpty() || description.isEmpty() || selectedId == -1) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Regex check for yyyy-MM-dd format
        if (!date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            Toast.makeText(this, "Enter date in yyyy-MM-dd format", Toast.LENGTH_SHORT).show();
            return;
        }

        String type = ((RadioButton) findViewById(selectedId)).getText().toString();
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("date", date);
        values.put("title", title);
        values.put("description", description);
        values.put("priority", priority);
        values.put("type", type);

        long newRowId = db.insert("tasks", null, values);
        db.close();

        if (newRowId != -1) {
            Toast.makeText(this, "Task Saved!", Toast.LENGTH_SHORT).show();
            finish(); // Closes QuickAddActivity and returns to previous (main) screen
        } else {
            Toast.makeText(this, "Failed to save task", Toast.LENGTH_SHORT).show();
        }
    }
}
