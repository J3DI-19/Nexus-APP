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

        taskList = new ArrayList<>();
        adapter = new TaskAdapter(this, taskList);
        taskListView.setAdapter(adapter);

        loadTasks();

        sortButton.setOnClickListener(v -> {
            sortMode = (sortMode + 1) % 5;
            sortTasks();
            updateSortButtonText();
        });

        taskListView.setOnItemClickListener((parent, view, position, id) ->
                showDescription(taskList.get(position).description));
    }

    private void loadTasks() {
        taskList.clear();
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT date, title, description, priority FROM tasks", null);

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

    private void showDescription(String description) {
        new AlertDialog.Builder(this)
                .setTitle("Task/Event Description")
                .setMessage(description)
                .setPositiveButton("OK", null)
                .show();
    }

    static class DatabaseHelper extends SQLiteOpenHelper {
        private static final String DATABASE_NAME = "tasks.db";
        private static final int DATABASE_VERSION = 1;

        public DatabaseHelper(Context context) {
            super(context, DATABASE_NAME, null, DATABASE_VERSION);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, title TEXT, description TEXT, priority TEXT)");
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            db.execSQL("DROP TABLE IF EXISTS tasks");
            onCreate(db);
        }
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
