package com.jrosales.weighttrackingapp;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

/*
 * SmsUtil
 *
 * This class is responsible for sending SMS messages.
 *
 * We ONLY send a message if SEND_SMS permission is granted.
 * If permission is denied, the message will NOT be sent.
 * This ensures the app does not crash and follows Android security rules.
 */
public class SmsUtil {

    /*
     * sendGoalReachedSms()
     * Sends an SMS message when the goal is reached.
     */
    public static void sendGoalReachedSms(Context context, String phoneNumber, String message) {

        // First, check if permission was granted
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {

            // If permission is NOT granted, do nothing and show message
            Toast.makeText(context,
                    "SMS permission not granted. Message not sent.",
                    Toast.LENGTH_SHORT).show();

            return; // Exit safely
        }

        try {
            // Use SmsManager to send the message
            SmsManager.getDefault().sendTextMessage(
                    phoneNumber,
                    null,
                    message,
                    null,
                    null
            );

            Toast.makeText(context,
                    "SMS sent (demo).",
                    Toast.LENGTH_SHORT).show();

        } catch (Exception e) {

            // If something goes wrong, show error message
            Toast.makeText(context,
                    "SMS failed to send.",
                    Toast.LENGTH_SHORT).show();
        }
    }
}