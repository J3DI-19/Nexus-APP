package com.example.nexus;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CreateNoteActivity extends AppCompatActivity {

    private EditText noteTitleInput;
    private Button saveNoteButton;
    private Button addBlockButton;
    private LinearLayout blocksContainer;

    private DatabaseHelper databaseHelper;
    private int noteId = -1;

    // --------------------------------------------------
    // In-memory block model (UI authority)
    // --------------------------------------------------
    private final List<View> blocks = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 🔐 SAFETY CHECK
        if (!SecureDatabaseManager.getInstance().isUnlocked()) {
            startActivity(new Intent(this, SplashActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_create_note);

        noteTitleInput = findViewById(R.id.noteTitleInput);
        saveNoteButton = findViewById(R.id.saveNoteButton);
        addBlockButton = findViewById(R.id.addBlockButton);
        blocksContainer = findViewById(R.id.blocksContainer);

        databaseHelper =
                SecureDatabaseManager
                        .getInstance()
                        .getDatabaseHelper();

        // ---------------------------------
        // Editing existing note
        // ---------------------------------
        Intent intent = getIntent();
        if (intent.hasExtra("note_id")) {
            noteId = intent.getIntExtra("note_id", -1);
            noteTitleInput.setText(intent.getStringExtra("note_title"));
        }

        if (noteId != -1) {
            loadBlocks();
        }


        addBlockButton.setOnClickListener(v -> showBlockChoiceDialog());
        saveNoteButton.setOnClickListener(v -> saveNote());
    }

    private void loadBlocks() {

        blocks.clear();
        blocksContainer.removeAllViews();

        List<NoteBlock> savedBlocks =
                databaseHelper.getNoteBlocks(noteId);

        for (NoteBlock block : savedBlocks) {

            if (block instanceof TextBlock) {
                TextBlock tb = (TextBlock) block;
                addTextBlock();
                ((EditText) blocks.get(blocks.size() - 1))
                        .setText(tb.getText());

            } else if (block instanceof ChecklistBlock) {

                ChecklistBlock cb = (ChecklistBlock) block;
                LinearLayout checklist = new LinearLayout(this);
                checklist.setOrientation(LinearLayout.VERTICAL);
                checklist.setBackgroundResource(android.R.color.darker_gray);
                checklist.setPadding(16, 16, 16, 16);

                for (ChecklistBlock.Item item : cb.getItems()) {
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);

                    CheckBox box = new CheckBox(this);
                    box.setChecked(item.isChecked());

                    EditText text = new EditText(this);
                    text.setText(item.getText());
                    text.setLayoutParams(
                            new LinearLayout.LayoutParams(
                                    0,
                                    LinearLayout.LayoutParams.WRAP_CONTENT,
                                    1
                            )
                    );

                    row.addView(box);
                    row.addView(text);
                    checklist.addView(row);
                }

                attachBlock(checklist);
            }
        }
    }


    // --------------------------------------------------
    // BLOCK CHOICE DIALOG
    // --------------------------------------------------
    private void showBlockChoiceDialog() {

        View dialogView =
                LayoutInflater.from(this)
                        .inflate(R.layout.block_choice_dialog, null);

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setView(dialogView)
                        .setCancelable(true)
                        .create();

        dialogView.findViewById(R.id.addTextBlockOption)
                .setOnClickListener(v -> {
                    addTextBlock();
                    dialog.dismiss();
                });

        dialogView.findViewById(R.id.addChecklistBlockOption)
                .setOnClickListener(v -> {
                    addChecklistBlock();
                    dialog.dismiss();
                });

        dialog.show();
    }

    // --------------------------------------------------
    // TEXT BLOCK
    // --------------------------------------------------
    private void addTextBlock() {

        EditText textBlock = new EditText(this);
        textBlock.setHint("Write text...");
        textBlock.setTextColor(getColor(R.color.black));
        textBlock.setHintTextColor(getColor(R.color.dark_grey));
        textBlock.setBackgroundResource(android.R.color.darker_gray);
        textBlock.setPadding(20, 20, 20, 20);
        textBlock.setTextIsSelectable(true);

        attachBlock(textBlock);
    }

    // --------------------------------------------------
    // CHECKLIST BLOCK
    // --------------------------------------------------
    private void addChecklistBlock() {

        LinearLayout checklistContainer = new LinearLayout(this);
        checklistContainer.setOrientation(LinearLayout.VERTICAL);
        checklistContainer.setPadding(16, 16, 16, 16);
        checklistContainer.setBackgroundResource(android.R.color.darker_gray);

        addChecklistItem(checklistContainer);

        attachBlock(checklistContainer);
    }

    private void addChecklistItem(LinearLayout parent) {

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        CheckBox checkBox = new CheckBox(this);

        EditText itemText = new EditText(this);
        itemText.setHint("Checklist item");
        itemText.setLayoutParams(
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        row.addView(checkBox);
        row.addView(itemText);

        parent.addView(row);

        // Add new item on Enter
        itemText.setOnEditorActionListener((v, actionId, event) -> {
            addChecklistItem(parent);
            return true;
        });
    }

    // --------------------------------------------------
    // BLOCK ATTACHMENT (DELETE + REORDER)
    // --------------------------------------------------
    private void attachBlock(View block) {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        params.setMargins(0, 0, 0, 24);

        block.setLayoutParams(params);

        // Long press → delete block
        block.setOnLongClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Delete block")
                    .setMessage("Delete this block?")
                    .setPositiveButton("Delete", (d, w) -> {
                        blocksContainer.removeView(block);
                        blocks.remove(block);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        });

        // Drag reorder
        block.setOnTouchListener(new BlockDragListener(block));

        blocks.add(block);
        blocksContainer.addView(block);
    }

    private void saveNote() {

        String title = noteTitleInput.getText().toString().trim();

        if (title.isEmpty()) {
            Toast.makeText(this, "Title cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean success;
        long currentNoteId;

        if (noteId == -1) {
            currentNoteId = databaseHelper.insertNote(title);
            success = currentNoteId != -1;
            noteId = (int) currentNoteId;
        } else {
            success = databaseHelper.updateNote(noteId, title) > 0;
            currentNoteId = noteId;

            // 🔥 IMPORTANT: clear old blocks before re-saving
            databaseHelper.deleteNoteBlocks(currentNoteId);
        }

        if (!success) {
            Toast.makeText(this, "Failed to save note", Toast.LENGTH_SHORT).show();
            return;
        }

        // ---------------------------------
        // SAVE BLOCKS
        // ---------------------------------
        int position = 0;

        for (View block : blocks) {

            if (block instanceof EditText) {
                String text = ((EditText) block).getText().toString().trim();
                if (!text.isEmpty()) {
                    databaseHelper.insertTextBlock(currentNoteId, text, position++);
                }

            } else if (block instanceof LinearLayout) {

                LinearLayout checklist = (LinearLayout) block;

                for (int i = 0; i < checklist.getChildCount(); i++) {
                    View row = checklist.getChildAt(i);
                    if (!(row instanceof LinearLayout)) continue;

                    CheckBox cb = (CheckBox) ((LinearLayout) row).getChildAt(0);
                    EditText et = (EditText) ((LinearLayout) row).getChildAt(1);

                    String label = et.getText().toString().trim();
                    if (!label.isEmpty()) {
                        databaseHelper.insertChecklistBlock(
                                currentNoteId,
                                label,
                                cb.isChecked(),
                                position
                        );
                    }
                }
                position++;
            }
        }

        Toast.makeText(this, "Note saved", Toast.LENGTH_SHORT).show();
        finish();
    }


    // --------------------------------------------------
    // SIMPLE DRAG HANDLER
    // --------------------------------------------------
    private class BlockDragListener implements View.OnTouchListener {

        private final View block;

        BlockDragListener(View block) {
            this.block = block;
        }

        @Override
        public boolean onTouch(View v, android.view.MotionEvent event) {
            if (event.getAction() == android.view.MotionEvent.ACTION_MOVE) {
                blocksContainer.removeView(block);
                blocksContainer.addView(block);
            }
            return false;
        }
    }
}
