package com.example.nexus;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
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
    private int sortMode = 0;
    private static final String TAG = "UpcomingActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upcoming);

        taskListView = findViewById(R.id.taskListView);
        sortButton = findViewById(R.id.sortButton);
        databaseHelper = new DatabaseHelper(this);

        taskList = new ArrayList<>();
        adapter = new TaskAdapter(UpcomingActivity.this, taskList);
        taskListView.setAdapter(adapter);

        autoDeletePastTasks();
        loadTasks();

        sortButton.setOnClickListener(v -> {
            sortMode = (sortMode + 1) % 5;
            sortTasks();
            updateSortButtonText();
        });

        taskListView.setOnItemClickListener((parent, view, position, id) ->
                showDescription(taskList.get(position)));
    }

    private void loadTasks() {
        taskList.clear();
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery("SELECT date, title, description, priority FROM tasks", null);
        Log.d(TAG, "Loading tasks... Found " + cursor.getCount() + " tasks.");

        while (cursor.moveToNext()) {
            taskList.add(new Task(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3)
            ));
        }
        cursor.close();
        db.close();

        sortTasks();
    }

    private void sortTasks() {
        switch (sortMode) {
            case 0:
                Collections.sort(taskList, (task1, task2) -> {
                    int priorityComparison = Integer.compare(getPriorityValue(task2.priority), getPriorityValue(task1.priority));
                    return priorityComparison != 0 ? priorityComparison : task1.date.compareTo(task2.date);
                });
                break;
            case 1:
                Collections.sort(taskList, Comparator.comparing(task -> task.date));
                break;
            case 2:
                Collections.sort(taskList, (task1, task2) -> task2.date.compareTo(task1.date));
                break;
            case 3:
                Collections.sort(taskList, (task1, task2) -> Integer.compare(getPriorityValue(task2.priority), getPriorityValue(task1.priority)));
                break;
            case 4:
                Collections.sort(taskList, (task1, task2) -> Integer.compare(getPriorityValue(task1.priority), getPriorityValue(task2.priority)));
                break;
        }
        adapter.notifyDataSetChanged();
    }

    private void updateSortButtonText() {
        switch (sortMode) {
            case 0:
                sortButton.setText("Sort: Default");
                break;
            case 1:
                sortButton.setText("Sort: Nearest Date");
                break;
            case 2:
                sortButton.setText("Sort: Latest Date");
                break;
            case 3:
                sortButton.setText("Sort: High → Low Priority");
                break;
            case 4:
                sortButton.setText("Sort: Low → High Priority");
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

    private void showDescription(Task task) {
        new AlertDialog.Builder(this)
                .setTitle(task.title)
                .setMessage(task.description)
                .setPositiveButton("OK", null)
                .setNegativeButton("Delete", (dialog, which) -> deleteTask(task))
                .show();
    }

    private void deleteTask(Task task) {
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        int rowsDeleted = db.delete("tasks", "title = ? AND description = ?", new String[]{task.title, task.description});

        if (rowsDeleted > 0) {
            // Add to log table
            String timestamp = getCurrentTimestamp(); // make sure this function exists
            ContentValues logValues = new ContentValues();
            logValues.put("type", "task");
            logValues.put("title", task.title);
            logValues.put("description", task.description);
            logValues.put("timestamp", timestamp);
            db.insert("log", null, logValues);

            Toast.makeText(this, "Task deleted", Toast.LENGTH_SHORT).show();
            loadTasks(); // Refresh list
        } else {
            Toast.makeText(this, "Failed to delete task", Toast.LENGTH_SHORT).show();
        }

        db.close();
    }

    //timestamp maker
    private String getCurrentTimestamp() {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault());
        return sdf.format(new java.util.Date());
    }


    static class Task {
        String date, title, description, priority;

        public Task(String date, String title, String description, String priority) {
            this.date = date;
            this.title = title;
            this.description = description;
            this.priority = priority;
        }
    }

    static class TaskAdapter extends ArrayAdapter<Task> {
        public TaskAdapter(Context context, ArrayList<Task> tasks) {
            super(context, android.R.layout.simple_list_item_2, tasks);
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = View.inflate(getContext(), android.R.layout.simple_list_item_2, null);
            }
            Task task = getItem(position);

            TextView text1 = convertView.findViewById(android.R.id.text1);
            TextView text2 = convertView.findViewById(android.R.id.text2);

            text1.setText(task.date);
            text2.setText(task.title);

            text1.setTextColor(Color.WHITE);
            text2.setTextColor(Color.GRAY);

            return convertView;
        }
    }

    private void autoDeletePastTasks() {
        SQLiteDatabase db = databaseHelper.getWritableDatabase();

        String currentDate = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(new java.util.Date());

        Cursor cursor = db.rawQuery(
                "SELECT date, title, description, priority FROM tasks WHERE date < ?",
                new String[]{ currentDate }
        );

        while (cursor.moveToNext()) {
            String date = cursor.getString(0);
            String title = cursor.getString(1);
            String description = cursor.getString(2);

            // Log the deletion
            ContentValues logValues = new ContentValues();
            logValues.put("type", "task");
            logValues.put("title", title);
            logValues.put("description", description);
            logValues.put("timestamp", getCurrentTimestamp());
            db.insert("log", null, logValues);

            // Delete the task
            db.delete("tasks", "title = ? AND description = ?", new String[]{ title, description });
        }

        cursor.close();
        db.close();
    }


}
