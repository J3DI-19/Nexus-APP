package com.example.nexus;

import android.content.ClipData;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class CreateNoteActivity extends AppCompatActivity {

    // -----------------------------
    // MODES
    // -----------------------------
    private enum EditorMode {
        EDIT,
        DELETE,
        REORDER
    }

    private EditorMode currentMode = EditorMode.EDIT;

    // -----------------------------
    // UI
    // -----------------------------
    private EditText noteTitleInput;
    private Button saveNoteButton;
    private Button addBlockButton;
    private LinearLayout blocksContainer;

    // -----------------------------
    // DATA
    // -----------------------------
    private DatabaseHelper databaseHelper;
    private int noteId = -1;

    // Blocks now store WRAPPERS
    private final List<View> blocks = new ArrayList<>();

    // -----------------------------
    // LIFECYCLE
    // -----------------------------
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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
        Button modeButton = findViewById(R.id.modeButton);

        modeButton.setOnClickListener(v -> showModeChoiceDialog());

        databaseHelper =
                SecureDatabaseManager
                        .getInstance()
                        .getDatabaseHelper();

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

        blocksContainer.setOnDragListener((v, event) -> {

            if (currentMode != EditorMode.REORDER) return false;

            switch (event.getAction()) {

                case DragEvent.ACTION_DROP: {

                    View dragged = (View) event.getLocalState();

                    // Remove first (IMPORTANT)
                    blocksContainer.removeView(dragged);

                    int childCount = blocksContainer.getChildCount();
                    int dropIndex = getDropIndex(event.getY());

                    // 🔒 Clamp index safely
                    if (dropIndex < 0) dropIndex = 0;
                    if (dropIndex > childCount) dropIndex = childCount;

                    blocksContainer.addView(dragged, dropIndex);

                    // Sync block list
                    blocks.clear();
                    for (int i = 0; i < blocksContainer.getChildCount(); i++) {
                        blocks.add(blocksContainer.getChildAt(i));
                    }

                    return true;
                }
            }
            return true;
        });


    }

    // -----------------------------
    // MODE HANDLING
    // -----------------------------
    private void enterDeleteMode() {
        currentMode = EditorMode.DELETE;
        setEditingEnabled(false);
        setBottomActionsEnabled(false);
        highlightBlocksForDelete();
        Toast.makeText(this, "Delete mode enabled", Toast.LENGTH_SHORT).show();
    }

    private void enterReorderMode() {
        currentMode = EditorMode.REORDER;
        setEditingEnabled(false);
        setBottomActionsEnabled(false);
        showDragHandles(true);
        clearBlockHighlights();
        Toast.makeText(this, "Reorder mode enabled", Toast.LENGTH_SHORT).show();
    }

    private void exitSpecialMode() {
        currentMode = EditorMode.EDIT;
        setEditingEnabled(true);
        setBottomActionsEnabled(true);
        showDragHandles(false);
        clearBlockHighlights();
        Toast.makeText(this, "Edit mode", Toast.LENGTH_SHORT).show();
    }

    // -----------------------------
    // ENABLE / DISABLE EDITING
    // -----------------------------
    private void setEditingEnabled(boolean enabled) {

        noteTitleInput.setEnabled(enabled);

        for (View wrapper : blocks) {
            View block = ((LinearLayout) wrapper).getChildAt(0);

            if (block instanceof EditText) {
                block.setEnabled(enabled);
            } else if (block instanceof LinearLayout) {
                LinearLayout checklist = (LinearLayout) block;
                for (int i = 0; i < checklist.getChildCount(); i++) {
                    LinearLayout row = (LinearLayout) checklist.getChildAt(i);
                    row.getChildAt(0).setEnabled(enabled); // checkbox
                    row.getChildAt(1).setEnabled(enabled); // edittext
                }
            }
        }
    }

    // -----------------------------
    // DELETE MODE VISUALS
    // -----------------------------
    private void highlightBlocksForDelete() {
        for (View wrapper : blocks) {
            wrapper.setBackground(createRedBorderDrawable());

            View overlay = wrapper.findViewWithTag("DELETE_OVERLAY");
            if (overlay != null) {
                overlay.setVisibility(View.VISIBLE);
            }
        }
    }

    private void clearBlockHighlights() {
        for (View wrapper : blocks) {
            wrapper.setBackground(null);

            View overlay = wrapper.findViewWithTag("DELETE_OVERLAY");
            if (overlay != null) {
                overlay.setVisibility(View.GONE);
            }
        }
    }


    private GradientDrawable createRedBorderDrawable() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.TRANSPARENT);
        d.setStroke(4, Color.RED);
        d.setCornerRadius(12);
        return d;
    }

    // -----------------------------
    // LOAD BLOCKS
    // -----------------------------
    private void loadBlocks() {

        blocks.clear();
        blocksContainer.removeAllViews();

        List<NoteBlock> savedBlocks =
                databaseHelper.getNoteBlocks(noteId);

        for (NoteBlock block : savedBlocks) {

            if (block instanceof TextBlock) {
                TextBlock tb = (TextBlock) block;
                EditText text = createTextBlock();
                text.setText(tb.getText());
                attachBlock(text);

            } else if (block instanceof ChecklistBlock) {

                ChecklistBlock cb = (ChecklistBlock) block;
                LinearLayout checklist = createChecklistContainer();

                for (ChecklistBlock.Item item : cb.getItems()) {
                    addChecklistRow(
                            checklist,
                            item.getText(),
                            item.isChecked()
                    );
                }

                attachBlock(checklist);
            }
        }
    }

    // -----------------------------
    // BLOCK CHOICE DIALOG
    // -----------------------------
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
                    attachBlock(createTextBlock());
                    dialog.dismiss();
                });

        dialogView.findViewById(R.id.addChecklistBlockOption)
                .setOnClickListener(v -> {
                    addChecklistBlock();
                    dialog.dismiss();
                });

        dialog.show();
    }

    private void showModeChoiceDialog() {

        View dialogView =
                LayoutInflater.from(this)
                        .inflate(R.layout.mode_choice_dialog, null);

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setView(dialogView)
                        .setCancelable(true)
                        .create();

        Button edit = dialogView.findViewById(R.id.modeEdit);
        Button del = dialogView.findViewById(R.id.modeDelete);
        Button reo = dialogView.findViewById(R.id.modeReorder);

        switch (currentMode) {
            case EDIT:
                markAsActiveMode(edit);
                break;

            case DELETE:
                markAsActiveMode(del);
                break;

            case REORDER:
                markAsActiveMode(reo);
                break;
        }


        edit.setOnClickListener(v -> { exitSpecialMode(); dialog.dismiss(); });
        del.setOnClickListener(v -> { enterDeleteMode(); dialog.dismiss(); });
        reo.setOnClickListener(v -> { enterReorderMode(); dialog.dismiss(); });

        dialog.show();
    }

    // -----------------------------
    // BLOCK CREATION
    // -----------------------------
    private EditText createTextBlock() {
        EditText text = new EditText(this);
        text.setHint("Write text...");
        text.setTextColor(getColor(R.color.black));
        text.setHintTextColor(getColor(R.color.dark_grey));
        text.setBackgroundResource(android.R.color.darker_gray);
        text.setPadding(20, 20, 20, 20);
        return text;
    }

    private void addChecklistBlock() {
        LinearLayout checklist = createChecklistContainer();
        addChecklistRow(checklist, "", false);
        attachBlock(checklist);
    }

    private LinearLayout createChecklistContainer() {
        LinearLayout checklist = new LinearLayout(this);
        checklist.setOrientation(LinearLayout.VERTICAL);
        checklist.setPadding(16, 16, 16, 16);
        checklist.setBackgroundResource(android.R.color.darker_gray);
        return checklist;
    }

    private void addChecklistRow(
            LinearLayout parent,
            String text,
            boolean checked
    ) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        CheckBox cb = new CheckBox(this);
        cb.setChecked(checked);

        EditText et = new EditText(this);
        et.setText(text);
        et.setHint("Checklist item");
        et.setLayoutParams(
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1)
        );

        row.addView(cb);
        row.addView(et);
        parent.addView(row);
    }

    // -----------------------------
    // BLOCK ATTACHMENT
    // -----------------------------
    private void attachBlock(View innerBlock) {

        // -----------------------------
        // WRAPPER (owns clicks & drag)
        // -----------------------------
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setPadding(0, 0, 0, 24);
        wrapper.setClickable(true);

        LinearLayout.LayoutParams wrapperParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        wrapper.setLayoutParams(wrapperParams);

        // -----------------------------
        // DRAG HANDLE (≡)
        // -----------------------------
        TextView dragHandle = new TextView(this);
        dragHandle.setText("≡");
        dragHandle.setTextSize(22);
        dragHandle.setTextColor(Color.DKGRAY);
        dragHandle.setPadding(24, 12, 24, 12);
        dragHandle.setVisibility(View.GONE);
        dragHandle.setTag("DRAG_HANDLE");

        dragHandle.setOnTouchListener((v, event) -> {
            if (currentMode != EditorMode.REORDER) return false;

            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                ClipData data = ClipData.newPlainText("", "");
                View.DragShadowBuilder shadow =
                        new View.DragShadowBuilder(wrapper);
                wrapper.startDragAndDrop(data, shadow, wrapper, 0);
                return true;
            }
            return false;
        });

        // -----------------------------
        // DELETE OVERLAY (big tap area)
        // -----------------------------
        TextView deleteOverlay = new TextView(this);
        deleteOverlay.setLayoutParams(
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.MATCH_PARENT
                )
        );
        deleteOverlay.setText("✕");
        deleteOverlay.setTextSize(32);
        deleteOverlay.setTextColor(Color.RED);
        deleteOverlay.setGravity(Gravity.CENTER);
        deleteOverlay.setBackground(createDeleteOverlayDrawable());
        deleteOverlay.setVisibility(View.GONE);
        deleteOverlay.setTag("DELETE_OVERLAY");

        // -----------------------------
        // CLICK HANDLING (DELETE MODE)
        // -----------------------------
        wrapper.setOnClickListener(v -> {
            if (currentMode == EditorMode.DELETE) {
                confirmDelete(wrapper);
            }
        });

        // -----------------------------
        // ASSEMBLE VIEW
        // -----------------------------
        wrapper.addView(dragHandle);
        wrapper.addView(innerBlock);
        wrapper.addView(deleteOverlay);

        blocks.add(wrapper);
        blocksContainer.addView(wrapper);
    }



    private void confirmDelete(View wrapper) {

        final String logTitle;
        final String logDescription;

        String title = noteTitleInput.getText().toString().trim();
        logTitle = title.isEmpty() ? "Untitled note" : title;

        View block = ((LinearLayout) wrapper).getChildAt(0);

        if (block instanceof EditText) {

            String content = ((EditText) block).getText().toString().trim();
            if (content.length() > 40) {
                content = content.substring(0, 40) + "…";
            }

            logDescription = "Deleted text block: \"" + content + "\"";

        } else if (block instanceof LinearLayout) {

            LinearLayout checklist = (LinearLayout) block;
            logDescription =
                    "Deleted checklist block | Items: " + checklist.getChildCount();

        } else {
            logDescription = "Deleted unknown block";
        }

        // ---- Confirm dialog ----
        new AlertDialog.Builder(this)
                .setTitle("Delete block")
                .setMessage("Delete this block?")
                .setPositiveButton("Delete", (d, w) -> {

                    // 🔥 LOG ENTRY (matches DatabaseHelper style)
                    databaseHelper.getDb().beginTransaction();
                    try {
                        databaseHelper
                                .getDb()
                                .insert(
                                        "log",
                                        null,
                                        createLogValues(
                                                "note_block",
                                                logTitle,
                                                logDescription
                                        )
                                );
                        databaseHelper.getDb().setTransactionSuccessful();
                    } finally {
                        databaseHelper.getDb().endTransaction();
                    }

                    blocksContainer.removeView(wrapper);
                    blocks.remove(wrapper);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }


    // -----------------------------
    // SAVE NOTE
    // -----------------------------
    private void saveNote() {

        String title = noteTitleInput.getText().toString().trim();
        if (title.isEmpty()) {
            Toast.makeText(this, "Title cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        long noteIdLocal = noteId == -1
                ? databaseHelper.insertNote(title)
                : noteId;

        databaseHelper.deleteNoteBlocks(noteIdLocal);

        int pos = 0;
        for (View wrapper : blocks) {
            View block = ((LinearLayout) wrapper).getChildAt(0);

            if (block instanceof EditText) {
                String t = ((EditText) block).getText().toString().trim();
                if (!t.isEmpty()) {
                    databaseHelper.insertTextBlock(noteIdLocal, t, pos++);
                }
            } else if (block instanceof LinearLayout) {
                LinearLayout checklist = (LinearLayout) block;
                for (int i = 0; i < checklist.getChildCount(); i++) {
                    LinearLayout r = (LinearLayout) checklist.getChildAt(i);
                    String txt = ((EditText) r.getChildAt(1)).getText().toString().trim();
                    if (!txt.isEmpty()) {
                        databaseHelper.insertChecklistBlock(
                                noteIdLocal,
                                txt,
                                ((CheckBox) r.getChildAt(0)).isChecked(),
                                pos
                        );
                    }
                }
                pos++;
            }
        }

        Toast.makeText(this, "Note saved", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void setBottomActionsEnabled(boolean enabled) {
        saveNoteButton.setEnabled(enabled);
        addBlockButton.setEnabled(enabled);
        saveNoteButton.setAlpha(enabled ? 1f : 0.5f);
        addBlockButton.setAlpha(enabled ? 1f : 0.5f);
    }

    private void markAsActiveMode(Button button) {
        button.setEnabled(false);
        button.setAlpha(0.7f);

        GradientDrawable border = new GradientDrawable();
        border.setColor(getColor(R.color.grey));
        border.setStroke(3, 0xFFB0B0B0);
        border.setCornerRadius(12);
        button.setBackground(border);
    }

    private GradientDrawable createDeleteOverlayDrawable() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor("#33FF0000")); // translucent red
        d.setStroke(4, Color.RED);
        d.setCornerRadius(12);
        return d;
    }

    private android.content.ContentValues createLogValues(
            String type,
            String title,
            String description
    ) {
        android.content.ContentValues v = new android.content.ContentValues();
        v.put("type", type);
        v.put("title", title);
        v.put("description", description);

        java.text.SimpleDateFormat sdf =
                new java.text.SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss",
                        java.util.Locale.getDefault()
                );
        v.put("timestamp", sdf.format(new java.util.Date()));

        return v;
    }

    private void showDragHandles(boolean show) {
        for (View wrapper : blocks) {
            View handle = wrapper.findViewWithTag("DRAG_HANDLE");
            if (handle != null) {
                handle.setVisibility(show ? View.VISIBLE : View.GONE);
            }
        }
    }

    private int getDropIndex(float y) {
        for (int i = 0; i < blocksContainer.getChildCount(); i++) {
            View child = blocksContainer.getChildAt(i);
            if (y < child.getBottom()) {
                return i;
            }
        }
        return blocksContainer.getChildCount();
    }



}
