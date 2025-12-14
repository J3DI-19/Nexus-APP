package com.example.nexus;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.app.AlertDialog;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class NotesActivity extends AppCompatActivity {

    private ListView notesListView;
    private Button createNoteButton;

    private ArrayAdapter<String> adapter;
    private ArrayList<String> noteTitles;
    private List<Note> allNotes;

    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 🔐 SAFETY CHECK: DB must be unlocked
        if (!SecureDatabaseManager.getInstance().isUnlocked()) {
            startActivity(new Intent(this, SplashActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_notes);

        notesListView = findViewById(R.id.notesListView);
        createNoteButton = findViewById(R.id.createNoteButton);

        // ✅ Get DB helper from SecureDatabaseManager
        databaseHelper =
                SecureDatabaseManager
                        .getInstance()
                        .getDatabaseHelper();

        createNoteButton.setOnClickListener(v -> {
            Intent intent = new Intent(NotesActivity.this, CreateNoteActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotes();
    }

    private void loadNotes() {
        allNotes = databaseHelper.getAllNotes();
        noteTitles = new ArrayList<>();

        for (Note note : allNotes) {
            noteTitles.add(note.getTitle());
        }

        adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_list_item_1,
                noteTitles
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView text = view.findViewById(android.R.id.text1);
                text.setTextColor(getResources().getColor(R.color.white));
                return view;
            }
        };

        notesListView.setAdapter(adapter);

        // -----------------------------
        // Open note on click
        // -----------------------------
        notesListView.setOnItemClickListener((parent, view, position, id) -> {
            Note selectedNote = allNotes.get(position);

            Intent intent = new Intent(NotesActivity.this, CreateNoteActivity.class);
            intent.putExtra("note_id", selectedNote.getId());
            intent.putExtra("note_title", selectedNote.getTitle());
            // ❌ body intentionally NOT passed anymore
            startActivity(intent);
        });

        // -----------------------------
        // Long press → delete
        // -----------------------------
        notesListView.setOnItemLongClickListener((parent, view, position, id) -> {
            Note selectedNote = allNotes.get(position);

            new AlertDialog.Builder(NotesActivity.this)
                    .setTitle("Delete Note")
                    .setMessage("Are you sure you want to delete this note?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        databaseHelper.deleteNote(selectedNote.getId());
                        allNotes.remove(position);
                        noteTitles.remove(position);
                        adapter.notifyDataSetChanged();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();

            return true;
        });
    }

    // -----------------------------
    // Inner Note model (UPDATED)
    // -----------------------------
    public static class Note {
        private final int id;
        private final String title;

        public Note(int id, String title) {
            this.id = id;
            this.title = title;
        }

        public int getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }
    }
}
