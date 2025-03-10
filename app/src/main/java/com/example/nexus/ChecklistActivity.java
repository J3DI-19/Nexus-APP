package com.example.nexus;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;

public class ChecklistActivity extends AppCompatActivity {
    private EditText inputTask;
    private Button addTaskButton;
    private ListView taskListView;
    private ChecklistAdapter adapter;
    private ArrayList<ChecklistItem> taskList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checklist);

        inputTask = findViewById(R.id.inputTask);
        addTaskButton = findViewById(R.id.addTaskButton);
        taskListView = findViewById(R.id.taskListView);

        taskList = new ArrayList<>();
        adapter = new ChecklistAdapter(this, taskList);
        taskListView.setAdapter(adapter);

        addTaskButton.setOnClickListener(view -> {
            String taskText = inputTask.getText().toString().trim();
            if (!taskText.isEmpty()) {
                taskList.add(new ChecklistItem(taskText, false));
                adapter.notifyDataSetChanged();
                inputTask.setText("");
            } else {
                Toast.makeText(this, "Enter a task", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
