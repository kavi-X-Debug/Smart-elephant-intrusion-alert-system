// FILE: app/src/main/java/com/elephantalert/app/LoginActivity.java
// Smart Elephant Intrusion Alert and Prediction System
// LoginActivity — Firebase email/password authentication screen for farmers.
// Entry point of the app. On successful login, navigates to DashboardActivity.

package com.elephantalert.app;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;

/**
 * LoginActivity handles farmer authentication using Firebase email/password login.
 * This is the launcher activity — the first screen farmers see when opening the app.
 *
 * Flow:
 * 1. Farmer enters email and password
 * 2. Firebase Authentication validates the credentials
 * 3. On success: Firebase ID token is retrieved and saved to SharedPreferences,
 *    then the farmer is navigated to DashboardActivity
 * 4. On failure: An error Toast is shown with the specific failure reason
 *
 * If a farmer is already logged in (Firebase session persists), they are
 * automatically redirected to the Dashboard without needing to re-enter credentials.
 *
 * OOP: Inheritance - extends BaseActivity for shared behaviour
 */
// OOP: Inheritance - extends BaseActivity for shared behaviour
public class LoginActivity extends BaseActivity {

    // UI Components — email input field with Material Design wrapper
    private TextInputLayout tilEmail;
    private TextInputEditText etEmail;

    // UI Components — password input field with Material Design wrapper
    private TextInputLayout tilPassword;
    private TextInputEditText etPassword;

    // UI Components — login button and loading indicator
    private MaterialButton btnLogin;
    private ProgressBar progressBar;

    // UI Components — app title and subtitle text views
    private TextView tvAppTitle;
    private TextView tvAppSubtitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check if farmer is already logged in from a previous session
        // Firebase Auth persists the session — no need to re-login
        if (isUserLoggedIn()) {
            navigateToDashboard();
            return; // Skip rendering the login screen
        }

        // Make the status bar transparent for a full-screen immersive login experience
        Window window = getWindow();
        window.setFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        window.setStatusBarColor(Color.TRANSPARENT);

        setContentView(R.layout.activity_login);

        // Initialize all UI components by finding them in the layout
        initializeViews();

        // Set up the login button click listener
        setupLoginButton();
    }

    /**
     * Initializes all UI component references from the activity_login.xml layout.
     * Each view is found by its unique ID and stored in the corresponding field.
     */
    private void initializeViews() {
        tilEmail = findViewById(R.id.til_email);
        etEmail = findViewById(R.id.et_email);
        tilPassword = findViewById(R.id.til_password);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        progressBar = findViewById(R.id.progress_bar);
        tvAppTitle = findViewById(R.id.tv_app_title);
        tvAppSubtitle = findViewById(R.id.tv_app_subtitle);
    }

    /**
     * Sets up the login button's click listener.
     * When clicked, it validates the input fields and initiates
     * Firebase email/password authentication.
     */
    private void setupLoginButton() {
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });
    }

    /**
     * Validates the email and password fields, then attempts Firebase authentication.
     * Validation checks:
     * - Email must not be empty
     * - Password must not be empty
     * - Password must be at least 6 characters (Firebase minimum requirement)
     */
    private void attemptLogin() {
        // Clear any previous error messages
        tilEmail.setError(null);
        tilPassword.setError(null);

        // Get the trimmed email and password values
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

        // Validate email field — must not be empty
        if (TextUtils.isEmpty(email)) {
            tilEmail.setError("Please enter your email address");
            etEmail.requestFocus();
            return;
        }

        // Validate password field — must not be empty
        if (TextUtils.isEmpty(password)) {
            tilPassword.setError("Please enter your password");
            etPassword.requestFocus();
            return;
        }

        // Validate password length — Firebase requires minimum 6 characters
        if (password.length() < 6) {
            tilPassword.setError("Password must be at least 6 characters");
            etPassword.requestFocus();
            return;
        }

        // Show loading state — disable button and show progress bar
        showLoading(true);

        // Authenticate with Firebase using email and password
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        // Authentication successful — retrieve the Firebase ID token
                        FirebaseUser user = firebaseAuth.getCurrentUser();
                        if (user != null) {
                            retrieveAndSaveToken(user);
                        } else {
                            // Unexpected: auth succeeded but no user returned
                            showLoading(false);
                            Toast.makeText(LoginActivity.this,
                                    "Authentication error. Please try again.",
                                    Toast.LENGTH_LONG).show();
                        }
                    } else {
                        // Authentication failed — show error message to farmer
                        showLoading(false);
                        String errorMessage = "Login failed";
                        if (task.getException() != null) {
                            errorMessage = task.getException().getMessage();
                        }
                        Toast.makeText(LoginActivity.this,
                                "Login failed: " + errorMessage,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    /**
     * Retrieves the Firebase ID token after successful authentication
     * and saves it to SharedPreferences. This token is used as a Bearer
     * token in the Authorization header for all API requests to the
     * Spring Boot backend.
     *
     * @param user The authenticated FirebaseUser object
     */
    private void retrieveAndSaveToken(FirebaseUser user) {
        user.getIdToken(true)
                .addOnSuccessListener(result -> {
                    String idToken = result.getToken();
                    if (idToken != null) {
                        // Save the Firebase ID token to SharedPreferences
                        // This token will be used by all subsequent API calls
                        saveToken(idToken);

                        // Show success message and navigate to Dashboard
                        Toast.makeText(LoginActivity.this,
                                "Welcome! Login successful.",
                                Toast.LENGTH_SHORT).show();
                        navigateToDashboard();
                    } else {
                        showLoading(false);
                        Toast.makeText(LoginActivity.this,
                                "Failed to retrieve authentication token.",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(LoginActivity.this,
                            "Token retrieval failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    /**
     * Navigates to the DashboardActivity after successful login.
     * Clears the back stack so the farmer cannot press back to return
     * to the login screen (they must use the logout button instead).
     */
    private void navigateToDashboard() {
        Intent dashboardIntent = new Intent(LoginActivity.this, DashboardActivity.class);
        dashboardIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(dashboardIntent);
        finish(); // Close LoginActivity so it's removed from back stack
    }

    /**
     * Toggles the loading state of the login form.
     * When loading:
     * - Progress bar becomes visible
     * - Login button is disabled and text changes to "Authenticating..."
     * When not loading:
     * - Progress bar is hidden
     * - Login button is re-enabled with original text
     *
     * @param isLoading true to show loading state, false to restore normal state
     */
    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            btnLogin.setEnabled(false);
            btnLogin.setText("Authenticating...");
        } else {
            progressBar.setVisibility(View.GONE);
            btnLogin.setEnabled(true);
            btnLogin.setText("LOGIN");
        }
    }
}
