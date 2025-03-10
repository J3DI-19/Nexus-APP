package com.example.nexus;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private final DatabaseHelper dbHelper;

    public DatabaseManager(Context context) {
        dbHelper = new DatabaseHelper(context);
    }

    // Insert a new alarm
    public long addAlarm(String time, String repeatDays, boolean isEnabled) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("time", time);
        values.put("repeat_days", repeatDays);
        values.put("is_enabled", isEnabled ? 1 : 0);

        long result = db.insert("alarms", null, values);
        db.close();
        return result;
    }

    // Insert a new timer
    public long insertTimer(int hours, int minutes, int seconds, boolean isEnabled) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("hours", hours);
        values.put("minutes", minutes);
        values.put("seconds", seconds);
        values.put("is_enabled", isEnabled ? 1 : 0);

        long result = db.insert("timers", null, values);
        db.close();
        return result;
    }

    // Retrieve all alarms
    public List<AlarmTimerItem> getAllAlarms() {
        List<AlarmTimerItem> alarmList = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM alarms", null);

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(0);
                String time = cursor.getString(1);
                String repeatDays = cursor.getString(2);
                boolean isEnabled = cursor.getInt(3) == 1;

                alarmList.add(new AlarmTimerItem(id, time, repeatDays, isEnabled, true));
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return alarmList;
    }

    // Retrieve all timers
    public List<AlarmTimerItem> getAllTimers() {
        List<AlarmTimerItem> timerList = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM timers", null);

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(0);
                int hours = cursor.getInt(1);
                int minutes = cursor.getInt(2);
                int seconds = cursor.getInt(3);
                boolean isEnabled = cursor.getInt(4) == 1;

                String displayName = String.format("%02d:%02d:%02d Timer", hours, minutes, seconds);
                timerList.add(new AlarmTimerItem(id, displayName, "", isEnabled, false));
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return timerList;
    }

    // Update alarm/timer state
    public void updateState(int id, boolean isEnabled, boolean isAlarm) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("is_enabled", isEnabled ? 1 : 0);

        String table = isAlarm ? "alarms" : "timers";
        db.update(table, values, "id = ?", new String[]{String.valueOf(id)});
        db.close();
    }

    // Delete alarm/timer
    public void deleteItem(int id, boolean isAlarm) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String table = isAlarm ? "alarms" : "timers";
        db.delete(table, "id = ?", new String[]{String.valueOf(id)});
        db.close();
    }

    public List<AlarmTimerItem> getAllAlarmsAndTimers() {
        List<AlarmTimerItem> itemList = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Get alarms
        Cursor alarmCursor = db.rawQuery("SELECT id, time, is_enabled FROM alarms", null);
        while (alarmCursor.moveToNext()) {
            int id = alarmCursor.getInt(0);
            String time = alarmCursor.getString(1);
            boolean enabled = alarmCursor.getInt(2) == 1;
            itemList.add(new AlarmTimerItem(id, "Alarm at " + time, enabled, true));
        }
        alarmCursor.close();

        // Get timers
        Cursor timerCursor = db.rawQuery("SELECT id, hours, minutes, seconds, is_enabled FROM timers", null);
        while (timerCursor.moveToNext()) {
            int id = timerCursor.getInt(0);
            int hours = timerCursor.getInt(1);
            int minutes = timerCursor.getInt(2);
            int seconds = timerCursor.getInt(3);
            boolean enabled = timerCursor.getInt(4) == 1;
            String time = String.format("Timer: %02d:%02d:%02d", hours, minutes, seconds);
            itemList.add(new AlarmTimerItem(id, time, enabled, false));
        }
        timerCursor.close();
        db.close();

        return itemList;
    }

}
