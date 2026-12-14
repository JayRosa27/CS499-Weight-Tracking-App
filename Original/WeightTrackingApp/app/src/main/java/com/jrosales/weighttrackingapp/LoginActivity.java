package com.jrosales.weighttrackingapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/*
 * LoginActivity
 * This is the first screen the user sees.
 *
 * What it does:
 * 1) Gets email + password from the user
 * 2) Checks that login info in the database
 * 3) If login is correct, sends user to HomeActivity
 * 4) If the user is new, they can go to RegisterActivity
 */
public class LoginActivity extends AppCompatActivity {

    // ===== UI elements from activity_login.xml =====
    private EditText editEmail;
    private EditText editPassword;
    private Button buttonLogin;
    private TextView buttonGoRegister;

    // Database helper (used to check login info)
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Connect this Activity to its layout file
        setContentView(R.layout.activity_login);

        // Create the database helper
        db = new DatabaseHelper(this);

        // Connect Java variables to XML views (matching IDs)
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        buttonLogin = findViewById(R.id.buttonLogin);
        buttonGoRegister = findViewById(R.id.buttonGoRegister);

        // When the user presses "Log In", try to log them in
        buttonLogin.setOnClickListener(v -> attemptLogin());

        // If they don’t have an account, send them to register screen
        buttonGoRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    /*
     * attemptLogin()
     * This method checks the user's email and password.
     * If correct -> go to HomeActivity
     * If incorrect -> show error message
     */
    private void attemptLogin() {

        // Get user input from the textboxes
        // Trim removes extra spaces; toLowerCase makes email case-insensitive
        String email = editEmail.getText().toString().trim().toLowerCase();
        String password = editPassword.getText().toString().trim();

        // Basic validation: do not allow empty inputs
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Hash the password so we never compare or store the real password
        String hash = PasswordUtil.sha256(password);

        // Check if the login is valid in the database
        boolean valid = db.validateLogin(email, hash);

        if (valid) {
            // Get the user’s ID (we use this to load only their data in HomeActivity)
            int userId = db.getUserIdByEmail(email);

            // Safety check
            if (userId == -1) {
                Toast.makeText(this, "Login error. Please try again.", Toast.LENGTH_SHORT).show();
                return;
            }

            // Get the user's full name (optional, for a welcome message)
            String fullName = db.getFullNameByUserId(userId);

            Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show();

            // Send the user to HomeActivity and pass the user data
            Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
            intent.putExtra("USER_ID", userId);
            intent.putExtra("USER_FULL_NAME", fullName);

            startActivity(intent);

            // Close login screen so they can’t go back to it with the back button
            finish();

        } else {
            // If login fails, show message
            Toast.makeText(this, "Invalid login. Please try again or create an account.", Toast.LENGTH_SHORT).show();
        }
    }
}