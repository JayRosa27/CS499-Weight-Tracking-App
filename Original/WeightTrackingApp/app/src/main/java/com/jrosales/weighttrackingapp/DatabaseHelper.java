package com.jrosales.weighttrackingapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/*
 * DatabaseHelper
 * This class creates and manages the SQLite database for the app.
 *
 * The database stores:
 * 1) Users (login information + profile info)
 * 2) Weight entries (saved per user)
 * 3) Goal weight (one goal per user)
 */

public class DatabaseHelper extends SQLiteOpenHelper {

    // Database name and version
    private static final String DB_NAME = "weight_watch.db";
    private static final int DB_VERSION = 2;

    // ================= USERS TABLE =================
    public static final String TABLE_USERS = "users";
    public static final String COL_USER_ID = "id";
    public static final String COL_USER_EMAIL = "email";
    public static final String COL_USER_PASSWORD_HASH = "password_hash";
    public static final String COL_USER_FULL_NAME = "full_name";
    public static final String COL_USER_GOAL_PREF = "goal_pref";

    // ================= ENTRIES TABLE =================
    public static final String TABLE_ENTRIES = "entries";
    public static final String COL_ENTRY_ID = "id";
    public static final String COL_ENTRY_USER_ID = "user_id"; // links entry to user
    public static final String COL_ENTRY_DATE = "date";
    public static final String COL_ENTRY_WEIGHT = "weight";
    public static final String COL_ENTRY_UNIT = "unit";

    // ================= GOAL TABLE =================
    public static final String TABLE_GOAL = "goal";
    public static final String COL_GOAL_ID = "id";
    public static final String COL_GOAL_USER_ID = "user_id"; // links goal to user
    public static final String COL_GOAL_WEIGHT = "goal_weight";
    public static final String COL_GOAL_UNIT = "goal_unit";

    // Constructor
    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // This runs the FIRST time the database is created
    @Override
    public void onCreate(SQLiteDatabase db) {

        // Create USERS table
        db.execSQL(
                "CREATE TABLE " + TABLE_USERS + " (" +
                        COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_USER_EMAIL + " TEXT UNIQUE NOT NULL, " +
                        COL_USER_PASSWORD_HASH + " TEXT NOT NULL, " +
                        COL_USER_FULL_NAME + " TEXT, " +
                        COL_USER_GOAL_PREF + " TEXT" +
                        ");"
        );

        // Create ENTRIES table
        // Each entry belongs to a specific user
        db.execSQL(
                "CREATE TABLE " + TABLE_ENTRIES + " (" +
                        COL_ENTRY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_ENTRY_USER_ID + " INTEGER NOT NULL, " +
                        COL_ENTRY_DATE + " TEXT NOT NULL, " +
                        COL_ENTRY_WEIGHT + " REAL NOT NULL, " +
                        COL_ENTRY_UNIT + " TEXT NOT NULL, " +
                        "FOREIGN KEY(" + COL_ENTRY_USER_ID + ") REFERENCES " +
                        TABLE_USERS + "(" + COL_USER_ID + ")" +
                        ");"
        );

        // Create GOAL table
        // Each user can only have ONE goal (user_id is UNIQUE)
        db.execSQL(
                "CREATE TABLE " + TABLE_GOAL + " (" +
                        COL_GOAL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_GOAL_USER_ID + " INTEGER UNIQUE NOT NULL, " +
                        COL_GOAL_WEIGHT + " REAL NOT NULL, " +
                        COL_GOAL_UNIT + " TEXT NOT NULL, " +
                        "FOREIGN KEY(" + COL_GOAL_USER_ID + ") REFERENCES " +
                        TABLE_USERS + "(" + COL_USER_ID + ")" +
                        ");"
        );
    }

    // If we update the database version,
    // this method deletes old tables and recreates them
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_GOAL);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ENTRIES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    // ================= USERS METHODS =================

    // Check if an email already exists
    public boolean userExists(String email) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor c = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                COL_USER_EMAIL + " = ?",
                new String[]{email.toLowerCase()},
                null, null, null
        );

        boolean exists = c.moveToFirst();
        c.close();

        return exists;
    }

    // Insert a new user into the database
    public boolean registerUser(String fullName, String email, String passwordHash, String goalPref) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_USER_FULL_NAME, fullName);
        values.put(COL_USER_EMAIL, email.toLowerCase());
        values.put(COL_USER_PASSWORD_HASH, passwordHash);
        values.put(COL_USER_GOAL_PREF, goalPref);

        return db.insert(TABLE_USERS, null, values) != -1;
    }

    // Check if login is correct
    public boolean validateLogin(String email, String passwordHash) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor c = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                COL_USER_EMAIL + " = ? AND " + COL_USER_PASSWORD_HASH + " = ?",
                new String[]{email.toLowerCase(), passwordHash},
                null, null, null
        );

        boolean valid = c.moveToFirst();
        c.close();

        return valid;
    }

    // Get the user ID based on email
    public int getUserIdByEmail(String email) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor c = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                COL_USER_EMAIL + " = ?",
                new String[]{email.toLowerCase()},
                null, null, null
        );

        int userId = -1;

        if (c.moveToFirst()) {
            userId = c.getInt(c.getColumnIndexOrThrow(COL_USER_ID));
        }

        c.close();
        return userId;
    }

    // Get the user's full name using their ID
    public String getFullNameByUserId(int userId) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor c = db.query(
                TABLE_USERS,
                new String[]{COL_USER_FULL_NAME},
                COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null, null
        );

        String fullName = null;

        if (c.moveToFirst()) {
            fullName = c.getString(c.getColumnIndexOrThrow(COL_USER_FULL_NAME));
        }

        c.close();
        return fullName;
    }

    // ================= ENTRIES CRUD =================

    // Add a new weight entry
    public long addEntry(int userId, String date, double weight, String unit) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_ENTRY_USER_ID, userId);
        values.put(COL_ENTRY_DATE, date);
        values.put(COL_ENTRY_WEIGHT, weight);
        values.put(COL_ENTRY_UNIT, unit);

        return db.insert(TABLE_ENTRIES, null, values);
    }

    // Get all entries for a specific user
    public Cursor getAllEntries(int userId) {
        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                TABLE_ENTRIES,
                null,
                COL_ENTRY_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null,
                COL_ENTRY_ID + " DESC"
        );
    }

    // Update an entry
    public boolean updateEntry(int userId, int entryId, String date, double weight, String unit) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_ENTRY_DATE, date);
        values.put(COL_ENTRY_WEIGHT, weight);
        values.put(COL_ENTRY_UNIT, unit);

        int rows = db.update(
                TABLE_ENTRIES,
                values,
                COL_ENTRY_ID + " = ? AND " + COL_ENTRY_USER_ID + " = ?",
                new String[]{String.valueOf(entryId), String.valueOf(userId)}
        );

        return rows > 0;
    }

    // Delete an entry
    public boolean deleteEntry(int userId, int entryId) {
        SQLiteDatabase db = getWritableDatabase();

        int rows = db.delete(
                TABLE_ENTRIES,
                COL_ENTRY_ID + " = ? AND " + COL_ENTRY_USER_ID + " = ?",
                new String[]{String.valueOf(entryId), String.valueOf(userId)}
        );

        return rows > 0;
    }

    // ================= GOAL METHODS =================

    // Get goal for a specific user
    public Cursor getGoalForUser(int userId) {
        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                TABLE_GOAL,
                null,
                COL_GOAL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null,
                COL_GOAL_ID + " ASC",
                "1"
        );
    }

    // Insert a goal if none exists, otherwise update existing goal
    public boolean upsertGoalForUser(int userId, double goalWeight, String goalUnit) {
        SQLiteDatabase db = getWritableDatabase();

        Cursor cursor = getGoalForUser(userId);
        boolean hasRow = cursor.moveToFirst();
        cursor.close();

        ContentValues values = new ContentValues();
        values.put(COL_GOAL_USER_ID, userId);
        values.put(COL_GOAL_WEIGHT, goalWeight);
        values.put(COL_GOAL_UNIT, goalUnit);

        if (!hasRow) {
            return db.insert(TABLE_GOAL, null, values) != -1;
        } else {
            int rows = db.update(
                    TABLE_GOAL,
                    values,
                    COL_GOAL_USER_ID + " = ?",
                    new String[]{String.valueOf(userId)}
            );

            return rows > 0;
        }
    }
}