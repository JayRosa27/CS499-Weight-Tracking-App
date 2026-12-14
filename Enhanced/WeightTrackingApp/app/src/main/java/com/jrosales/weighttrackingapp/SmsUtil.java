package com.jrosales.weighttrackingapp;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

/*
 * Handles SMS sending.
 *
 * Both conditions must be met:
 * 1. The current user enabled SMS notifications.
 * 2. Android granted SEND_SMS permission.
 */
public final class SmsUtil {

    private SmsUtil() {
    }

    public static void sendGoalReachedSms(
            Context context,
            int userId,
            String phoneNumber,
            String message
    ) {
        // Check this user's notification preference.
        if (!SmsPrefs.isSmsEnabled(context, userId)) {
            showMessage(context, "SMS notifications are turned off.");
            return;
        }

        // Check Android's permission separately.
        boolean permissionGranted =
                ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.SEND_SMS
                ) == PackageManager.PERMISSION_GRANTED;

        if (!permissionGranted) {
            showMessage(
                    context,
                    "SMS permission is required. Message not sent."
            );
            return;
        }

        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            showMessage(context, "A recipient number is required.");
            return;
        }

        if (message == null || message.trim().isEmpty()) {
            showMessage(context, "The message cannot be empty.");
            return;
        }

        try {
            SmsManager smsManager = SmsManager.getDefault();

            smsManager.sendTextMessage(
                    phoneNumber.trim(),
                    null,
                    message,
                    null,
                    null
            );

            // This does not confirm delivery to the recipient.
            showMessage(context, "SMS sending requested.");

        } catch (SecurityException exception) {
            showMessage(
                    context,
                    "SMS permission is unavailable. Message not sent."
            );

        } catch (Exception exception) {
            showMessage(
                    context,
                    "Unable to send SMS. Check your device and SIM."
            );
        }
    }

    private static void showMessage(Context context, String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}