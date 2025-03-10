package com.example.nexus;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "tasks.db";
    private static final int DATABASE_VERSION = 2;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Tasks Table
        String createTasksTable = "CREATE TABLE IF NOT EXISTS tasks (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "date TEXT NOT NULL, " +
                "title TEXT NOT NULL, " +
                "description TEXT NOT NULL, " +
                "priority TEXT NOT NULL, " +
                "type TEXT NOT NULL)";
        db.execSQL(createTasksTable);

        // Timers Table
        String createTimersTable = "CREATE TABLE IF NOT EXISTS timers (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "hours INTEGER NOT NULL, " +
                "minutes INTEGER NOT NULL, " +
                "seconds INTEGER NOT NULL, " +
                "is_enabled INTEGER NOT NULL DEFAULT 1)";
        db.execSQL(createTimersTable);

        // Alarms Table
        String createAlarmsTable = "CREATE TABLE IF NOT EXISTS alarms (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "time TEXT NOT NULL, " +
                "repeat_days TEXT NOT NULL, " +
                "is_enabled INTEGER NOT NULL DEFAULT 1)";
        db.execSQL(createAlarmsTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS timers (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "hours INTEGER NOT NULL, " +
                    "minutes INTEGER NOT NULL, " +
                    "seconds INTEGER NOT NULL, " +
                    "is_enabled INTEGER NOT NULL DEFAULT 1)");

            db.execSQL("CREATE TABLE IF NOT EXISTS alarms (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "time TEXT NOT NULL, " +
                    "repeat_days TEXT NOT NULL, " +
                    "is_enabled INTEGER NOT NULL DEFAULT 1)");
        }
    }
}
