package com.example.nexus;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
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
        setContentView(R.layout.activity_notes);

        notesListView = findViewById(R.id.notesListView);
        createNoteButton = findViewById(R.id.createNoteButton);
        databaseHelper = new DatabaseHelper(this);

        createNoteButton.setOnClickListener(v -> {
            Intent intent = new Intent(NotesActivity.this, CreateNoteActivity.class);
            startActivity(intent);
        });

        // Set click listener for the ListView items
        notesListView.setOnItemClickListener((parent, view, position, id) -> {
            // Get the selected note
            Note selectedNote = allNotes.get(position);

            // Create an intent to open CreateNoteActivity with the note's data
            Intent intent = new Intent(NotesActivity.this, CreateNoteActivity.class);
            intent.putExtra("note_id", selectedNote.getId());  // Pass the note ID
            intent.putExtra("note_title", selectedNote.getTitle());  // Pass the note title
            intent.putExtra("note_body", selectedNote.getBody());  // Pass the note body
            startActivity(intent);  // Open CreateNoteActivity with the note data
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

        // Using a custom ArrayAdapter to set the text color
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, noteTitles) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView text = view.findViewById(android.R.id.text1);

                // Set custom text color here
                text.setTextColor(getResources().getColor(R.color.white)); // Replace with your color resource

                return view;
            }
        };

        notesListView.setAdapter(adapter);
    }

    // Inner Note model class
    public static class Note {
        private int id;
        private String title;
        private String body;

        public Note(int id, String title, String body) {
            this.id = id;
            this.title = title;
            this.body = body;
        }

        public int getId() { return id; }
        public String getTitle() { return title; }
        public String getBody() { return body; }
    }
}
