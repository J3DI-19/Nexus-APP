package com.example.nexus;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;

public class ChecklistActivity extends AppCompatActivity {
    private ListView checklistListView;
    private ChecklistAdapter adapter;
    private ArrayList<ChecklistItem> checklistItems;
    private DatabaseHelper databaseHelper;
    private EditText inputTask;
    private Button addButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checklist);

        checklistListView = findViewById(R.id.checklistView);
        inputTask = findViewById(R.id.inputTask);
        addButton = findViewById(R.id.addTaskButton);
        databaseHelper = new DatabaseHelper(this);

        // Load checklist items from database
        loadChecklistItems();

        // ✅ Using ArrayAdapter to fix ListView issue
        adapter = new ChecklistAdapter(this, checklistItems, databaseHelper);
        checklistListView.setAdapter(adapter);

        addButton.setOnClickListener(v -> {
            String taskText = inputTask.getText().toString().trim();
            if (!taskText.isEmpty()) {
                ChecklistItem newItem = new ChecklistItem(taskText, false);
                checklistItems.add(newItem);
                databaseHelper.insertChecklistItem(newItem);
                adapter.notifyDataSetChanged();
                inputTask.setText("");
            }
        });
    }

    private void loadChecklistItems() {
        checklistItems = new ArrayList<>(databaseHelper.getAllChecklistItems());
    }
}
