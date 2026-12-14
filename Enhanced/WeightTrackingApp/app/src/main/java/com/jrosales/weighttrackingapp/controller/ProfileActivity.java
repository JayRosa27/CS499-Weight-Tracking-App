package com.jrosales.weighttrackingapp.controller;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.jrosales.weighttrackingapp.R;
import com.jrosales.weighttrackingapp.model.DatabaseHelper;
import com.jrosales.weighttrackingapp.model.Goal;
import com.jrosales.weighttrackingapp.model.WeightRepository;

import java.util.Locale;

/*
 * Displays the signed-in user's account information and goal.
 * Connects Profile navigation, goal editing, and sign out.
 */
public class ProfileActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;
    private WeightRepository weightRepository;

    private int userId;

    private TextView profileInitial;
    private TextView profileName;
    private TextView profileEmail;
    private TextView profileGoalPreference;
    private TextView profileGoal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        if (!AppNavigation.requireUser(this)) {
            return;
        }

        userId = getIntent().getIntExtra("USER_ID", -1);

        databaseHelper = new DatabaseHelper(this);
        weightRepository = new WeightRepository(databaseHelper);

        // Connect the account information views.
        profileInitial = findViewById(R.id.profileInitial);
        profileName = findViewById(R.id.profileName);
        profileEmail = findViewById(R.id.profileEmail);
        profileGoalPreference =
                findViewById(R.id.profileGoalPreference);
        profileGoal = findViewById(R.id.profileGoal);

        // Connect the bottom navigation.
        BottomNavigationView navigation =
                findViewById(R.id.profileNavigation);

        AppNavigation.bind(
                this,
                navigation,
                R.id.nav_profile
        );

        // Open Home's existing goal editor.
        findViewById(R.id.profileEditGoal)
                .setOnClickListener(view ->
                        AppNavigation.open(
                                this,
                                HomeActivity.class,
                                true
                        )
                );

        findViewById(R.id.profileSignOut)
                .setOnClickListener(view -> showSignOutDialog());
    }

    /*
     * Refresh the account details whenever Profile becomes visible.
     */
    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null) {
            loadProfile();
        }
    }

    private void loadProfile() {
        String fullName = cleanText(
                databaseHelper.getFullNameByUserId(userId)
        );

        String email = cleanText(
                databaseHelper.getEmailByUserId(userId)
        );

        String preference = cleanText(
                databaseHelper.getGoalPreferenceByUserId(userId)
        );

        profileName.setText(
                fullName.isEmpty() ? "Name not set" : fullName
        );

        profileEmail.setText(
                email.isEmpty() ? "Email not available" : email
        );

        profileGoalPreference.setText(
                preference.isEmpty() ? "Not set" : preference
        );

        // Display the first character without splitting a Unicode code point.
        if (fullName.isEmpty()) {
            profileInitial.setText("?");
        } else {
            int firstCharacterEnd =
                    fullName.offsetByCodePoints(0, 1);

            String initial = fullName
                    .substring(0, firstCharacterEnd)
                    .toUpperCase(Locale.getDefault());

            profileInitial.setText(initial);
        }

        // Keep the user's name available to other screens.
        getIntent().putExtra("USER_FULL_NAME", fullName);

        Goal goal = weightRepository.getGoalForUser(userId);

        if (goal == null) {
            profileGoal.setText("Goal weight: Not set");
        } else {
            profileGoal.setText(
                    "Goal weight: " + goal.weight + " " + goal.unit
            );
        }
    }

    /*
     * Converts missing database text to an empty string.
     */
    private String cleanText(String value) {
        return value == null ? "" : value.trim();
    }

    private void showSignOutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Sign out?")
                .setMessage("Return to the login screen?")
                .setPositiveButton("Sign out", (dialog, which) ->
                        AppNavigation.signOut(this)
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }

        super.onDestroy();
    }
}