package com.example.nexus;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class LogActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TextView noLogsTextView;
    private Button clearLogButton;

    private DatabaseHelper dbHelper;
    private List<LogItem> logItems;
    private LogAdapter logAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 🔐 SAFETY CHECK
        if (!SecureDatabaseManager.getInstance().isUnlocked()) {
            startActivity(new Intent(this, SplashActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_log);

        // ✅ Get DB helper from SecureDatabaseManager
        dbHelper = SecureDatabaseManager
                .getInstance()
                .getDatabaseHelper();

        recyclerView = findViewById(R.id.recyclerLog);
        noLogsTextView = findViewById(R.id.no_logs_text);
        clearLogButton = findViewById(R.id.btnClearLog);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        loadLogs();

        clearLogButton.setOnClickListener(view ->
                new AlertDialog.Builder(LogActivity.this)
                        .setTitle("Clear Log")
                        .setMessage("Are you sure you want to delete all log entries?")
                        .setPositiveButton("Yes", (dialog, which) -> {
                            dbHelper.clearLogTable();
                            logItems.clear();
                            logAdapter.notifyDataSetChanged();
                            updateEmptyState();
                            Toast.makeText(this, "Log cleared", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("No", null)
                        .show()
        );
    }

    private void loadLogs() {
        logItems = new ArrayList<>();

        Cursor cursor = dbHelper.getDb().rawQuery(
                "SELECT * FROM log ORDER BY timestamp DESC",
                null
        );

        while (cursor.moveToNext()) {
            String type = cursor.getString(cursor.getColumnIndexOrThrow("type"));
            String title = cursor.getString(cursor.getColumnIndexOrThrow("title"));
            String description = cursor.getString(cursor.getColumnIndexOrThrow("description"));
            String timestamp = cursor.getString(cursor.getColumnIndexOrThrow("timestamp"));

            logItems.add(new LogItem(
                    type,
                    title,
                    description != null ? description : "",
                    timestamp
            ));
        }

        cursor.close();

        logAdapter = new LogAdapter(logItems);
        recyclerView.setAdapter(logAdapter);
        updateEmptyState();

        logAdapter.setOnItemClickListener(position -> {
            LogItem item = logItems.get(position);

            String message =
                    "Type: " + item.type +
                            "\n\nTitle: " + item.title +
                            (item.description.isEmpty()
                                    ? ""
                                    : "\n\nDescription: " + item.description) +
                            "\n\nTimestamp: " + item.timestamp;

            new AlertDialog.Builder(this)
                    .setTitle("Log Details")
                    .setMessage(message)
                    .setPositiveButton("OK", null)
                    .show();
        });
    }

    private void updateEmptyState() {
        if (logItems.isEmpty()) {
            noLogsTextView.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            noLogsTextView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    // -----------------------------
    // Log Model
    // -----------------------------
    public static class LogItem {
        String type;
        String title;
        String description;
        String timestamp;

        LogItem(String type, String title, String description, String timestamp) {
            this.type = type;
            this.title = title;
            this.description = description;
            this.timestamp = timestamp;
        }
    }
}
