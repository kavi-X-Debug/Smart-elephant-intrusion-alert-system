// FILE: app/src/main/java/com/elephantalert/app/BaseActivity.java
// Smart Elephant Intrusion Alert and Prediction System
// BaseActivity — Abstract parent class extended by all activities in the app.
// Provides shared functionality: toolbar setup, Firebase token management, logout logic.

package com.elephantalert.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.LayoutRes;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * BaseActivity is the abstract parent class for all activities in the Elephant Alert app.
 * It centralizes common operations so that child activities (DashboardActivity, AlertListActivity,
 * ProfileActivity) inherit shared behaviour without code duplication.
 *
 * OOP: Abstraction — BaseActivity defines a template for all screens in the app.
 * Child activities override specific behaviour while reusing common logic.
 */
// OOP: Abstraction - BaseActivity provides a common template for all app screens
public abstract class BaseActivity extends AppCompatActivity {

    // SharedPreferences file name — stores Firebase ID token for API authorization
    protected static final String PREFS_NAME = "ElephantAlertPrefs";

    // SharedPreferences key for the Firebase ID token used in Authorization header
    protected static final String KEY_TOKEN = "firebase_id_token";

    // Firebase Authentication instance — used for user state and logout
    protected FirebaseAuth firebaseAuth;

    // SharedPreferences instance — persistent key-value storage for token and user data
    protected SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Initialize Firebase Auth instance for authentication operations
        firebaseAuth = FirebaseAuth.getInstance();

        // Initialize SharedPreferences for reading/writing the stored Firebase token
        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    }

    /**
     * Sets up the Material toolbar with the given title.
     * If the activity is not the DashboardActivity (main screen), a back arrow is shown
     * so the farmer can navigate back to the previous screen.
     *
     * @param toolbarId The resource ID of the Toolbar view in the activity's layout
     * @param title     The title to display on the toolbar (e.g., "Dashboard", "Alert History")
     * @param showBack  Whether to show the back navigation arrow
     */
    protected void setupToolbar(int toolbarId, String title, boolean showBack) {
        Toolbar toolbar = findViewById(toolbarId);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle(title);
                getSupportActionBar().setDisplayHomeAsUpEnabled(showBack);
                getSupportActionBar().setDisplayShowHomeEnabled(showBack);
            }
        }
    }

    /**
     * Retrieves the Firebase ID token stored in SharedPreferences.
     * This token is sent as a Bearer token in the Authorization header
     * for all Retrofit API calls to the Spring Boot backend.
     *
     * @return The Firebase ID token string, or an empty string if not found
     */
    // OOP: Encapsulation - token access is controlled through this method
    protected String getStoredToken() {
        return sharedPreferences.getString(KEY_TOKEN, "");
    }

    /**
     * Saves the Firebase ID token to SharedPreferences.
     * Called after successful login to persist the token for subsequent API calls.
     *
     * @param token The Firebase ID token to store
     */
    protected void saveToken(String token) {
        sharedPreferences.edit().putString(KEY_TOKEN, token).apply();
    }

    /**
     * Refreshes the Firebase ID token by requesting a new one from Firebase Auth.
     * Firebase tokens expire after 1 hour, so this ensures API calls always
     * use a valid, non-expired token. The refreshed token is automatically
     * saved to SharedPreferences.
     */
    protected void refreshFirebaseToken() {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser != null) {
            currentUser.getIdToken(true)
                    .addOnSuccessListener(result -> {
                        String newToken = result.getToken();
                        if (newToken != null) {
                            saveToken(newToken);
                        }
                    })
                    .addOnFailureListener(e -> {
                        // Token refresh failed — log the farmer out for security
                        Toast.makeText(this, "Session expired. Please log in again.",
                                Toast.LENGTH_LONG).show();
                        performLogout();
                    });
        }
    }

    /**
     * Logs the farmer out of the app by:
     * 1. Signing out from Firebase Authentication
     * 2. Clearing the stored token from SharedPreferences
     * 3. Navigating back to the LoginActivity
     * 4. Clearing the back stack so the farmer cannot press back to return
     */
    protected void performLogout() {
        // Sign out from Firebase Authentication
        firebaseAuth.signOut();

        // Clear the stored Firebase ID token from SharedPreferences
        sharedPreferences.edit().remove(KEY_TOKEN).apply();

        // Navigate to LoginActivity and clear the entire back stack
        Intent loginIntent = new Intent(this, LoginActivity.class);
        loginIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(loginIntent);
        finish();
    }

    /**
     * Checks if a user is currently logged in via Firebase Authentication.
     * Used to redirect unauthenticated users back to the login screen.
     *
     * @return true if a Firebase user is signed in, false otherwise
     */
    protected boolean isUserLoggedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    /**
     * Returns the currently signed-in Firebase user.
     *
     * @return FirebaseUser object or null if no user is signed in
     */
    protected FirebaseUser getCurrentUser() {
        return firebaseAuth.getCurrentUser();
    }

    /**
     * Handles the toolbar back arrow press.
     * When the farmer taps the back arrow on the toolbar, this method is called
     * and it behaves the same as pressing the device's back button.
     */
    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
