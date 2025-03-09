package com.example.nexus;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class CalendarActivity extends AppCompatActivity {

    private CalendarView calendarView;
    private EditText titleInput, descriptionInput;
    private RadioGroup typeGroup;
    private Spinner prioritySpinner;
    private Button submitButton;
    private String selectedDate = "2025-01-01"; // Default date
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.calendar_activity);

        calendarView = findViewById(R.id.calendarView);
        titleInput = findViewById(R.id.titleInput);
        descriptionInput = findViewById(R.id.descriptionInput);
        typeGroup = findViewById(R.id.typeGroup);
        prioritySpinner = findViewById(R.id.prioritySpinner);
        submitButton = findViewById(R.id.submitButton);
        databaseHelper = new DatabaseHelper(this);

        // Populate Priority Spinner
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.priority_options, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        prioritySpinner.setAdapter(adapter);

        // Set default date selection
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            selectedDate = year + "-" + (month + 1) + "-" + dayOfMonth;
        });

        // Handle Submit Button Click
        submitButton.setOnClickListener(v -> saveTaskToDatabase());
    }

    private void saveTaskToDatabase() {
        String title = titleInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();
        String priority = prioritySpinner.getSelectedItem().toString();
        int selectedId = typeGroup.getCheckedRadioButtonId();

        if (selectedId == -1 || title.isEmpty() || description.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        String type = ((RadioButton) findViewById(selectedId)).getText().toString();

        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("date", selectedDate);
        values.put("title", title);
        values.put("description", description);
        values.put("priority", priority);
        values.put("type", type);

        long newRowId = db.insert("tasks", null, values);
        db.close();

        if (newRowId != -1) {
            Toast.makeText(this, "Task Saved!", Toast.LENGTH_SHORT).show();
            titleInput.setText("");
            descriptionInput.setText("");
        } else {
            Toast.makeText(this, "Failed to save task", Toast.LENGTH_SHORT).show();
        }
    }

    // Database Helper Class
    static class DatabaseHelper extends SQLiteOpenHelper {
        private static final String DATABASE_NAME = "tasks.db";
        private static final int DATABASE_VERSION = 1;

        public DatabaseHelper(Context context) {
            super(context, DATABASE_NAME, null, DATABASE_VERSION);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            String createTable = "CREATE TABLE tasks (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "date TEXT, " +
                    "title TEXT, " +
                    "description TEXT, " +
                    "priority TEXT, " +
                    "type TEXT)";
            db.execSQL(createTable);
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            db.execSQL("DROP TABLE IF EXISTS tasks");
            onCreate(db);
        }
    }
}
