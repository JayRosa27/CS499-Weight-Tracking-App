package com.jrosales.weighttrackingapp.controller;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.jrosales.weighttrackingapp.PasswordUtil;
import com.jrosales.weighttrackingapp.R;
import com.jrosales.weighttrackingapp.model.DatabaseHelper;

/*
 * RegisterActivity
 *
 * This screen allows a new user to:
 * 1) Enter their full name
 * 2) Enter email and password
 * 3) Choose a goal preference
 * 4) Save their account into the database
 */
public class RegisterActivity extends AppCompatActivity {

    // ===== UI elements from activity_register.xml =====
    private EditText editFullName;
    private EditText editRegEmail;
    private EditText editRegPassword;
    private EditText editConfirmPassword;
    private RadioGroup radioGoalPreference;
    private Button buttonCreateAccount;
    private TextView textBackToLogin;

    // Database helper (used to insert the new user)
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Connect this Activity to its layout file
        setContentView(R.layout.activity_register);

        db = new DatabaseHelper(this);

        // Connect Java variables to XML views
        editFullName = findViewById(R.id.editFullName);
        editRegEmail = findViewById(R.id.editRegEmail);
        editRegPassword = findViewById(R.id.editRegPassword);
        editConfirmPassword = findViewById(R.id.editConfirmPassword);
        radioGoalPreference = findViewById(R.id.radioGoalPreference);
        buttonCreateAccount = findViewById(R.id.buttonCreateAccount);
        textBackToLogin = findViewById(R.id.textBackToLogin);

        // When user clicks "Create Account"
        buttonCreateAccount.setOnClickListener(v -> createAccount());

        // If they already have an account, go back to Login screen
        textBackToLogin.setOnClickListener(v -> {
            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }

    /*
     * createAccount()
     * This method validates user input,
     * checks if account already exists,
     * hashes the password,
     * and saves the user in the database.
     */
    private void createAccount() {

        // Get values from input fields
        String fullName = editFullName.getText().toString().trim();
        String email = editRegEmail.getText().toString().trim().toLowerCase();
        String password = editRegPassword.getText().toString().trim();
        String confirm = editConfirmPassword.getText().toString().trim();

        // Make sure required fields are filled
        if (email.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            Toast.makeText(this, "Please fill out email and passwords.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if passwords match
        if (!password.equals(confirm)) {
            Toast.makeText(this, "Passwords do not match.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if this email already exists in the database
        if (db.userExists(email)) {
            Toast.makeText(this, "Account already exists. Please log in.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Get selected goal preference
        String goalPref = getSelectedGoalPreference();

        // Hash the password before saving
        String hash = PasswordUtil.sha256(password);

        // Insert user into the database
        boolean inserted = db.registerUser(fullName, email, hash, goalPref);

        if (inserted) {
            Toast.makeText(this, "Account created! Please log in.", Toast.LENGTH_SHORT).show();

            // After successful registration, send user back to login
            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, "Error creating account. Try again.", Toast.LENGTH_SHORT).show();
        }
    }

    /*
     * getSelectedGoalPreference()
     * Returns the selected radio button text.
     * If none selected, returns "Not set".
     */
    private String getSelectedGoalPreference() {

        int checkedId = radioGoalPreference.getCheckedRadioButtonId();

        if (checkedId == -1) {
            return "Not set";
        }

        RadioButton selected = findViewById(checkedId);
        return selected.getText().toString();
    }
}