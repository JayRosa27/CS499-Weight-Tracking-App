package com.jrosales.weighttrackingapp.controller;

import android.Manifest;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.jrosales.weighttrackingapp.R;
import com.jrosales.weighttrackingapp.SmsPrefs;
import com.jrosales.weighttrackingapp.SmsUtil;
import com.jrosales.weighttrackingapp.model.AppPreferences;

/*
 * Coordinates preferences, SMS controls, and app information.
 * Preferences are stored separately for each signed-in user.
 */
public class SettingsActivity extends AppCompatActivity {

    private int userId;

    private SwitchMaterial switchSmsEnabled;
    private TextView tvPermissionStatus;
    private MaterialButton buttonRequestSmsPermission;
    private MaterialButton buttonSendTestSms;

    // Prevents programmatic switch updates from triggering another save.
    private boolean updatingSmsControls;

    private ActivityResultLauncher<String> smsPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        if (!AppNavigation.requireUser(this)) {
            return;
        }

        userId = getIntent().getIntExtra("USER_ID", -1);

        AppNavigation.bind(
                this,
                findViewById(R.id.bottomNavigation),
                R.id.nav_settings
        );

        switchSmsEnabled = findViewById(R.id.switchSmsEnabled);
        tvPermissionStatus = findViewById(R.id.tvPermissionStatus);
        buttonRequestSmsPermission =
                findViewById(R.id.buttonRequestSmsPermission);
        buttonSendTestSms =
                findViewById(R.id.buttonSendTestSms);

        // Permission is separate from the user's notification preference.
        smsPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    refreshSmsControls();

                    if (!granted) {
                        Toast.makeText(
                                this,
                                "SMS permission was not granted. "
                                        + "You can still use the rest of the app.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );

        setupUnitPreference();
        setupSmsControls();
        setupNavigationButtons();
        showAppVersion();

        findViewById(R.id.buttonHowToUse)
                .setOnClickListener(view -> showHelpDialog());
    }

    /*
     * Loads the saved default unit before attaching the listener.
     * Simply opening Settings should not overwrite the preference.
     */
    private void setupUnitPreference() {
        RadioGroup unitGroup = findViewById(R.id.radioDefaultUnit);

        String savedUnit =
                AppPreferences.getDefaultEntryUnit(this, userId);

        unitGroup.check(
                "kg".equals(savedUnit)
                        ? R.id.radioDefaultKg
                        : R.id.radioDefaultLb
        );

        unitGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId != R.id.radioDefaultLb
                    && checkedId != R.id.radioDefaultKg) {
                return;
            }

            String unit =
                    checkedId == R.id.radioDefaultKg ? "kg" : "lb";

            AppPreferences.setDefaultEntryUnit(this, userId, unit);

            Toast.makeText(
                    this,
                    "Default entry unit saved.",
                    Toast.LENGTH_SHORT
            ).show();
        });
    }

    private void setupSmsControls() {
        refreshSmsControls();

        switchSmsEnabled.setOnCheckedChangeListener(
                (button, enabled) -> {
                    if (updatingSmsControls) {
                        return;
                    }

                    SmsPrefs.setSmsEnabled(this, userId, enabled);
                    refreshSmsControls();

                    // Ask only when the user turns SMS on.
                    if (enabled && !hasSmsPermission()) {
                        requestSmsPermission();
                    }
                }
        );

        buttonRequestSmsPermission.setOnClickListener(
                view -> requestSmsPermission()
        );

        buttonSendTestSms.setOnClickListener(view ->
                SmsUtil.sendGoalReachedSms(
                        this,
                        userId,
                        "5554",
                        "Test SMS from Weight Watch (demo)."
                )
        );
    }

    /*
     * Refreshes the preference and permission independently.
     * The test button requires BOTH to be enabled.
     */
    private void refreshSmsControls() {
        boolean enabled = SmsPrefs.isSmsEnabled(this, userId);
        boolean granted = hasSmsPermission();

        updatingSmsControls = true;
        switchSmsEnabled.setChecked(enabled);
        updatingSmsControls = false;

        if (!enabled) {
            tvPermissionStatus.setText(
                    granted
                            ? "SMS is off. Android permission is granted."
                            : "SMS is off. Android permission is not granted."
            );
        } else if (granted) {
            tvPermissionStatus.setText(
                    "SMS is enabled and permission is granted."
            );
        } else {
            tvPermissionStatus.setText(
                    "SMS is selected, but permission is required to send."
            );
        }

        buttonSendTestSms.setEnabled(enabled && granted);

        buttonRequestSmsPermission.setEnabled(!granted);
        buttonRequestSmsPermission.setText(
                granted
                        ? "SMS permission granted"
                        : "Request SMS permission"
        );
    }

    private boolean hasSmsPermission() {
        return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestSmsPermission() {
        if (hasSmsPermission()) {
            refreshSmsControls();
            return;
        }

        smsPermissionLauncher.launch(Manifest.permission.SEND_SMS);
    }

    private void setupNavigationButtons() {
        findViewById(R.id.textBackToHome)
                .setOnClickListener(view ->
                        AppNavigation.open(
                                this,
                                HomeActivity.class,
                                false
                        )
                );

        findViewById(R.id.buttonLogout)
                .setOnClickListener(view ->
                        new AlertDialog.Builder(this)
                                .setTitle("Sign out?")
                                .setMessage("Return to the login screen?")
                                .setPositiveButton(
                                        "Sign out",
                                        (dialog, which) ->
                                                AppNavigation.signOut(this)
                                )
                                .setNegativeButton("Cancel", null)
                                .show()
                );
    }

    /*
     * Reads the installed app's version instead of hardcoding it.
     */
    private void showAppVersion() {
        TextView versionText = findViewById(R.id.tvAppVersion);

        try {
            PackageInfo info = getPackageManager().getPackageInfo(
                    getPackageName(),
                    0
            );

            versionText.setText(
                    info.versionName == null
                            ? "Not available"
                            : info.versionName
            );

        } catch (PackageManager.NameNotFoundException exception) {
            versionText.setText("Not available");
        }
    }

    private void showHelpDialog() {
        new AlertDialog.Builder(this)
                .setTitle("How to use Weight Watch")
                .setMessage(
                        "Home\n"
                                + "View or edit your goal weight.\n\n"
                                + "History\n"
                                + "Enter a date in MM/DD/YYYY format, "
                                + "a weight, and a unit. Tap Add entry to save. "
                                + "Tap a saved entry to edit it, or Delete "
                                + "to remove it after confirmation.\n\n"
                                + "Settings\n"
                                + "Choose the default unit for new entries "
                                + "and manage SMS preferences. Existing "
                                + "records keep their original units.\n\n"
                                + "Profile\n"
                                + "Open the goal editor or sign out.\n\n"
                                + "SMS demo\n"
                                + "The test button uses recipient 5554. "
                                + "Sending requires both SMS to be enabled "
                                + "and Android permission."
                )
                .setPositiveButton("Got it", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Permissions may change while the app is in the background.
        if (switchSmsEnabled != null) {
            refreshSmsControls();
        }
    }
}