package com.jrosales.weighttrackingapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/*
 * HomeActivity (Multi-user)
 * - Shows a welcome message
 * - Lets user CREATE / READ / UPDATE / DELETE weight entries (CRUD)
 * - Lets user set/update a goal weight
 * - If goal is reached: optionally send SMS (only if enabled + permission allowed)
 *
 */
public class HomeActivity extends AppCompatActivity {

    // ===== UI components =====
    private TextView tvGreeting, tvGoal, textNotificationSettings;
    private MaterialButton buttonUpdateGoal, buttonAddEntry;
    private EditText editDate, editWeight;
    private RadioButton radioButtonLb, radioButtonKg;
    private RecyclerView recyclerEntries;

    // ===== Database + session data =====
    private DatabaseHelper db;
    private int userId = -1;
    private String fullName = "";

    // ===== RecyclerView data =====
    private final List<Entry> entryList = new ArrayList<>();
    private EntryAdapter adapter;

    // Used so we don’t spam SMS every time a goal is reached
    private static final String PREFS_GOAL = "goal_prefs";
    private String celebratedKey;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        db = new DatabaseHelper(this);

        // ===== Get user data from LoginActivity =====
        userId = getIntent().getIntExtra("USER_ID", -1);
        fullName = getIntent().getStringExtra("USER_FULL_NAME");

        if (fullName == null) fullName = "";
        celebratedKey = "celebrated_user_" + userId;

        // If no userId, send them back to login
        if (userId == -1) {
            Toast.makeText(this, "Session expired. Please log in again.", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        // ===== Connect Java variables to XML IDs =====
        tvGreeting = findViewById(R.id.tvGreeting);
        tvGoal = findViewById(R.id.tvGoal);
        buttonUpdateGoal = findViewById(R.id.buttonUpdateGoal);

        editDate = findViewById(R.id.editDate);
        editWeight = findViewById(R.id.editWeight);
        radioButtonLb = findViewById(R.id.radioButtonLb);
        radioButtonKg = findViewById(R.id.radioButtonKg);
        buttonAddEntry = findViewById(R.id.buttonAddEntry);

        recyclerEntries = findViewById(R.id.recyclerEntries);
        textNotificationSettings = findViewById(R.id.textNotificationSettings);

        // ===== Greeting message =====
        if (!fullName.isEmpty()) {
            tvGreeting.setText("Welcome " + fullName + "!");
        } else {
            tvGreeting.setText("Welcome!");
        }

        // ===== RecyclerView setup (GRID) =====
        recyclerEntries.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(this, 1));

        adapter = new EntryAdapter(entryList, new EntryAdapter.EntryActionListener() {
            @Override
            public void onRowClick(Entry entry) {
                // Row tap = edit entry
                showEditDialog(entry);
            }

            @Override
            public void onDelete(Entry entry) {
                // Delete button = delete entry
                confirmDelete(entry);
            }
        });

        recyclerEntries.setAdapter(adapter);

        // ===== Load database data for THIS user =====
        loadGoalFromDb();
        loadEntriesFromDb();

        // ===== Button actions =====
        buttonAddEntry.setOnClickListener(v -> addEntry());
        buttonUpdateGoal.setOnClickListener(v -> showGoalDialog());

        // Go to SMS settings screen
        textNotificationSettings.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, SmsActivity.class);
            intent.putExtra("USER_ID", userId);
            intent.putExtra("USER_FULL_NAME", fullName);
            startActivity(intent);
        });
    }

    // ===================== CREATE entry =====================
    private void addEntry() {
        String date = editDate.getText().toString().trim();
        String weightText = editWeight.getText().toString().trim();

        if (date.isEmpty() || weightText.isEmpty()) {
            Toast.makeText(this, "Please enter date and weight.", Toast.LENGTH_SHORT).show();
            return;
        }

        double weightValue;
        try {
            weightValue = Double.parseDouble(weightText);
        } catch (Exception e) {
            Toast.makeText(this, "Weight must be numeric.", Toast.LENGTH_SHORT).show();
            return;
        }

        String unit = radioButtonKg.isChecked() ? "kg" : "lb";

        long id = db.addEntry(userId, date, weightValue, unit);
        if (id == -1) {
            Toast.makeText(this, "Error adding entry.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Clear inputs after saving
        editDate.setText("");
        editWeight.setText("");
        radioButtonLb.setChecked(true);

        // Reload entries list
        loadEntriesFromDb();

        // Check if user reached the goal and send SMS if enabled
        checkGoalAndMaybeNotify(weightValue, unit);

        Toast.makeText(this, "Entry added!", Toast.LENGTH_SHORT).show();
    }

    // ===================== READ entries =====================
    private void loadEntriesFromDb() {
        entryList.clear();

        Cursor cursor = db.getAllEntries(userId);
        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ENTRY_ID));
            String date = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ENTRY_DATE));
            double weight = cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ENTRY_WEIGHT));
            String unit = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ENTRY_UNIT));

            entryList.add(new Entry(id, date, weight, unit));
        }
        cursor.close();

        adapter.notifyDataSetChanged();
    }

    // ===================== DELETE entry =====================
    private void confirmDelete(Entry entry) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Entry")
                .setMessage("Are you sure you want to delete this entry?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    boolean deleted = db.deleteEntry(userId, entry.id);
                    if (deleted) {
                        Toast.makeText(this, "Entry deleted.", Toast.LENGTH_SHORT).show();
                        loadEntriesFromDb();
                    } else {
                        Toast.makeText(this, "Delete failed.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ===================== READ goal =====================
    private void loadGoalFromDb() {
        Cursor cursor = db.getGoalForUser(userId);

        if (cursor.moveToFirst()) {
            double goal = cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_GOAL_WEIGHT));
            String unit = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_GOAL_UNIT));
            tvGoal.setText("Goal: " + goal + " " + unit);
        } else {
            tvGoal.setText("Goal: Not set");
        }

        cursor.close();
    }

    // ===================== UPDATE/INSERT goal =====================
    private void showGoalDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Update Goal");

        // Simple layout inside the dialog
        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);

        EditText goalInput = new EditText(this);
        goalInput.setHint("Goal weight");
        goalInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(goalInput);

        RadioGroup unitGroup = new RadioGroup(this);
        unitGroup.setOrientation(RadioGroup.HORIZONTAL);

        RadioButton lb = new RadioButton(this);
        lb.setText("lb");
        RadioButton kg = new RadioButton(this);
        kg.setText("kg");

        unitGroup.addView(lb);
        unitGroup.addView(kg);
        lb.setChecked(true);

        layout.addView(unitGroup);
        builder.setView(layout);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String goalText = goalInput.getText().toString().trim();
            if (goalText.isEmpty()) {
                Toast.makeText(this, "Please enter a goal weight.", Toast.LENGTH_SHORT).show();
                return;
            }

            double goalValue;
            try {
                goalValue = Double.parseDouble(goalText);
            } catch (Exception e) {
                Toast.makeText(this, "Goal must be numeric.", Toast.LENGTH_SHORT).show();
                return;
            }

            String unit = kg.isChecked() ? "kg" : "lb";

            boolean saved = db.upsertGoalForUser(userId, goalValue, unit);
            if (saved) {
                Toast.makeText(this, "Goal updated!", Toast.LENGTH_SHORT).show();
                loadGoalFromDb();

                // Reset celebration flag after goal changes
                SharedPreferences prefs = getSharedPreferences(PREFS_GOAL, MODE_PRIVATE);
                prefs.edit().putBoolean(celebratedKey, false).apply();
            } else {
                Toast.makeText(this, "Goal update failed.", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    // ===================== UPDATE entry =====================
    private void showEditDialog(Entry entry) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Entry");

        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);

        EditText dateInput = new EditText(this);
        dateInput.setHint("Date (MM/DD/YYYY)");
        dateInput.setText(entry.date);
        layout.addView(dateInput);

        EditText weightInput = new EditText(this);
        weightInput.setHint("Weight");
        weightInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        weightInput.setText(String.valueOf(entry.weight));
        layout.addView(weightInput);

        RadioGroup unitGroup = new RadioGroup(this);
        unitGroup.setOrientation(RadioGroup.HORIZONTAL);

        RadioButton lb = new RadioButton(this);
        lb.setText("lb");
        RadioButton kg = new RadioButton(this);
        kg.setText("kg");

        unitGroup.addView(lb);
        unitGroup.addView(kg);

        if ("kg".equalsIgnoreCase(entry.unit)) {
            kg.setChecked(true);
        } else {
            lb.setChecked(true);
        }

        layout.addView(unitGroup);
        builder.setView(layout);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String newDate = dateInput.getText().toString().trim();
            String newWeightText = weightInput.getText().toString().trim();
            String newUnit = kg.isChecked() ? "kg" : "lb";

            if (newDate.isEmpty() || newWeightText.isEmpty()) {
                Toast.makeText(this, "Date and weight are required.", Toast.LENGTH_SHORT).show();
                return;
            }

            double newWeight;
            try {
                newWeight = Double.parseDouble(newWeightText);
            } catch (Exception e) {
                Toast.makeText(this, "Weight must be numeric.", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean updated = db.updateEntry(userId, entry.id, newDate, newWeight, newUnit);
            if (updated) {
                Toast.makeText(this, "Entry updated!", Toast.LENGTH_SHORT).show();
                loadEntriesFromDb();
            } else {
                Toast.makeText(this, "Update failed.", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    /*
     * Goal reached behavior:
     * - If goal exists and unit matches
     * - If entryWeight <= goal (lose-weight style goal)
     * - Send SMS only one time (prevents spam)
     */
    private void checkGoalAndMaybeNotify(double entryWeight, String entryUnit) {

        Cursor cursor = db.getGoalForUser(userId);
        if (!cursor.moveToFirst()) {
            cursor.close();
            return;
        }

        double goal = cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_GOAL_WEIGHT));
        String goalUnit = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_GOAL_UNIT));
        cursor.close();

        // Simple compare: only if units match
        if (!goalUnit.equalsIgnoreCase(entryUnit)) return;

        SharedPreferences prefs = getSharedPreferences(PREFS_GOAL, MODE_PRIVATE);
        boolean alreadyCelebrated = prefs.getBoolean(celebratedKey, false);

        // Goal reached when entry <= goal
        if (entryWeight <= goal) {

            if (!alreadyCelebrated) {
                prefs.edit().putBoolean(celebratedKey, true).apply();

                // Send SMS only if enabled (and permission should be handled in SmsActivity)
                if (SmsPrefs.isSmsEnabled(this)) {
                    SmsUtil.sendGoalReachedSms(
                            this,
                            "5554",
                            "Congrats! You reached your goal weight: " + goal + " " + goalUnit + "!"
                    );
                }

                Toast.makeText(this, "🎉 Goal reached!", Toast.LENGTH_SHORT).show();
            }

        } else {
            // If they go above goal again, reset so they can get notified next time
            prefs.edit().putBoolean(celebratedKey, false).apply();
        }
    }
}