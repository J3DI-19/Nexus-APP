package com.example.nexus;

import android.content.ContentValues;
import android.database.Cursor;
import net.sqlcipher.database.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper {

    private final SQLiteDatabase db;

    // Table Names
    private static final String TABLE_NOTES = "notes";
    private static final String TABLE_TASKS = "tasks";
    private static final String TABLE_TIMERS = "timers";
    private static final String TABLE_ALARMS = "alarms";
    private static final String TABLE_LOG = "log";

    // Common Columns
    // Common (Alarms & Timers)
    private static final String COLUMN_NAME = "name";
    private static final String COLUMN_ID = "id";

    // Notes Columns
    private static final String COLUMN_TITLE = "title";

    // Note Blocks
    private static final String TABLE_NOTE_BLOCKS = "note_blocks";

    private static final String COLUMN_NOTE_ID = "note_id";
    private static final String COLUMN_BLOCK_TYPE = "block_type";
    private static final String COLUMN_CONTENT = "content";
    private static final String COLUMN_IS_CHECKED = "is_checked";
    private static final String COLUMN_POSITION = "position";


    // Task Columns
    private static final String COLUMN_DATE = "date";
    private static final String COLUMN_DESCRIPTION = "description";
    private static final String COLUMN_PRIORITY = "priority";
    private static final String COLUMN_TYPE = "type";


    // Timer Columns
    private static final String COLUMN_HOURS = "hours";
    private static final String COLUMN_MINUTES = "minutes";
    private static final String COLUMN_SECONDS = "seconds";
    private static final String COLUMN_IS_ENABLED = "is_enabled";

    // Alarm Columns
    private static final String COLUMN_TIME = "time";
    private static final String COLUMN_REPEAT_DAYS = "repeat_days";

    // Log Columns
    private static final String COLUMN_LOG_TYPE = "type";
    private static final String COLUMN_LOG_TITLE = "title";
    private static final String COLUMN_LOG_DESCRIPTION = "description";
    private static final String COLUMN_LOG_TIMESTAMP = "timestamp";

    // Constructor — DB must already be unlocked & opened
    public DatabaseHelper(SQLiteDatabase database) {
        this.db = database;
    }

    // --- Notes ---
    public long insertNote(String title) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, title);
        return db.insert(TABLE_NOTES, null, values);
    }

    public void insertTextBlock(long noteId, String text, int position) {
        ContentValues v = new ContentValues();
        v.put(COLUMN_NOTE_ID, noteId);
        v.put(COLUMN_BLOCK_TYPE, "text");
        v.put(COLUMN_CONTENT, text);
        v.put(COLUMN_POSITION, position);
        db.insert(TABLE_NOTE_BLOCKS, null, v);
    }

    public void insertChecklistBlock(long noteId, String label, boolean checked, int position) {
        ContentValues v = new ContentValues();
        v.put(COLUMN_NOTE_ID, noteId);
        v.put(COLUMN_BLOCK_TYPE, "check");
        v.put(COLUMN_CONTENT, label);
        v.put(COLUMN_IS_CHECKED, checked ? 1 : 0);
        v.put(COLUMN_POSITION, position);
        db.insert(TABLE_NOTE_BLOCKS, null, v);
    }

    public List<NoteBlock> getNoteBlocks(long noteId) {

        List<NoteBlock> blocks = new ArrayList<>();

        Cursor c = db.query(
                TABLE_NOTE_BLOCKS,
                null,
                COLUMN_NOTE_ID + "=?",
                new String[]{String.valueOf(noteId)},
                null, null,
                COLUMN_POSITION + " ASC"
        );

        while (c.moveToNext()) {

            long id = c.getLong(c.getColumnIndexOrThrow(COLUMN_ID));
            String type = c.getString(c.getColumnIndexOrThrow(COLUMN_BLOCK_TYPE));
            String content = c.getString(c.getColumnIndexOrThrow(COLUMN_CONTENT));
            boolean checked =
                    c.getInt(c.getColumnIndexOrThrow(COLUMN_IS_CHECKED)) == 1;
            int position =
                    c.getInt(c.getColumnIndexOrThrow(COLUMN_POSITION));

            if ("text".equals(type)) {

                blocks.add(
                        new TextBlock(id, content, position)
                );

            } else if ("check".equals(type)) {

                ChecklistBlock block =
                        new ChecklistBlock(id, position);

                block.addItem(content, checked);
                blocks.add(block);
            }
        }

        c.close();
        return blocks;
    }




    public List<NotesActivity.Note> getAllNotes() {
        List<NotesActivity.Note> notes = new ArrayList<>();

        Cursor cursor = db.query(
                TABLE_NOTES,
                new String[]{COLUMN_ID, COLUMN_TITLE},
                null, null, null, null,
                COLUMN_ID + " DESC"
        );

        while (cursor.moveToNext()) {
            notes.add(new NotesActivity.Note(
                    cursor.getInt(0),
                    cursor.getString(1)
            ));
        }

        cursor.close();
        return notes;
    }


    public void deleteNote(int noteId) {

        db.beginTransaction();
        try {
            // --- Fetch title ---
            Cursor noteCursor = db.query(
                    TABLE_NOTES,
                    new String[]{COLUMN_TITLE},
                    COLUMN_ID + "=?",
                    new String[]{String.valueOf(noteId)},
                    null, null, null
            );

            if (noteCursor == null || !noteCursor.moveToFirst()) {
                if (noteCursor != null) noteCursor.close();
                return;
            }

            String title = noteCursor.getString(
                    noteCursor.getColumnIndexOrThrow(COLUMN_TITLE)
            );
            noteCursor.close();

            // --- Fetch blocks for log ---
            Cursor blockCursor = db.query(
                    TABLE_NOTE_BLOCKS,
                    null,
                    COLUMN_NOTE_ID + "=?",
                    new String[]{String.valueOf(noteId)},
                    null, null,
                    COLUMN_POSITION + " ASC"
            );

            StringBuilder summary = new StringBuilder();
            int checklistCount = 0;

            while (blockCursor.moveToNext()) {
                String type = blockCursor.getString(
                        blockCursor.getColumnIndexOrThrow(COLUMN_BLOCK_TYPE)
                );
                String content = blockCursor.getString(
                        blockCursor.getColumnIndexOrThrow(COLUMN_CONTENT)
                );

                if ("text".equals(type) && summary.length() == 0) {
                    summary.append(content.length() > 40
                            ? content.substring(0, 40) + "…"
                            : content
                    );
                }

                if ("check".equals(type)) {
                    checklistCount++;
                }
            }
            blockCursor.close();

            String description = summary.toString();
            if (checklistCount > 0) {
                description += " | Checklist items: " + checklistCount;
            }

            logEntry("note", title, description);

            // --- Delete note (blocks auto-delete) ---
            db.delete(
                    TABLE_NOTES,
                    COLUMN_ID + "=?",
                    new String[]{String.valueOf(noteId)}
            );

            db.setTransactionSuccessful();

        } finally {
            db.endTransaction();
        }
    }

    public void deleteNoteBlocks(long noteId) {
        db.delete(
                TABLE_NOTE_BLOCKS,
                COLUMN_NOTE_ID + "=?",
                new String[]{String.valueOf(noteId)}
        );
    }



    public int updateNote(int noteId, String title) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, title);

        return db.update(
                TABLE_NOTES,
                values,
                COLUMN_ID + "=?",
                new String[]{String.valueOf(noteId)}
        );
    }


    // Expose raw DB ONLY for internal helpers (receivers, schedulers)
    public SQLiteDatabase getDb() {
        return db;
    }



    // --- Tasks ---
    public long insertTask(String date, String title, String description, String priority, String type) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_DATE, date);
        values.put(COLUMN_TITLE, title);
        values.put(COLUMN_DESCRIPTION, description);
        values.put(COLUMN_PRIORITY, priority);
        values.put(COLUMN_TYPE, type);
        return db.insert(TABLE_TASKS, null, values);
    }

    public List<UpcomingActivity.Task> getAllTasks() {
        List<UpcomingActivity.Task> tasks = new ArrayList<>();
        Cursor cursor = db.rawQuery(
                "SELECT date, title, description, priority FROM " + TABLE_TASKS, null
        );

        while (cursor.moveToNext()) {
            tasks.add(new UpcomingActivity.Task(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3)
            ));
        }
        cursor.close();
        return tasks;
    }

    public boolean deleteTaskByContent(String title, String description) {

        Cursor cursor = db.query(
                TABLE_TASKS,
                new String[]{COLUMN_TYPE, COLUMN_PRIORITY},
                COLUMN_TITLE + "=? AND " + COLUMN_DESCRIPTION + "=?",
                new String[]{title, description},
                null, null, null
        );

        if (cursor != null && cursor.moveToFirst()) {
            String type = cursor.getString(0);
            String priority = cursor.getString(1);
            cursor.close();

            db.beginTransaction();
            try {
                logEntry(
                        type,
                        title,
                        description + " | Priority: " + priority
                );

                int rows = db.delete(
                        TABLE_TASKS,
                        COLUMN_TITLE + "=? AND " + COLUMN_DESCRIPTION + "=?",
                        new String[]{title, description}
                );

                db.setTransactionSuccessful();
                return rows > 0;
            } finally {
                db.endTransaction();
            }
        }

        if (cursor != null) cursor.close();
        return false;
    }

    // --- Timers & Alarms ---
    public long insertTimer(String name,int h, int m, int s, boolean enabled) {
        ContentValues v = new ContentValues();
        v.put(COLUMN_NAME, name);
        v.put(COLUMN_HOURS, h);
        v.put(COLUMN_MINUTES, m);
        v.put(COLUMN_SECONDS, s);
        v.put(COLUMN_IS_ENABLED, enabled ? 1 : 0);
        return db.insert(TABLE_TIMERS, null, v);
    }

    public long insertAlarm(String name, String time, String repeatDays, boolean enabled) {
        ContentValues v = new ContentValues();
        v.put(COLUMN_NAME, name);
        v.put(COLUMN_TIME, time);
        v.put(COLUMN_REPEAT_DAYS, repeatDays);
        v.put(COLUMN_IS_ENABLED, enabled ? 1 : 0);
        return db.insert(TABLE_ALARMS, null, v);
    }

    public List<AlarmTimerAdapter.AlarmTimerItem> getAllAlarmsAndTimers() {
        List<AlarmTimerAdapter.AlarmTimerItem> items = new ArrayList<>();
        items.addAll(getAllAlarms());
        items.addAll(getAllTimers());
        return items;
    }

    private List<AlarmTimerAdapter.AlarmTimerItem> getAllAlarms() {

        List<AlarmTimerAdapter.AlarmTimerItem> alarms = new ArrayList<>();

        Cursor c = db.rawQuery(
                "SELECT id, time, repeat_days, name, is_enabled FROM " + TABLE_ALARMS,
                null
        );

        while (c.moveToNext()) {

            alarms.add(new AlarmTimerAdapter.AlarmTimerItem(
                    c.getLong(c.getColumnIndexOrThrow(COLUMN_ID)),
                    c.getString(c.getColumnIndexOrThrow(COLUMN_TIME)),
                    "Alarm",
                    c.getString(c.getColumnIndexOrThrow(COLUMN_REPEAT_DAYS)),
                    c.getString(c.getColumnIndexOrThrow(COLUMN_NAME)), // ✅ NEW
                    c.getInt(c.getColumnIndexOrThrow(COLUMN_IS_ENABLED)) == 1
            ));
        }

        c.close();
        return alarms;
    }


    private List<AlarmTimerAdapter.AlarmTimerItem> getAllTimers() {

        List<AlarmTimerAdapter.AlarmTimerItem> timers = new ArrayList<>();

        Cursor c = db.rawQuery(
                "SELECT id, name, hours, minutes, seconds, is_enabled FROM " + TABLE_TIMERS,
                null
        );

        while (c.moveToNext()) {

            String label = String.format(
                    "%02d:%02d:%02d",
                    c.getInt(c.getColumnIndexOrThrow(COLUMN_HOURS)),
                    c.getInt(c.getColumnIndexOrThrow(COLUMN_MINUTES)),
                    c.getInt(c.getColumnIndexOrThrow(COLUMN_SECONDS))
            );

            timers.add(new AlarmTimerAdapter.AlarmTimerItem(
                    c.getLong(c.getColumnIndexOrThrow(COLUMN_ID)),
                    label,
                    "Timer",
                    "",
                    c.getString(c.getColumnIndexOrThrow(COLUMN_NAME)), // ✅ NEW
                    c.getInt(c.getColumnIndexOrThrow(COLUMN_IS_ENABLED)) == 1
            ));
        }

        c.close();
        return timers;
    }


    public void deleteAlarmOrTimer(long id) {

        db.beginTransaction();
        try {
            boolean deleted = false;

            // --- Try ALARM first ---
            Cursor alarmCursor = db.query(
                    TABLE_ALARMS,
                    new String[]{COLUMN_TIME, COLUMN_NAME, COLUMN_REPEAT_DAYS},
                    COLUMN_ID + "=?",
                    new String[]{String.valueOf(id)},
                    null, null, null
            );

            if (alarmCursor != null && alarmCursor.moveToFirst()) {

                String time = alarmCursor.getString(
                        alarmCursor.getColumnIndexOrThrow(COLUMN_TIME)
                );

                String name = alarmCursor.getString(
                        alarmCursor.getColumnIndexOrThrow(COLUMN_NAME)
                );

                String repeatDays = alarmCursor.getString(
                        alarmCursor.getColumnIndexOrThrow(COLUMN_REPEAT_DAYS)
                );

                String title = (name == null || name.isEmpty())
                        ? time
                        : time + " | " + name;

                String description =
                        (repeatDays == null || repeatDays.trim().isEmpty())
                                ? "One Time Alarm"
                                : "Repeat Days: " + formatRepeatDaysShort(repeatDays);

                updateEnabledStatus(id, false);

                logEntry("alarm", title, description);

                alarmCursor.close();

                db.delete(
                        TABLE_ALARMS,
                        COLUMN_ID + "=?",
                        new String[]{String.valueOf(id)}
                );

                deleted = true;
            }


            // --- Try TIMER only if not already deleted ---
            if (!deleted) {
                Cursor timerCursor = db.query(
                        TABLE_TIMERS,
                        new String[]{COLUMN_HOURS, COLUMN_MINUTES, COLUMN_SECONDS, COLUMN_NAME},
                        COLUMN_ID + "=?",
                        new String[]{String.valueOf(id)},
                        null, null, null
                );

                if (timerCursor != null && timerCursor.moveToFirst()) {

                    int h = timerCursor.getInt(
                            timerCursor.getColumnIndexOrThrow(COLUMN_HOURS)
                    );
                    int m = timerCursor.getInt(
                            timerCursor.getColumnIndexOrThrow(COLUMN_MINUTES)
                    );
                    int s = timerCursor.getInt(
                            timerCursor.getColumnIndexOrThrow(COLUMN_SECONDS)
                    );

                    String name = timerCursor.getString(
                            timerCursor.getColumnIndexOrThrow(COLUMN_NAME)
                    );

                    String label = String.format("%02d:%02d:%02d", h, m, s);

                    String title = name == null || name.isEmpty()
                            ? label
                            : label + " | " + name;

                    updateEnabledStatus(id, false);

                    logEntry("timer", title, "");

                    db.delete(
                            TABLE_TIMERS,
                            COLUMN_ID + "=?",
                            new String[]{String.valueOf(id)}
                    );
                }


                if (timerCursor != null) {
                    timerCursor.close();
                }
            }

            db.setTransactionSuccessful();

        } finally {
            db.endTransaction();
        }
    }

    private String formatRepeatDaysShort(String days) {
        // "Monday, Tuesday, Wednesday" → "Mon Tue Wed"
        StringBuilder sb = new StringBuilder();

        for (String day : days.split(", ")) {
            if (day.length() >= 3) {
                sb.append(day.substring(0, 3)).append(" ");
            }
        }

        return sb.toString().trim();
    }


    public void updateEnabledStatus(long id, boolean isEnabled) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_IS_ENABLED, isEnabled ? 1 : 0);

        // Try alarms
        int rows = db.update(
                TABLE_ALARMS,
                values,
                COLUMN_ID + "=?",
                new String[]{String.valueOf(id)}
        );

        // If not alarm, try timer
        if (rows == 0) {
            db.update(
                    TABLE_TIMERS,
                    values,
                    COLUMN_ID + "=?",
                    new String[]{String.valueOf(id)}
            );
        }
    }




    // --- Logging ---
    private void logEntry(String type, String title, String desc) {
        ContentValues v = new ContentValues();
        v.put(COLUMN_LOG_TYPE, type);
        v.put(COLUMN_LOG_TITLE, title);
        v.put(COLUMN_LOG_DESCRIPTION, desc);
        v.put(COLUMN_LOG_TIMESTAMP, getCurrentTimestamp());
        db.insert(TABLE_LOG, null, v);
    }

    public void clearLogTable() {
        db.delete(TABLE_LOG, null, null);
    }

    private String getCurrentTimestamp() {
        java.text.SimpleDateFormat sdf =
                new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                        java.util.Locale.getDefault());
        return sdf.format(new java.util.Date());
    }


    //FIRST CREATION ONE TIME:
    public static void createTables(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS tasks (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "date TEXT," +
                        "title TEXT," +
                        "description TEXT," +
                        "priority TEXT," +
                        "type TEXT" +
                        ")"
        );

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS notes (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "title TEXT" +
                        ")"
        );

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS timers (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "name TEXT," +
                        "hours INTEGER," +
                        "minutes INTEGER," +
                        "seconds INTEGER," +
                        "is_enabled INTEGER" +
                        ")"
        );

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS alarms (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "name TEXT," +
                        "time TEXT," +
                        "repeat_days TEXT," +
                        "is_enabled INTEGER" +
                        ")"
        );

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS log (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "type TEXT," +
                        "title TEXT," +
                        "description TEXT," +
                        "timestamp TEXT" +
                        ")"
        );

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS note_blocks (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "note_id INTEGER," +
                        "block_type TEXT," +
                        "content TEXT," +
                        "is_checked INTEGER DEFAULT 0," +
                        "position INTEGER," +
                        "FOREIGN KEY(note_id) REFERENCES notes(id) ON DELETE CASCADE" +
                        ")"
        );

    }


}
