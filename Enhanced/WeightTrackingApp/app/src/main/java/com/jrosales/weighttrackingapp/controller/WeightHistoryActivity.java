package com.jrosales.weighttrackingapp.controller;

import android.os.Bundle;
import android.text.InputType;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Locale;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import com.jrosales.weighttrackingapp.R;
import com.jrosales.weighttrackingapp.model.DatabaseHelper;
import com.jrosales.weighttrackingapp.model.Entry;
import com.jrosales.weighttrackingapp.model.WeightRepository;
import com.jrosales.weighttrackingapp.model.AppPreferences;
import com.jrosales.weighttrackingapp.view.EntryAdapter;

import java.util.ArrayList;
import java.util.List;

/*
 * Displays and manages the signed-in user's weight history.
 *
 * Entry management is separated from the dashboard so each screen
 * has a clear responsibility. Data is retrieved through
 * WeightRepository, while EntryAdapter displays the saved entries.
 *
 */

public class WeightHistoryActivity extends AppCompatActivity {

    // The Activity owns the database helper and passes it to the repository.
    private DatabaseHelper databaseHelper;
    private WeightRepository weightRepository;
    private int userId;

    // Keep one list instance because the adapter holds a reference to it.
    private final List<Entry> entries = new ArrayList<>();
    private EntryAdapter adapter;

    // Inputs used to create a weight entry.
    private EditText editDate;
    private EditText editWeight;
    private RadioButton radioButtonKg;
    private MaterialButton buttonAddEntry;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_weight_history);

        // Verify that navigation supplied a user ID
        if (!AppNavigation.requireUser(this)) {
            return;
        }

        // Connect Home, History, Settings, and profile.
        AppNavigation.bind(
                this,
                findViewById(R.id.bottomNavigation),
                R.id.nav_history
        );

        // Use the ID passed from the previous screen to load this user's entries.
        userId = getIntent().getIntExtra("USER_ID", -1);

        // Close this screen if the required user ID was not provided.
        if (userId == -1) {
            Toast.makeText(
                    this,
                    "Please log in again.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        databaseHelper = new DatabaseHelper(this);
        weightRepository = new WeightRepository(databaseHelper);

        editDate = findViewById(R.id.editDate);
        editWeight = findViewById(R.id.editWeight);
        radioButtonKg = findViewById(R.id.radioButtonKg);
        buttonAddEntry = findViewById(R.id.buttonAddEntry);

        // Preselect this user's preferred unit for a new entry.
        applyDefaultEntryUnit();

        buttonAddEntry.setOnClickListener(view -> addEntry());

        setupEntryList();
        loadEntries();
    }
    /*
     * Connects the entry list to the RecyclerView.
     * Adapter callbacks let this Activity handle edit and delete requests.
     */
    private void setupEntryList() {
        RecyclerView recyclerEntries =
                findViewById(R.id.recyclerEntries);

        recyclerEntries.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new EntryAdapter(
                entries,
                new EntryAdapter.EntryActionListener() {
                    @Override
                    public void onRowClick(Entry entry) {
                        showEditDialog(entry);
                    }

                    @Override
                    public void onDelete(Entry entry) {
                        confirmDelete(entry);
                    }
                }
        );

        recyclerEntries.setAdapter(adapter);
    }

    /*
     * Retrieves entries through the repository and refreshes the list.
     * Database cursor handling stays outside the Activity.
     */
    private void loadEntries() {
        List<Entry> savedEntries =
                weightRepository.getEntriesForUser(userId);

        entries.clear();
        entries.addAll(savedEntries);
        adapter.notifyDataSetChanged();
    }

    // Release the database resources owned by this Activity.
    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }

        super.onDestroy();
    }

    /*
    * Validates the entry inputs, saves through the repository,
    * and refreshes the displayed history after a successful save.
     */
    private void addEntry() {
        String date = editDate.getText().toString().trim();
        String weightText = editWeight.getText().toString().trim();

        editDate.setError(null);
        editWeight.setError(null);

        if (!isValidDate(date)) {
            editDate.setError("Enter a valid date in MM/DD/YYYY format.");
            editDate.requestFocus();
            return;
        }

        double weight;

        try {
            weight = Double.parseDouble(weightText);
        } catch (NumberFormatException exception) {
            editWeight.setError("Enter a number weight.");
            editWeight.requestFocus();
            return;
        }

        if (Double.isNaN(weight) || Double.isInfinite(weight) || weight <= 0) {
            editWeight.setError("Enter a positive, finite weight.");
            editWeight.requestFocus();
            return;
        }

        String unit = radioButtonKg.isChecked() ? "kg" : "lb";

        long entryId = weightRepository.addEntry(userId, date, weight, unit);

        if (entryId == -1) {
            Toast.makeText(this, "Unable to save the entry, Please try again.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        editDate.setText("");
        editWeight.setText("");

        // Prepare the cleared form for the next entry.
        applyDefaultEntryUnit();

        loadEntries();

        Toast.makeText(this, "Entry added!", Toast.LENGTH_SHORT).show();
    }

    /*
     * Asks for confirmation before deleting an entry.
     * Refreshes the history only after deletion succeeds.
     */
    private void confirmDelete(Entry entry) {
        new AlertDialog.Builder(this)
                .setTitle("Delete entry?")
                .setMessage("This weight entry will be permanently deleted.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    boolean deleted = weightRepository.deleteEntry(
                            userId, entry.id
                    );

                    if (deleted) {
                        loadEntries();

                        Toast.makeText(
                                this, "Entry deleted.", Toast.LENGTH_SHORT)
                                .show();
                    } else {
                        Toast.makeText(
                                this, "Unable to delete the entry. Please try again.", Toast.LENGTH_SHORT)
                                .show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /*
    * Displays an entry's current values and saves valid changes.
    * Keeps the dialog open if validation or saving fails.
     */

    private void showEditDialog(Entry entry) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);

        int padding = (int) (24 * getResources().getDisplayMetrics().density);
        form.setPadding(padding, padding, padding, padding);

        EditText dateInput = new EditText(this);
        dateInput.setHint("Date (MM/DD/YYYY)");
        dateInput.setInputType(InputType.TYPE_CLASS_DATETIME
                | InputType.TYPE_DATETIME_VARIATION_DATE);
        dateInput.setText(entry.date);
        form.addView(dateInput);

        EditText weightInput = new EditText(this);
        weightInput.setHint("Weight");
        weightInput.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        weightInput.setText(String.valueOf(entry.weight));
        form.addView(weightInput);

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

        unitGroup.check(
                "kg".equalsIgnoreCase(entry.unit)
                        ? kgButton.getId()
                        : lbButton.getId()
        );

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit entry")
                .setView(form)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.show();

        // Attach after showing so invalid input doesn't close the dialog.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String date = dateInput.getText().toString().trim();
                    String weightText =
                            weightInput.getText().toString().trim();

                    dateInput.setError(null);
                    weightInput.setError(null);

                    if (!isValidDate(date)) {
                        dateInput.setError("Enter a valid date in MM/DD/YYYY format.");
                        dateInput.requestFocus();
                        return;
                    }

                    if (weightText.isEmpty()) {
                        weightInput.setError("Enter a weight.");
                        weightInput.requestFocus();
                        return;
                    }

                    double weight;

                    try {
                        weight = Double.parseDouble(weightText);
                    } catch (NumberFormatException exception) {
                        weightInput.setError("Enter a numeric weight.");
                        weightInput.requestFocus();
                        return;
                    }

                    if (Double.isNaN(weight)
                            || Double.isInfinite(weight)
                            || weight <= 0) {
                        weightInput.setError("Enter a positive, finite weight.");
                        weightInput.requestFocus();
                        return;
                    }

                    String unit = kgButton.isChecked() ? "kg" : "lb";

                    boolean updated = weightRepository.updateEntry(
                            userId, entry.id, date, weight, unit
                    );

                    if (updated) {
                        loadEntries();
                        dialog.dismiss();

                        Toast.makeText(
                                this,
                                "Entry updated.",
                                Toast.LENGTH_SHORT
                        ).show();
                    } else {
                        Toast.makeText(
                                this,
                                "Unable to update the entry. Please try again.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    /*
     * Requires MM/DD/YYYY and checks that the calendar date exists.
     */
    private boolean isValidDate(String dateText) {
        if (!dateText.matches("[0-9]{2}/[0-9]{2}/[0-9]{4}")) {
            return false;
        }

        SimpleDateFormat format =
                new SimpleDateFormat("MM/dd/yyyy", Locale.US);

        format.setLenient(false);

        ParsePosition position = new ParsePosition(0);

        return format.parse(dateText, position) != null
                && position.getIndex() == dateText.length();
    }

    /*
     * Applies the saved default to the new-entry form.
     * Existing entries keep their saved units.
     */
    private void applyDefaultEntryUnit() {
        String unit =
                AppPreferences.getDefaultEntryUnit(this, userId);

        RadioGroup unitGroup = findViewById(R.id.radioButtonUnit);

        unitGroup.check(
                "kg".equals(unit)
                        ? R.id.radioButtonKg
                        : R.id.radioButtonLb
        );
    }
}
