package com.jrosales.weighttrackingapp;

import android.content.Context;
import android.content.SharedPreferences;

/*
 * SmsPrefs
 *
 * This class saves whether SMS notifications are enabled.
 * We use SharedPreferences to store a simple true/false value.
 *
 * Even if the user denies SMS permission,
 * the app still works because we check this setting.
 */
public class SmsPrefs {

    // Name of the SharedPreferences file
    private static final String PREFS_NAME = "sms_prefs";

    // Key used to store whether SMS is enabled
    private static final String KEY_SMS_ENABLED = "sms_enabled";

    /*
     * setSmsEnabled()
     * Saves true or false into SharedPreferences.
     */
    public static void setSmsEnabled(Context context, boolean enabled) {

        SharedPreferences prefs =
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // Save the boolean value
        prefs.edit().putBoolean(KEY_SMS_ENABLED, enabled).apply();
    }

    /*
     * isSmsEnabled()
     * Returns true if SMS is enabled.
     * Returns false by default if nothing is saved.
     */
    public static boolean isSmsEnabled(Context context) {

        SharedPreferences prefs =
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        return prefs.getBoolean(KEY_SMS_ENABLED, false);
    }
}