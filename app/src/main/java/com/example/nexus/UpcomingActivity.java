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
    private boolean sortByPriority = false; // Toggle sorting

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upcoming);

        taskListView = findViewById(R.id.taskListView);
        sortButton = findViewById(R.id.sortButton);
        databaseHelper = new DatabaseHelper(this);

        loadTasks(); // Load tasks sorted by date

        // Toggle sorting when clicking Sort button
        sortButton.setOnClickListener(v -> {
            sortByPriority = !sortByPriority;
            sortTasks();
        });

        // Show description on item click
        taskListView.setOnItemClickListener((parent, view, position, id) -> showDescription(taskList.get(position).description));
    }

    private void loadTasks() {
        taskList = new ArrayList<>();
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT date, title, description, priority FROM tasks ORDER BY date ASC", null);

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

        adapter = new TaskAdapter(this, taskList);
        taskListView.setAdapter(adapter);
    }

    private void sortTasks() {
        if (sortByPriority) {
            Collections.sort(taskList, (task1, task2) -> {
                int priority1 = getPriorityValue(task1.priority);
                int priority2 = getPriorityValue(task2.priority);
                return Integer.compare(priority2, priority1); // Sort: High → Medium → Low
            });
        } else {
            Collections.sort(taskList, Comparator.comparing(task -> task.date)); // Default: Sort by date
        }
        adapter.notifyDataSetChanged();
        taskListView.setAdapter(adapter); // Ensure UI updates correctly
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
