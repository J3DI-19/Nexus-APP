package com.example.nexus;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class UpcomingActivity extends AppCompatActivity {

    private ListView taskListView;
    private Button sortButton;
    private DatabaseHelper databaseHelper;
    private ArrayList<Task> taskList;
    private TaskAdapter adapter;
    private int sortMode = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upcoming);

        taskListView = findViewById(R.id.taskListView);
        sortButton = findViewById(R.id.sortButton);

        databaseHelper =
                SecureDatabaseManager.getInstance().getDatabaseHelper();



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
                showDescription(taskList.get(position)));
    }

    private void loadTasks() {
        taskList.clear();

        List<Task> dbTasks = databaseHelper.getAllTasks();
        taskList.addAll(dbTasks);

        sortTasks();
    }

    private void sortTasks() {
        switch (sortMode) {
            case 0: // Default
                Collections.sort(taskList, (a, b) -> {
                    int p = Integer.compare(
                            getPriorityValue(b.priority),
                            getPriorityValue(a.priority)
                    );
                    return p != 0 ? p : a.date.compareTo(b.date);
                });
                break;

            case 1: // Nearest date
                Collections.sort(taskList, Comparator.comparing(t -> t.date));
                break;

            case 2: // Latest date
                Collections.sort(taskList, (a, b) -> b.date.compareTo(a.date));
                break;

            case 3: // High → Low priority
                Collections.sort(taskList,
                        (a, b) -> Integer.compare(
                                getPriorityValue(b.priority),
                                getPriorityValue(a.priority)
                        ));
                break;

            case 4: // Low → High priority
                Collections.sort(taskList,
                        (a, b) -> Integer.compare(
                                getPriorityValue(a.priority),
                                getPriorityValue(b.priority)
                        ));
                break;
        }

        adapter.notifyDataSetChanged();
    }

    private void updateSortButtonText() {
        switch (sortMode) {
            case 0: sortButton.setText("Sort: Default"); break;
            case 1: sortButton.setText("Sort: Nearest Date"); break;
            case 2: sortButton.setText("Sort: Latest Date"); break;
            case 3: sortButton.setText("Sort: High → Low Priority"); break;
            case 4: sortButton.setText("Sort: Low → High Priority"); break;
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
                .setNegativeButton("Delete", (d, w) -> deleteTask(task))
                .show();
    }

    private void deleteTask(Task task) {
        boolean deleted = databaseHelper.deleteTaskByContent(
                task.title,
                task.description
        );

        if (deleted) {
            Toast.makeText(this, "Task deleted", Toast.LENGTH_SHORT).show();
            loadTasks();
        } else {
            Toast.makeText(this, "Failed to delete task", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------- Models & Adapter ----------------

    public static class Task {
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
                convertView = View.inflate(
                        getContext(),
                        android.R.layout.simple_list_item_2,
                        null
                );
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
}
