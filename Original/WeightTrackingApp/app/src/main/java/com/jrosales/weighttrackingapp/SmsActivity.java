package com.jrosales.weighttrackingapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

/*
 * SmsActivity
 *
 * This screen lets the user control SMS notifications.
 * - Ask for SEND_SMS permission (required by Android)
 * - Show the current permission status on screen
 * - Allow a test SMS ONLY when permission is granted
 *
 * If the user denies permission, the rest of the app still works.
 * It simply does not send SMS messages.
 */
public class SmsActivity extends AppCompatActivity {

    // UI
    private TextView tvPermissionStatus;
    private TextView textBackToHome;
    private MaterialButton buttonRequestSmsPermission;
    private MaterialButton buttonSendTestSms;
    private MaterialButton buttonLogout;

    // This handles permission requests
    private ActivityResultLauncher<String> smsPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sms);

        // Connect Java variables to XML IDs
        tvPermissionStatus = findViewById(R.id.tvPermissionStatus);
        buttonRequestSmsPermission = findViewById(R.id.buttonRequestSmsPermission);
        buttonSendTestSms = findViewById(R.id.buttonSendTestSms);
        textBackToHome = findViewById(R.id.textBackToHome);
        buttonLogout = findViewById(R.id.buttonLogout);

        // Set up the permission request callback
        smsPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        // If permission granted, allow SMS feature
                        SmsPrefs.setSmsEnabled(this, true);
                    } else {
                        // If denied, disable SMS feature but app still works
                        SmsPrefs.setSmsEnabled(this, false);
                    }
                    updatePermissionStatusText();
                    updateTestButtonEnabled(); // (recommended)
                }
        );

        // Show current status when screen opens
        updatePermissionStatusText();
        updateTestButtonEnabled();

        // Button: ask for permission
        buttonRequestSmsPermission.setOnClickListener(v -> requestSmsPermission());

        // Button: send a test SMS (ONLY if allowed)
        buttonSendTestSms.setOnClickListener(v -> {
            if (!hasSmsPermission()) {
                // Do not send if permission not granted
                Toast.makeText(this, "SMS permission not granted.", Toast.LENGTH_SHORT).show();
                return;
            }

            SmsUtil.sendGoalReachedSms(
                    this,
                    "5554",
                    "Test SMS from Weight Watch (demo)."
            );
        });

        // Back to Home (keep user session extras)
        textBackToHome.setOnClickListener(v -> {
            Intent intent = new Intent(SmsActivity.this, HomeActivity.class);
            intent.putExtra("USER_ID", getIntent().getIntExtra("USER_ID", -1));
            intent.putExtra("USER_FULL_NAME", getIntent().getStringExtra("USER_FULL_NAME"));
            startActivity(intent);
            finish();
        });

        // Logout button
        buttonLogout.setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(SmsActivity.this)
                    .setTitle("Log Out")
                    .setMessage("Are you sure you want to log out?")
                    .setPositiveButton("Log Out", (dialog, which) -> {
                        Intent intent = new Intent(SmsActivity.this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    // Ask for SMS permission if not already granted
    private void requestSmsPermission() {
        if (hasSmsPermission()) {
            // Already granted, enable feature
            SmsPrefs.setSmsEnabled(this, true);
            updatePermissionStatusText();
            updateTestButtonEnabled();
            return;
        }

        // Ask the user
        smsPermissionLauncher.launch(Manifest.permission.SEND_SMS);
    }

    // Helper method to check permission
    private boolean hasSmsPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED;
    }

    // Show status text on screen
    private void updatePermissionStatusText() {
        boolean permissionGranted = hasSmsPermission();
        boolean enabled = SmsPrefs.isSmsEnabled(this);

        if (permissionGranted && enabled) {
            tvPermissionStatus.setText("Status: Granted (Enabled)");
        } else if (permissionGranted) {
            tvPermissionStatus.setText("Status: Granted (Disabled)");
        } else {
            tvPermissionStatus.setText("Status: Denied / Not Granted");
        }
    }

    // Disable the test button if permission is not granted
    private void updateTestButtonEnabled() {
        buttonSendTestSms.setEnabled(hasSmsPermission());
    }
}