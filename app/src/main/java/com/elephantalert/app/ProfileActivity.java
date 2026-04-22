// FILE: app/src/main/java/com/elephantalert/app/ProfileActivity.java
// Smart Elephant Intrusion Alert and Prediction System
// ProfileActivity — Shows the logged-in farmer's profile details
// and provides a logout option.

package com.elephantalert.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;

/**
 * ProfileActivity displays the logged-in farmer's profile information
 * and provides account management options including logout.
 *
 * Features:
 * - Displays the farmer's email address from Firebase Auth
 * - Displays the farmer's display name (if set in Firebase)
 * - Shows the user's unique Firebase UID
 * - Shows account creation and last sign-in timestamps
 * - Logout button with confirmation dialog
 * - App information section (version, system description)
 * - Bottom navigation for screen switching
 *
 * OOP: Inheritance - extends BaseActivity for shared behaviour
 */
// OOP: Inheritance - extends BaseActivity for shared behaviour
public class ProfileActivity extends BaseActivity {

    // ========================================================================
    // UI COMPONENTS
    // ========================================================================

    // Profile avatar initial — displays the first letter of the user's email
    private TextView tvAvatarInitial;

    // User information displays
    private TextView tvUserName;
    private TextView tvUserEmail;
    private TextView tvUserId;
    private TextView tvAccountCreated;
    private TextView tvLastSignIn;

    // Profile info cards
    private MaterialCardView cardProfile;
    private MaterialCardView cardAccountInfo;
    private MaterialCardView cardAppInfo;

    // App info displays
    private TextView tvAppVersion;
    private TextView tvAppDescription;

    // Logout button
    private MaterialButton btnLogout;

    // Bottom navigation bar
    private BottomNavigationView bottomNavigation;

    // ========================================================================
    // LIFECYCLE METHODS
    // ========================================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Verify farmer is logged in
        if (!isUserLoggedIn()) {
            performLogout();
            return;
        }

        // Initialize UI components
        initializeViews();

        // Set up toolbar with back arrow
        setupToolbar(R.id.toolbar_profile, "My Profile", true);

        // Load and display user profile information
        loadUserProfile();

        // Set up the logout button
        setupLogoutButton();

        // Set up bottom navigation
        setupBottomNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Update bottom navigation selected state
        bottomNavigation.setSelectedItemId(R.id.nav_profile);
    }

    // ========================================================================
    // INITIALIZATION METHODS
    // ========================================================================

    /**
     * Initializes all UI component references from activity_profile.xml.
     */
    private void initializeViews() {
        // Avatar
        tvAvatarInitial = findViewById(R.id.tv_avatar_initial);

        // User info
        tvUserName = findViewById(R.id.tv_user_name);
        tvUserEmail = findViewById(R.id.tv_user_email);
        tvUserId = findViewById(R.id.tv_user_id);
        tvAccountCreated = findViewById(R.id.tv_account_created);
        tvLastSignIn = findViewById(R.id.tv_last_sign_in);

        // Cards
        cardProfile = findViewById(R.id.card_profile);
        cardAccountInfo = findViewById(R.id.card_account_info);
        cardAppInfo = findViewById(R.id.card_app_info);

        // App info
        tvAppVersion = findViewById(R.id.tv_app_version);
        tvAppDescription = findViewById(R.id.tv_app_description);

        // Logout button
        btnLogout = findViewById(R.id.btn_logout);

        // Bottom navigation
        bottomNavigation = findViewById(R.id.bottom_navigation_profile);
    }

    // ========================================================================
    // PROFILE DATA
    // ========================================================================

    /**
     * Loads the currently signed-in farmer's profile information from Firebase Auth
     * and displays it in the UI. This includes:
     * - Display name (or "Farmer" as default if not set)
     * - Email address
     * - Firebase UID (unique user identifier)
     * - Account creation date
     * - Last sign-in date
     * - Avatar initial (first letter of email)
     */
    private void loadUserProfile() {
        FirebaseUser user = getCurrentUser();

        if (user != null) {
            // ================================================================
            // Display Name
            // Firebase Auth allows users to set a display name.
            // If not set, we default to "Farmer" as a friendly label.
            // ================================================================
            String displayName = user.getDisplayName();
            if (displayName == null || displayName.isEmpty()) {
                displayName = "Farmer";
            }
            tvUserName.setText(displayName);

            // ================================================================
            // Email Address
            // The primary email used for Firebase email/password authentication.
            // ================================================================
            String email = user.getEmail();
            if (email != null) {
                tvUserEmail.setText(email);

                // Set avatar initial — first letter of email, uppercased
                tvAvatarInitial.setText(String.valueOf(email.charAt(0)).toUpperCase());
            } else {
                tvUserEmail.setText("No email available");
                tvAvatarInitial.setText("?");
            }

            // ================================================================
            // Firebase UID — unique identifier for this user
            // ================================================================
            tvUserId.setText("User ID: " + user.getUid());

            // ================================================================
            // Account Creation Timestamp
            // Firebase stores this as milliseconds since epoch.
            // We format it into a readable date string.
            // ================================================================
            long creationTimestamp = user.getMetadata() != null ?
                    user.getMetadata().getCreationTimestamp() : 0;
            if (creationTimestamp > 0) {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(
                        "dd MMM yyyy, HH:mm", java.util.Locale.getDefault());
                tvAccountCreated.setText("Member since: " +
                        sdf.format(new java.util.Date(creationTimestamp)));
            } else {
                tvAccountCreated.setText("Member since: Unknown");
            }

            // ================================================================
            // Last Sign-In Timestamp
            // Shows when the farmer last logged into the app.
            // ================================================================
            long lastSignIn = user.getMetadata() != null ?
                    user.getMetadata().getLastSignInTimestamp() : 0;
            if (lastSignIn > 0) {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(
                        "dd MMM yyyy, HH:mm", java.util.Locale.getDefault());
                tvLastSignIn.setText("Last sign-in: " +
                        sdf.format(new java.util.Date(lastSignIn)));
            } else {
                tvLastSignIn.setText("Last sign-in: Unknown");
            }

            // ================================================================
            // App Information
            // ================================================================
            tvAppVersion.setText("Version 1.0 (Build 1)");
            tvAppDescription.setText("Smart Elephant Intrusion Alert & Prediction System\n" +
                    "Protecting Sri Lankan farmlands from human-elephant conflict\n" +
                    "using seismic geophone sensor technology.");

        } else {
            // No user signed in — this shouldn't happen due to the check in onCreate
            Toast.makeText(this, "No user found. Please log in.",
                    Toast.LENGTH_LONG).show();
            performLogout();
        }
    }

    // ========================================================================
    // LOGOUT
    // ========================================================================

    /**
     * Sets up the logout button with a confirmation dialog.
     * When the farmer taps "Logout", a Material dialog asks for confirmation
     * before signing out. This prevents accidental logouts.
     */
    private void setupLogoutButton() {
        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLogoutConfirmationDialog();
            }
        });
    }

    /**
     * Shows a Material Design confirmation dialog before logging out.
     * The dialog asks "Are you sure you want to logout?" with
     * "Yes, Logout" and "Cancel" buttons.
     *
     * This prevents accidental logouts, which would require the farmer
     * to re-enter their credentials — inconvenient in field conditions.
     */
    private void showLogoutConfirmationDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("🚪 Logout")
                .setMessage("Are you sure you want to logout?\n\n" +
                        "You will stop receiving push notifications for " +
                        "elephant intrusion alerts until you log in again.")
                .setPositiveButton("Yes, Logout", (dialog, which) -> {
                    // Farmer confirmed logout
                    Toast.makeText(ProfileActivity.this,
                            "Logged out successfully.", Toast.LENGTH_SHORT).show();
                    performLogout(); // Inherited from BaseActivity
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    // Farmer cancelled — dismiss the dialog
                    dialog.dismiss();
                })
                .setCancelable(true)
                .show();
    }

    // ========================================================================
    // BOTTOM NAVIGATION
    // ========================================================================

    /**
     * Sets up bottom navigation with Profile tab selected.
     */
    private void setupBottomNavigation() {
        bottomNavigation.setSelectedItemId(R.id.nav_profile);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_dashboard) {
                // Navigate to Dashboard
                Intent dashIntent = new Intent(ProfileActivity.this, DashboardActivity.class);
                dashIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(dashIntent);
                finish();
                return true;
            } else if (itemId == R.id.nav_alerts) {
                // Navigate to Alert History
                startActivity(new Intent(ProfileActivity.this, AlertListActivity.class));
                return true;
            } else if (itemId == R.id.nav_profile) {
                // Already on Profile — do nothing
                return true;
            }
            return false;
        });
    }
}
