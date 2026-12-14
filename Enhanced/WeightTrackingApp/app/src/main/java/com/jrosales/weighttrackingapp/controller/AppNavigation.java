package com.jrosales.weighttrackingapp.controller;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.jrosales.weighttrackingapp.R;

/*
 * Centralizes navigation between the main screens.
 * Carries the current user's information between Activities.
 */
public final class AppNavigation {

    // This helper uses static methods, so we do not create instances.
    private AppNavigation() {
    }

    /*
     * Checks that the screen received a user ID.
     * This checks navigation context, not the user's password.
     */
    public static boolean requireUser(AppCompatActivity activity) {
        int userId = activity.getIntent()
                .getIntExtra("USER_ID", -1);

        if (userId > 0) {
            return true;
        }

        signOut(activity);
        return false;
    }

    /*
     * Connects a screen's bottom navigation to the destinations.
     * selectedTab is the ID of the screen currently displayed.
     */
    public static void bind(
            AppCompatActivity activity,
            BottomNavigationView navigation,
            int selectedTab
    ) {
        applyInsets(activity);

        navigation.setSelectedItemId(selectedTab);

        // Tapping the current tab should not open another copy.
        navigation.setOnItemReselectedListener(item -> {
        });

        navigation.setOnItemSelectedListener(item -> {
            int tabId = item.getItemId();

            if (tabId == selectedTab) {
                return true;
            }

            Class<? extends AppCompatActivity> destination;

            if (tabId == R.id.nav_home) {
                destination = HomeActivity.class;

            } else if (tabId == R.id.nav_history) {
                destination = WeightHistoryActivity.class;

            } else if (tabId == R.id.nav_settings) {
                destination = SettingsActivity.class;

            } else if (tabId == R.id.nav_profile) {
                destination = ProfileActivity.class;

            } else {
                return false;
            }

            open(activity, destination, false);

            // The destination Activity selects its own tab.
            return false;
        });
    }

    /*
     * Opens a destination and passes along the current user.
     * editGoal tells Home whether to open its goal dialog.
     */
    public static void open(
            AppCompatActivity activity,
            Class<? extends AppCompatActivity> destination,
            boolean editGoal
    ) {
        Intent intent = new Intent(activity, destination);

        intent.putExtra(
                "USER_ID",
                activity.getIntent().getIntExtra("USER_ID", -1)
        );

        intent.putExtra(
                "USER_FULL_NAME",
                activity.getIntent().getStringExtra("USER_FULL_NAME")
        );

        intent.putExtra("OPEN_GOAL", editGoal);

        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        activity.startActivity(intent);

        // Keep Home underneath the secondary screens.
        // Close the old secondary screen when switching tabs.
        if (!(activity instanceof HomeActivity)) {
            activity.finish();
        }
    }

    /*
     * Adds space around system bars and the keyboard.
     * Call once per Activity after setContentView().
     * bind() already calls this for screens with bottom navigation.
     */
    public static void applyInsets(AppCompatActivity activity) {
        ViewGroup content = activity.findViewById(android.R.id.content);
        View root = content.getChildAt(0);

        int left = root.getPaddingLeft();
        int top = root.getPaddingTop();
        int right = root.getPaddingRight();
        int bottom = root.getPaddingBottom();

        root.setFitsSystemWindows(false);

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
            );

            Insets keyboard = insets.getInsets(
                    WindowInsetsCompat.Type.ime()
            );

            view.setPadding(
                    left + bars.left,
                    top + bars.top,
                    right + bars.right,
                    bottom + Math.max(bars.bottom, keyboard.bottom)
            );

            return WindowInsetsCompat.CONSUMED;
        });

        ViewCompat.requestApplyInsets(root);
    }

    /*
     * Returns to Login and removes the signed-in screens.
     * Android Back cannot reopen those previous screens.
     */
    public static void signOut(AppCompatActivity activity) {
        Intent intent = new Intent(activity, LoginActivity.class);

        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        activity.startActivity(intent);
        activity.finish();
    }
}
