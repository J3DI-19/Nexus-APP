package com.example.nexus;

import android.content.ContentValues;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class CreateNoteActivity extends AppCompatActivity {

    private EditText noteTitleInput, noteBodyInput;
    private Button saveNoteButton;
    private DatabaseHelper databaseHelper;
    private int noteId = -1; // To store the ID of the note if editing

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_note);

        noteTitleInput = findViewById(R.id.noteTitleInput);
        noteBodyInput = findViewById(R.id.noteBodyInput);
        saveNoteButton = findViewById(R.id.saveNoteButton);
        databaseHelper = new DatabaseHelper(this);

        // Get the data from the Intent if we're editing an existing note
        Intent intent = getIntent();
        if (intent.hasExtra("note_id")) {
            noteId = intent.getIntExtra("note_id", -1);  // Get the note ID
            String title = intent.getStringExtra("note_title");  // Get the note title
            String body = intent.getStringExtra("note_body");  // Get the note body

            // Prepopulate the EditText fields with the existing data
            noteTitleInput.setText(title);
            noteBodyInput.setText(body);
        }

        saveNoteButton.setOnClickListener(v -> saveNote());
    }

    private void saveNote() {
        String title = noteTitleInput.getText().toString().trim();
        String body = noteBodyInput.getText().toString().trim();

        if (title.isEmpty() || body.isEmpty()) {
            Toast.makeText(this, "Please fill in both fields", Toast.LENGTH_SHORT).show();
            return;
        }

        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("title", title);  // Column name for title
        values.put("body", body);    // Column name for body

        long result;

        if (noteId == -1) {
            // If noteId is -1, this is a new note
            result = db.insert("notes", null, values);
        } else {
            // If noteId is set, we're updating an existing note
            result = db.update("notes", values, "id = ?", new String[]{String.valueOf(noteId)});
        }

        db.close();

        if (result != -1) {
            Toast.makeText(this, "Note saved", Toast.LENGTH_SHORT).show();
            finish();  // Close the activity and return to the previous screen
        } else {
            Toast.makeText(this, "Failed to save note", Toast.LENGTH_SHORT).show();
        }
    }
}
