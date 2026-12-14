package com.jrosales.weighttrackingapp.controller;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.jrosales.weighttrackingapp.PasswordUtil;
import com.jrosales.weighttrackingapp.R;
import com.jrosales.weighttrackingapp.model.DatabaseHelper;

/*
 * LoginActivity
 * This is the first screen the user sees.
 *
 *
 * 1) Gets email + password from the user
 * 2) Checks that login info in the database
 * 3) If login is correct, sends user to HomeActivity
 * 4) If the user is new, they can go to RegisterActivity
 */


public class LoginActivity extends AppCompatActivity {

    // Screen components
    private EditText editEmail;
    private EditText editPassword;
    private Button buttonLogin;
    private TextView buttonGoRegister;

    // Data access
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        databaseHelper = new DatabaseHelper(this);

        bindViews();
        setupListeners();
    }

    /**
     * Connects screen components to their XML IDs.
     */
    private void bindViews() {
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        buttonLogin = findViewById(R.id.buttonLogin);
        buttonGoRegister = findViewById(R.id.buttonGoRegister);
    }

    /**
     * Defines the actions available on this screen.
     */
    private void setupListeners() {
        buttonLogin.setOnClickListener(view -> attemptLogin());
        buttonGoRegister.setOnClickListener(view -> openRegistration());
    }

    /**
     * Validates input and checks the existing local account.
     */
    private void attemptLogin() {
        editEmail.setError(null);
        editPassword.setError(null);

        // Keep normalization consistent with the existing account code.
        String email = editEmail.getText().toString().trim().toLowerCase();
        String password = editPassword.getText().toString().trim();

        if (!validateInputs(email, password)) {
            return;
        }

        String passwordHash = PasswordUtil.sha256(password);

        boolean credentialsValid =
                databaseHelper.validateLogin(email, passwordHash);

        if (!credentialsValid) {
            showMessage("Email or password is incorrect.");
            return;
        }

        int userId = databaseHelper.getUserIdByEmail(email);

        if (userId == -1) {
            showMessage("Unable to open your account. Please try again.");
            return;
        }

        String fullName = databaseHelper.getFullNameByUserId(userId);

        openHome(userId, fullName);
    }

    /**
     * Shows missing-field errors beside the relevant inputs.
     */
    private boolean validateInputs(String email, String password) {
        boolean valid = true;

        if (email.isEmpty()) {
            editEmail.setError("Enter your email.");
            valid = false;
        }

        if (password.isEmpty()) {
            editPassword.setError("Enter your password.");
            valid = false;
        }

        if (!valid) {
            if (email.isEmpty()) {
                editEmail.requestFocus();
            } else {
                editPassword.requestFocus();
            }
        }

        return valid;
    }

    /**
     * Opens the home screen with the signed-in user's information.
     */
    private void openHome(int userId, String fullName) {
        Intent intent = new Intent(LoginActivity.this, HomeActivity.class);

        intent.putExtra("USER_ID", userId);
        intent.putExtra(
                "USER_FULL_NAME",
                fullName == null ? "" : fullName
        );

        startActivity(intent);

        // Prevent Back from returning to the completed login screen.
        finish();
    }

    /**
     * Opens account registration.
     */
    private void openRegistration() {
        Intent intent = new Intent(
                LoginActivity.this,
                RegisterActivity.class
        );

        startActivity(intent);
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }

        super.onDestroy();
    }
}