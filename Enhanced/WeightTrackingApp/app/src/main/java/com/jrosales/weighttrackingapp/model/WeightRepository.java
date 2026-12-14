package com.jrosales.weighttrackingapp.model;

import android.database.Cursor;

import java.util.ArrayList;
import java.util.List;

public class WeightRepository {

    private final DatabaseHelper databaseHelper;

    public WeightRepository(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    // Return all entries belonging to the specified user.
    public List<Entry> getEntriesForUser(int userId) {
        return readEntries(databaseHelper.getAllEntries(userId));
    }

    // Return the user's entries within the selected dates, including both endpoints.
    public List<Entry> getEntriesForUserInDateRange(
            int userId, String startDate, String endDate
    ) {
        return readEntries(
                databaseHelper.getEntriesInDateRange(userId, startDate, endDate)
        );
    }

    // Convert database rows into Entry objects and close the cursor.
    private List<Entry> readEntries(Cursor results) {
        List<Entry> entries = new ArrayList<>();

        try (Cursor cursor = results) {
            int idColumn = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ENTRY_ID);
            int dateColumn = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ENTRY_DATE);
            int weightColumn = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ENTRY_WEIGHT);
            int unitColumn = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ENTRY_UNIT);

            while (cursor.moveToNext()) {
                int id = cursor.getInt(idColumn);
                String date = cursor.getString(dateColumn);
                double weight = cursor.getDouble(weightColumn);
                String unit = cursor.getString(unitColumn);

                entries.add(new Entry(id, date, weight, unit));
            }
        }

        return entries;
    }

    // Return the user's goal, or null if no goal is saved.
    public Goal getGoalForUser(int userId) {
        try (Cursor cursor = databaseHelper.getGoalForUser(userId)) {
            if (cursor.moveToFirst()) {
                double weight = cursor.getDouble(
                        cursor.getColumnIndexOrThrow(DatabaseHelper.COL_GOAL_WEIGHT)
                );

                String unit = cursor.getString(
                        cursor.getColumnIndexOrThrow(DatabaseHelper.COL_GOAL_UNIT)
                );

                return new Goal(weight, unit);
            }

            return null;
        }
    }

    public long addEntry(int userId, String date, double weight, String unit) {
        return databaseHelper.addEntry(userId, date, weight, unit);
    }

    public boolean updateEntry(
            int userId, int entryId, String date, double weight, String unit
    ) {
        return databaseHelper.updateEntry(userId, entryId, date, weight, unit);
    }

    public boolean deleteEntry(int userId, int entryId) {
        return databaseHelper.deleteEntry(userId, entryId);
    }

    public boolean saveGoal(int userId, double weight, String unit) {
        return databaseHelper.upsertGoalForUser(userId, weight, unit);
    }
}