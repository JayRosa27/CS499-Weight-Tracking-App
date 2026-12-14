package com.jrosales.weighttrackingapp;

import android.content.Context;
import android.content.SharedPreferences;

/*
 * Stores whether a user wants SMS notifications.
 *
 * This preference does not grant Android's SEND_SMS permission.
 * Sending requires both the user's preference and permission.
 */
public final class SmsPrefs {

    private static final String PREFS_NAME = "sms_prefs";

    // Previous app-wide setting, retained during the update.
    private static final String LEGACY_KEY_SMS_ENABLED = "sms_enabled";

    private SmsPrefs() {
    }

    private static SharedPreferences getPreferences(Context context) {
        return context.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
        );
    }

    /*
     * Reads the preference for one user.
     * SMS is off until that user explicitly enables it.
     */
    public static boolean isSmsEnabled(
            Context context,
            int userId
    ) {
        if (userId <= 0) {
            return false;
        }

        return getPreferences(context).getBoolean(
                "sms_enabled_user_" + userId,
                false
        );
    }

    /*
     * Saves the preference for one user.
     */
    public static void setSmsEnabled(
            Context context,
            int userId,
            boolean enabled
    ) {
        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "A valid user ID is required."
            );
        }

        getPreferences(context)
                .edit()
                .putBoolean("sms_enabled_user_" + userId, enabled)
                .apply();
    }

    /*
     * Compatibility methods for existing callers.
     * We will replace their calls with the user-specific versions.
     */
    @Deprecated
    public static boolean isSmsEnabled(Context context) {
        return getPreferences(context).getBoolean(
                LEGACY_KEY_SMS_ENABLED,
                false
        );
    }

    @Deprecated
    public static void setSmsEnabled(
            Context context,
            boolean enabled
    ) {
        getPreferences(context)
                .edit()
                .putBoolean(LEGACY_KEY_SMS_ENABLED, enabled)
                .apply();
    }
}