package com.jrosales.weighttrackingapp.controller;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.FrameLayout;
import android.app.DatePickerDialog;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.jrosales.weighttrackingapp.R;
import com.jrosales.weighttrackingapp.model.DatabaseHelper;
import com.jrosales.weighttrackingapp.model.Goal;
import com.jrosales.weighttrackingapp.model.WeightRepository;
import com.jrosales.weighttrackingapp.model.AppPreferences;
import com.jrosales.weighttrackingapp.model.Entry;
import com.jrosales.weighttrackingapp.model.WeightAnalysis;
import com.jrosales.weighttrackingapp.view.WeightChartView;

import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/*
 * Coordinates the dashboard.
 * Displays the user's greeting and goal.
 * Connects the bottom navigation and goal editor.
 */
public class HomeActivity extends AppCompatActivity {

    private static final String PREFS_GOAL = "goal_prefs";

    private TextView tvGreeting;

    // Dashboard values and the graph.
    private TextView tvLatestWeight;
    private TextView tvWeightChange;
    private TextView tvDisplayedRange;
    private WeightChartView weightChart;
    private TextView tvGoal;

    private TextView tvAverageWeight;
    private MaterialButton buttonStartDate;
    private MaterialButton buttonEndDate;

    // Dates chosen in the controls, but not necessarily applied yet.
    private DatePickerDialog activeDatePicker;
    private String selectedStartDate;
    private String selectedEndDate;

    // Dates currently used by the graph.
// Both null means display all history.
    private String appliedStartDate;
    private String appliedEndDate;

    private DatabaseHelper databaseHelper;
    private WeightRepository weightRepository;

    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Stop here if this screen did not receive a user ID.
        if (!AppNavigation.requireUser(this)) {
            return;
        }

        userId = getIntent().getIntExtra("USER_ID", -1);

        databaseHelper = new DatabaseHelper(this);
        weightRepository = new WeightRepository(databaseHelper);

        // Connect Java variables to the dashboard's XML views.
        tvGreeting = findViewById(R.id.tvGreeting);
        tvGoal = findViewById(R.id.tvGoal);

        tvLatestWeight = findViewById(R.id.tvLatestWeight);
        tvWeightChange = findViewById(R.id.tvWeightChange);
        tvDisplayedRange = findViewById(R.id.tvDisplayedRange);

        // Place our custom graph inside the existing XML container.
        FrameLayout graphContainer = findViewById(R.id.graphContainer);
        weightChart = new WeightChartView(this);

        graphContainer.addView(
                weightChart,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                )
        );

        tvAverageWeight = findViewById(R.id.tvAverageWeight);
        buttonStartDate = findViewById(R.id.buttonStartDate);
        buttonEndDate = findViewById(R.id.buttonEndDate);

        // Restore the selected range after screen rotation.
        if (savedInstanceState != null) {
            selectedStartDate = savedInstanceState.getString("selectedStart");
            selectedEndDate = savedInstanceState.getString("selectedEnd");
            appliedStartDate = savedInstanceState.getString("appliedStart");
            appliedEndDate = savedInstanceState.getString("appliedEnd");
        }

        updateDateButtonLabels();

        buttonStartDate.setOnClickListener(view -> showDatePicker(true));
        buttonEndDate.setOnClickListener(view -> showDatePicker(false));

        findViewById(R.id.buttonApplyRange)
                .setOnClickListener(view -> applyDateRange());

        findViewById(R.id.buttonAllHistory)
                .setOnClickListener(view -> {
                    selectedStartDate = null;
                    selectedEndDate = null;
                    appliedStartDate = null;
                    appliedEndDate = null;

                    updateDateButtonLabels();
                    loadWeightProgress();
                });

        findViewById(R.id.buttonUpdateGoal)
                .setOnClickListener(view -> showGoalDialog());

        BottomNavigationView navigation =
                findViewById(R.id.bottomNavigation);

        AppNavigation.bind(this, navigation, R.id.nav_home);

        // Profile can request that Home open the goal editor.
        openRequestedGoal();
    }

    /*
     * Runs when navigation returns to an existing HomeActivity
     * with a new Intent instead of creating another Home screen.
     */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        setIntent(intent);
        openRequestedGoal();
    }

    private void openRequestedGoal() {
        boolean shouldOpenGoal =
                getIntent().getBooleanExtra("OPEN_GOAL", false);

        if (shouldOpenGoal) {
            // Consume the request so it does not reopen automatically.
            getIntent().removeExtra("OPEN_GOAL");
            showGoalDialog();
        }
    }

    /*
     * Refreshes information when Home becomes visible.
     * This also picks up changes made from Profile.
     */
    @Override
    protected void onResume() {
        super.onResume();

        if (weightRepository == null) {
            return;
        }

        loadGreeting();
        loadGoalFromDb();
        loadWeightProgress();
    }

    private void loadGreeting() {
        String fullName =
                databaseHelper.getFullNameByUserId(userId);

        if (fullName == null) {
            fullName = "";
        }

        // Keep the name available for navigation to another screen.
        getIntent().putExtra("USER_FULL_NAME", fullName);

        tvGreeting.setText(
                fullName.isEmpty()
                        ? "Welcome back!"
                        : "Welcome back, " + fullName + "!"
        );
    }

    private void loadGoalFromDb() {
        Goal goal = weightRepository.getGoalForUser(userId);

        // The XML already contains the "Goal weight" label.
        if (goal == null) {
            tvGoal.setText("Not set");
        } else {
            tvGoal.setText(goal.weight + " " + goal.unit);
        }
    }

    /*
     * Latest weight always comes from all saved history.
     * The graph, average, and change use the applied date range.
     */
    private void loadWeightProgress() {
        List<Entry> savedEntries =
                weightRepository.getEntriesForUser(userId);

        String selectedUnit =
                AppPreferences.getDefaultEntryUnit(this, userId);

        try {
            // First analyze all history for the latest recorded weight.
            WeightAnalysis.Result allHistory = WeightAnalysis.analyze(
                    savedEntries,
                    null,
                    null,
                    selectedUnit
            );

            if (allHistory.entries.isEmpty()) {
                tvLatestWeight.setText("—");
            } else {
                Entry latest = allHistory.entries.get(
                        allHistory.entries.size() - 1
                );

                tvLatestWeight.setText(
                        String.format(
                                Locale.getDefault(),
                                "%.1f %s",
                                latest.weight,
                                allHistory.unit
                        )
                );
            }

            boolean filtered = appliedStartDate != null;

            // Reuse the full analysis when no filter is active.
            WeightAnalysis.Result displayed = filtered
                    ? WeightAnalysis.analyze(
                    weightRepository.getEntriesForUserInDateRange(
                            userId, appliedStartDate, appliedEndDate
                    ),
                    null,
                    null,
                    selectedUnit
            )
                    : allHistory;

            tvDisplayedRange.setText(
                    filtered
                            ? appliedStartDate + " – " + appliedEndDate
                            + " • " + displayed.unit
                            : "All entries • " + displayed.unit
            );

            if (displayed.entries.isEmpty()) {
                weightChart.showMessage(
                        filtered
                                ? "No entries for this date range."
                                : "Add a weight entry to see your progress."
                );

                tvAverageWeight.setText("—");
                tvWeightChange.setText(
                        filtered ? "No matching entries" : "No entries yet"
                );
                return;
            }

            weightChart.setEntries(displayed.entries, displayed.unit);

            tvAverageWeight.setText(
                    String.format(
                            Locale.getDefault(),
                            "%.1f %s",
                            displayed.averageWeight,
                            displayed.unit
                    )
            );

            if (displayed.weightChange == null) {
                tvWeightChange.setText("Need entries on different dates");
            } else {
                tvWeightChange.setText(
                        String.format(
                                Locale.getDefault(),
                                "%+.1f %s",
                                displayed.weightChange,
                                displayed.unit
                        )
                );
            }

        } catch (IllegalArgumentException exception) {
            // Clear old values so they are not mistaken for current results.
            tvLatestWeight.setText("—");
            tvAverageWeight.setText("—");
            tvWeightChange.setText("Check saved dates and weights");
            tvDisplayedRange.setText("History unavailable");
            weightChart.showMessage("Unable to display history.");

            Toast.makeText(
                    this,
                    exception.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    /*
     * Opens a calendar for either the start date or the end date.
     * true = start date; false = end date.
     */
    private void showDatePicker(boolean choosingStart) {
        if (activeDatePicker != null) {
            return;
        }

        Calendar initialDate = Calendar.getInstance();

        String existingDate = choosingStart
                ? selectedStartDate
                : selectedEndDate;

        // Reopen the picker at the date previously selected.
        if (existingDate != null) {
            String[] parts = existingDate.split("/");

            initialDate.clear();
            initialDate.set(
                    Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[0]) - 1,
                    Integer.parseInt(parts[1])
            );
        }

        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    // Android months start at 0, so add 1 for display.
                    String dateText = String.format(
                            Locale.US,
                            "%02d/%02d/%04d",
                            month + 1,
                            dayOfMonth,
                            year
                    );

                    if (choosingStart) {
                        selectedStartDate = dateText;
                    } else {
                        selectedEndDate = dateText;
                    }

                    updateDateButtonLabels();
                },
                initialDate.get(Calendar.YEAR),
                initialDate.get(Calendar.MONTH),
                initialDate.get(Calendar.DAY_OF_MONTH)
        );

        picker.setTitle(choosingStart ? "Start date" : "End date");
        activeDatePicker = picker;
        picker.setOnDismissListener(dialog -> {
            if (activeDatePicker == picker) {
                activeDatePicker = null;
            }
        });
        picker.show();
    }

    /*
     * Keeps the purpose of each button visible after choosing a date.
     */
    private void updateDateButtonLabels() {
        buttonStartDate.setText(
                selectedStartDate == null
                        ? "Start date"
                        : "Start\n" + selectedStartDate
        );

        buttonEndDate.setText(
                selectedEndDate == null
                        ? "End date"
                        : "End\n" + selectedEndDate
        );
    }

    /*
     * Validates both dates before changing the displayed range.
     * An invalid selection leaves the previous graph unchanged.
     */
    private void applyDateRange() {
        if (selectedStartDate == null || selectedEndDate == null) {
            Toast.makeText(
                    this,
                    "Select both a start date and an end date.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        try {
            // An empty list lets the existing algorithm validate the
            // dates without loading or processing database entries.
            WeightAnalysis.analyze(
                    Collections.<Entry>emptyList(),
                    selectedStartDate,
                    selectedEndDate,
                    "lb"
            );
        } catch (IllegalArgumentException exception) {
            Toast.makeText(
                    this,
                    exception.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        appliedStartDate = selectedStartDate;
        appliedEndDate = selectedEndDate;

        loadWeightProgress();
    }

    /*
     * Preserve both the controls and the active filter if Android
     * recreates this Activity, such as during screen rotation.
     */
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString("selectedStart", selectedStartDate);
        outState.putString("selectedEnd", selectedEndDate);
        outState.putString("appliedStart", appliedStartDate);
        outState.putString("appliedEnd", appliedEndDate);

        super.onSaveInstanceState(outState);
    }

    /*
     * Builds a dialog for entering a goal weight and unit.
     * Existing goal values are loaded into the form.
     */
    private void showGoalDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);

        int padding =
                (int) (24 * getResources().getDisplayMetrics().density);

        form.setPadding(padding, padding, padding, padding);

        EditText goalInput = new EditText(this);
        goalInput.setHint("Goal weight");
        goalInput.setInputType(
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );

        form.addView(goalInput);

        RadioGroup unitGroup = new RadioGroup(this);
        unitGroup.setOrientation(RadioGroup.HORIZONTAL);

        RadioButton lbButton = new RadioButton(this);
        lbButton.setId(View.generateViewId());
        lbButton.setText("lb");

        RadioButton kgButton = new RadioButton(this);
        kgButton.setId(View.generateViewId());
        kgButton.setText("kg");

        unitGroup.addView(lbButton);
        unitGroup.addView(kgButton);

        form.addView(unitGroup);

        Goal savedGoal =
                weightRepository.getGoalForUser(userId);

        unitGroup.check(lbButton.getId());

        if (savedGoal != null) {
            goalInput.setText(String.valueOf(savedGoal.weight));

            if ("kg".equalsIgnoreCase(savedGoal.unit)) {
                unitGroup.check(kgButton.getId());
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit goal")
                .setView(form)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.show();

        /*
         * Attach the Save listener after showing the dialog.
         * This keeps it open when validation or saving fails.
         */
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String goalText =
                            goalInput.getText().toString().trim();

                    if (goalText.isEmpty()) {
                        goalInput.setError("Enter a goal weight.");
                        return;
                    }

                    double goalValue;

                    try {
                        goalValue = Double.parseDouble(goalText);
                    } catch (NumberFormatException exception) {
                        goalInput.setError("Enter a numeric weight.");
                        return;
                    }

                    if (Double.isNaN(goalValue)
                            || Double.isInfinite(goalValue)
                            || goalValue <= 0) {
                        goalInput.setError(
                                "Enter a positive, finite weight."
                        );
                        return;
                    }

                    String unit =
                            kgButton.isChecked() ? "kg" : "lb";

                    boolean saved = weightRepository.saveGoal(
                            userId,
                            goalValue,
                            unit
                    );

                    if (!saved) {
                        Toast.makeText(
                                this,
                                "Unable to save your goal.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    // Reset the existing goal celebration flag.
                    getSharedPreferences(PREFS_GOAL, MODE_PRIVATE)
                            .edit()
                            .putBoolean(
                                    "celebrated_user_" + userId,
                                    false
                            )
                            .apply();

                    loadGoalFromDb();
                    dialog.dismiss();

                    Toast.makeText(
                            this,
                            "Goal updated!",
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    @Override
    protected void onStop() {
        if (activeDatePicker != null) {
            DatePickerDialog picker = activeDatePicker;
            activeDatePicker = null;
            picker.dismiss();
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }

        super.onDestroy();
    }
}