package com.example.nexus;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "nexus.db";
    private static final int DATABASE_VERSION = 4;

    // Table Names
    private static final String TABLE_NOTES = "notes";
    private static final String TABLE_TASKS = "tasks";
    private static final String TABLE_CHECKLIST = "checklist";
    private static final String TABLE_TIMERS = "timers";
    private static final String TABLE_ALARMS = "alarms";

    // Common Columns
    private static final String COLUMN_ID = "id";

    // Notes Columns
    private static final String COLUMN_TITLE = "title";
    private static final String COLUMN_BODY = "body";

    // Task Columns
    private static final String COLUMN_DATE = "date";
    private static final String COLUMN_DESCRIPTION = "description";
    private static final String COLUMN_PRIORITY = "priority";
    private static final String COLUMN_TYPE = "type";

    // Checklist Columns
    private static final String COLUMN_TASK = "task";
    private static final String COLUMN_IS_CHECKED = "is_checked";

    // Timer Columns
    private static final String COLUMN_HOURS = "hours";
    private static final String COLUMN_MINUTES = "minutes";
    private static final String COLUMN_SECONDS = "seconds";
    private static final String COLUMN_IS_ENABLED = "is_enabled";

    // Alarm Columns
    private static final String COLUMN_TIME = "time";
    private static final String COLUMN_REPEAT_DAYS = "repeat_days";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_NOTES + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_TITLE + " TEXT NOT NULL, " +
                COLUMN_BODY + " TEXT NOT NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_TASKS + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_DATE + " TEXT NOT NULL, " +
                COLUMN_TITLE + " TEXT NOT NULL, " +
                COLUMN_DESCRIPTION + " TEXT NOT NULL, " +
                COLUMN_PRIORITY + " TEXT NOT NULL, " +
                COLUMN_TYPE + " TEXT NOT NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CHECKLIST + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_TASK + " TEXT, " +
                COLUMN_IS_CHECKED + " INTEGER)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_TIMERS + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_HOURS + " INTEGER NOT NULL, " +
                COLUMN_MINUTES + " INTEGER NOT NULL, " +
                COLUMN_SECONDS + " INTEGER NOT NULL, " +
                COLUMN_IS_ENABLED + " INTEGER NOT NULL DEFAULT 1)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_ALARMS + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_TIME + " TEXT NOT NULL, " +
                COLUMN_REPEAT_DAYS + " TEXT NOT NULL, " +
                COLUMN_IS_ENABLED + " INTEGER NOT NULL DEFAULT 1)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 4) {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_NOTES + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_TITLE + " TEXT NOT NULL, " +
                    COLUMN_BODY + " TEXT NOT NULL)");
        }
        // You can add future upgrade logic here if needed
    }

    // --- Notes methods ---
    public long insertNote(String title, String body) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, title);
        values.put(COLUMN_BODY, body);
        long result = db.insert(TABLE_NOTES, null, values);
        db.close();
        return result;
    }

    public List<NotesActivity.Note> getAllNotes() {
        List<NotesActivity.Note> notes = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_NOTES, null);

        while (cursor.moveToNext()) {
            int id = cursor.getInt(0);
            String title = cursor.getString(1);
            String body = cursor.getString(2);
            notes.add(new NotesActivity.Note(id, title, body));
        }

        cursor.close();
        db.close();
        return notes;
    }

    // --- Task methods ---
    public long insertTask(String date, String title, String description, String priority, String type) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_DATE, date);
        values.put(COLUMN_TITLE, title);
        values.put(COLUMN_DESCRIPTION, description);
        values.put(COLUMN_PRIORITY, priority);
        values.put(COLUMN_TYPE, type);
        long result = db.insert(TABLE_TASKS, null, values);
        db.close();
        return result;
    }

    public List<UpcomingActivity.Task> getAllTasks() {
        List<UpcomingActivity.Task> taskList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT date, title, description, priority FROM " + TABLE_TASKS, null);
        while (cursor.moveToNext()) {
            taskList.add(new UpcomingActivity.Task(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3)
            ));
        }
        cursor.close();
        db.close();
        return taskList;
    }

    // --- Checklist methods ---
    public void insertChecklistItem(ChecklistItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TASK, item.getTaskText());
        values.put(COLUMN_IS_CHECKED, item.isChecked() ? 1 : 0);
        db.insert(TABLE_CHECKLIST, null, values);
        db.close();
    }

    public List<ChecklistItem> getAllChecklistItems() {
        List<ChecklistItem> items = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_CHECKLIST, null);
        while (cursor.moveToNext()) {
            items.add(new ChecklistItem(cursor.getInt(0), cursor.getString(1), cursor.getInt(2) == 1));
        }
        cursor.close();
        db.close();
        return items;
    }

    public void updateChecklistItem(ChecklistItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_IS_CHECKED, item.isChecked() ? 1 : 0);
        db.update(TABLE_CHECKLIST, values, COLUMN_ID + "=?", new String[]{String.valueOf(item.getId())});
        db.close();
    }

    public void deleteChecklistItem(ChecklistItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_CHECKLIST, COLUMN_ID + "=?", new String[]{String.valueOf(item.getId())});
        db.close();
    }

    // --- Timer methods ---
    public long insertTimer(int hours, int minutes, int seconds, boolean isEnabled) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_HOURS, hours);
        values.put(COLUMN_MINUTES, minutes);
        values.put(COLUMN_SECONDS, seconds);
        values.put(COLUMN_IS_ENABLED, isEnabled ? 1 : 0);
        long result = db.insert(TABLE_TIMERS, null, values);
        db.close();
        return result;
    }

    // --- Alarm methods ---
    public long insertAlarm(String time, String repeatDays, boolean isEnabled) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TIME, time);
        values.put(COLUMN_REPEAT_DAYS, repeatDays);
        values.put(COLUMN_IS_ENABLED, isEnabled ? 1 : 0);
        long result = db.insert(TABLE_ALARMS, null, values);
        db.close();
        return result;
    }

    // --- Fetch alarms and timers together ---
    public List<AlarmTimerAdapter.AlarmTimerItem> getAllAlarmsAndTimers() {
        List<AlarmTimerAdapter.AlarmTimerItem> itemList = new ArrayList<>();
        itemList.addAll(getAllAlarms());
        itemList.addAll(getAllTimers());
        return itemList;
    }

    // --- Fetch all alarms ---
    public List<AlarmTimerAdapter.AlarmTimerItem> getAllAlarms() {
        List<AlarmTimerAdapter.AlarmTimerItem> alarmList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_ALARMS, null);
        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
            String time = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TIME));
            String repeatDays = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_REPEAT_DAYS));
            boolean isEnabled = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_ENABLED)) == 1;
            alarmList.add(new AlarmTimerAdapter.AlarmTimerItem(id, time, "Alarm", repeatDays, isEnabled));
        }
        cursor.close();
        db.close();
        return alarmList;
    }

    // --- Fetch all timers ---
    public List<AlarmTimerAdapter.AlarmTimerItem> getAllTimers() {
        List<AlarmTimerAdapter.AlarmTimerItem> timerList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_TIMERS, null);
        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
            int hours = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_HOURS));
            int minutes = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_MINUTES));
            int seconds = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_SECONDS));
            boolean isEnabled = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_ENABLED)) == 1;

            // Format time without appending any text
            String label = String.format("%02d:%02d:%02d", hours, minutes, seconds);

            timerList.add(new AlarmTimerAdapter.AlarmTimerItem(id, label, "Timer", "", isEnabled));
        }
        cursor.close();
        db.close();
        return timerList;
    }


    // --- Delete alarm or timer by id ---
    public void deleteAlarmOrTimer(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_ALARMS, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        db.delete(TABLE_TIMERS, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        db.close();
    }

    // --- Update enabled status for alarm or timer ---
    public void updateEnabledStatus(long id, boolean isEnabled) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_IS_ENABLED, isEnabled ? 1 : 0);
        db.update(TABLE_ALARMS, values, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        db.update(TABLE_TIMERS, values, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        db.close();
    }

    public void deleteNote(int noteId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_NOTES, COLUMN_ID + "=?", new String[]{String.valueOf(noteId)});
        db.close();
    }

    public void deleteTask(int taskId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_TASKS, COLUMN_ID + "=?", new String[]{String.valueOf(taskId)});
        db.close();
    }

}
