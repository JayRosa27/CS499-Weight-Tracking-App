package com.jrosales.weighttrackingapp.model;

import android.content.Context;
import android.content.SharedPreferences;

/*
 * Stores small app preferences for each user.
 * These preferences survive closing and reopening the app.
 */
public final class AppPreferences {

    private static final String PREFS_NAME = "app_preferences";

    // Static helper methods are used without creating an object.
    private AppPreferences() {
    }

    private static SharedPreferences getPreferences(Context context) {
        return context.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
        );
    }

    /*
     * Returns the user's default unit for new entries.
     * New users start with pounds.
     */
    public static String getDefaultEntryUnit(
            Context context,
            int userId
    ) {
        String savedUnit = getPreferences(context).getString(
                "default_entry_unit_" + userId,
                "lb"
        );

        // Return only units that the entry form supports.
        return "kg".equals(savedUnit) ? "kg" : "lb";
    }

    /*
     * Saves the default unit for this user.
     * Existing weight entries are not changed or converted.
     */
    public static void setDefaultEntryUnit(
            Context context,
            int userId,
            String unit
    ) {
        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "A valid user ID is required."
            );
        }

        if (!"lb".equals(unit) && !"kg".equals(unit)) {
            throw new IllegalArgumentException(
                    "Unit must be lb or kg."
            );
        }

        getPreferences(context)
                .edit()
                .putString("default_entry_unit_" + userId, unit)
                .apply();
    }
}