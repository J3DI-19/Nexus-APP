package com.example.nexus;

import android.app.AlertDialog;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class UpcomingActivity extends AppCompatActivity {

    private ListView taskListView;
    private Button sortButton;
    private DatabaseHelper databaseHelper;
    private ArrayList<Task> taskList;
    private TaskAdapter adapter;

    private int sortMode = 0; // 0 = Default, 1 = Nearest Date, 2 = Latest Date, 3 = Priority High → Low, 4 = Priority Low → High

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upcoming);

        taskListView = findViewById(R.id.taskListView);
        sortButton = findViewById(R.id.sortButton);
        databaseHelper = new DatabaseHelper(this);

        loadTasks(); // Load tasks initially in "Default" mode

        // Toggle sorting when clicking Sort button
        sortButton.setOnClickListener(v -> {
            sortMode = (sortMode + 1) % 5; // Cycle through sorting modes
            sortTasks();
            updateSortButtonText();
        });

        // Show description on item click
        taskListView.setOnItemClickListener((parent, view, position, id) -> showDescription(taskList.get(position).description));
    }

    private void loadTasks() {
        taskList = new ArrayList<>();
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT date, title, description, priority FROM tasks", null);

        while (cursor.moveToNext()) {
            taskList.add(new Task(
                    cursor.getString(0), // Date
                    cursor.getString(1), // Title
                    cursor.getString(2), // Description
                    cursor.getString(3)  // Priority
            ));
        }
        cursor.close();
        db.close();

        sortTasks(); // Apply sorting after loading tasks
    }

    private void sortTasks() {
        switch (sortMode) {
            case 0: // Default: Nearest date first, but with High → Medium → Low priority
                Collections.sort(taskList, (task1, task2) -> {
                    int priorityComparison = Integer.compare(getPriorityValue(task2.priority), getPriorityValue(task1.priority));
                    if (priorityComparison != 0) return priorityComparison; // Sort by priority first
                    return task1.date.compareTo(task2.date); // Then sort by date
                });
                break;
            case 1: // Sort by Nearest Date (Ascending)
                Collections.sort(taskList, Comparator.comparing(task -> task.date));
                break;
            case 2: // Sort by Latest Date (Descending)
                Collections.sort(taskList, (task1, task2) -> task2.date.compareTo(task1.date));
                break;
            case 3: // Sort by Priority (High → Low)
                Collections.sort(taskList, (task1, task2) -> {
                    int priorityComparison = Integer.compare(getPriorityValue(task2.priority), getPriorityValue(task1.priority));
                    if (priorityComparison != 0) return priorityComparison; // Sort by priority first
                    return task1.date.compareTo(task2.date); // Then sort by date
                });
                break;
            case 4: // Sort by Priority (Low → High)
                Collections.sort(taskList, (task1, task2) -> {
                    int priorityComparison = Integer.compare(getPriorityValue(task1.priority), getPriorityValue(task2.priority));
                    if (priorityComparison != 0) return priorityComparison; // Sort by priority first
                    return task1.date.compareTo(task2.date); // Then sort by date
                });
                break;
        }
        adapter.notifyDataSetChanged();
    }

    private void updateSortButtonText() {
        switch (sortMode) {
            case 0:
                sortButton.setText(R.string.sort_by_nearest_date);
                break;
            case 1:
                sortButton.setText(R.string.sort_by_latest_date);
                break;
            case 2:
                sortButton.setText(R.string.sort_by_priority_high_low);
                break;
            case 3:
                sortButton.setText(R.string.sort_by_priority_low_high);
                break;
            case 4:
                sortButton.setText(R.string.sort_by_default_2);
                break;
        }
    }

    private int getPriorityValue(String priority) {
        switch (priority) {
            case "High": return 3;
            case "Medium": return 2;
            case "Low": return 1;
            default: return 0;
        }
    }

    private void showDescription(String description) {
        new AlertDialog.Builder(this)
                .setTitle("Task/Event Description")
                .setMessage(description)
                .setPositiveButton("OK", null)
                .show();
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

    // Task Model Class
    static class Task {
        String date, title, description, priority;

        public Task(String date, String title, String description, String priority) {
            this.date = date;
            this.title = title;
            this.description = description;
            this.priority = priority;
        }
    }

    // Custom Adapter for ListView
    static class TaskAdapter extends ArrayAdapter<Task> {
        public TaskAdapter(Context context, ArrayList<Task> tasks) {
            super(context, 0, tasks);
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = View.inflate(getContext(), android.R.layout.simple_list_item_2, null);
            }

            Task task = getItem(position);
            ((TextView) convertView.findViewById(android.R.id.text1)).setText(task.date);
            ((TextView) convertView.findViewById(android.R.id.text2)).setText(task.title);

            return convertView;
        }
    }
}
