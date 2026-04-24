// FILE: app/src/main/java/com/elephantalert/app/DashboardActivity.java
// Smart Elephant Intrusion Alert and Prediction System
// DashboardActivity — Main screen showing active elephant intrusion alerts
// in real-time with auto-refresh every 30 seconds.

package com.elephantalert.app;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * DashboardActivity is the main screen of the Elephant Alert app.
 * It displays currently active elephant intrusion alerts in real-time,
 * auto-refreshing every 30 seconds using a Handler + Runnable mechanism.
 *
 * Features:
 * - Summary card showing total active alerts and highest severity zone
 * - RecyclerView displaying active intrusion alerts with severity color coding
 * - Auto-refresh every 30 seconds to keep data current
 * - Bottom navigation for switching between Dashboard, Alert History, and Profile
 * - Real-time Firebase token refresh to ensure API calls remain authenticated
 *
 * OOP: Inheritance - extends BaseActivity for shared behaviour
 */
// OOP: Inheritance - extends BaseActivity for shared behaviour
public class DashboardActivity extends BaseActivity {

    // ========================================================================
    // CONSTANTS
    // ========================================================================

    /** Auto-refresh interval in milliseconds (30 seconds) */
    private static final long REFRESH_INTERVAL_MS = 30000;

    // ========================================================================
    // UI COMPONENTS
    // ========================================================================

    // Summary card components — displays alert count and highest severity zone
    private MaterialCardView cardSummary;
    private TextView tvActiveCount;
    private TextView tvHighestSeverity;
    private TextView tvHighestZone;
    private TextView tvLastUpdated;

    // Status indicator — shows current system status (monitoring/alert)
    private View viewStatusIndicator;
    private TextView tvStatusText;

    // RecyclerView for displaying active intrusion alerts
    private RecyclerView recyclerAlerts;
    private AlertAdapter alertAdapter;
    private List<IntrusionEvent> activeAlertsList;

    // Empty state — shown when no active alerts are detected
    private TextView tvEmptyState;

    // Bottom navigation bar for switching between screens
    private BottomNavigationView bottomNavigation;

    // Loading indicator
    private View progressOverlay;

    // ========================================================================
    // AUTO-REFRESH MECHANISM
    // ========================================================================

    /** Handler for scheduling periodic alert refresh on the main thread */
    private Handler refreshHandler;

    /** Runnable that fetches active alerts and reschedules itself */
    private Runnable refreshRunnable;

    /** Flag to track if auto-refresh is currently active */
    private boolean isRefreshing = false;

    // ========================================================================
    // LIFECYCLE METHODS
    // ========================================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        // Verify farmer is logged in — redirect to login if not
        if (!isUserLoggedIn()) {
            performLogout();
            return;
        }

        // Initialize UI components from the layout
        initializeViews();

        // Set up the toolbar with app title (no back arrow — this is the main screen)
        setupToolbar(R.id.toolbar_dashboard, "Elephant Alert", false);

        // Set up the RecyclerView with adapter for displaying alerts
        setupRecyclerView();

        // Set up bottom navigation for screen switching
        setupBottomNavigation();

        // Initialize the auto-refresh mechanism
        setupAutoRefresh();

        // Refresh the Firebase token to ensure API calls are authenticated
        refreshFirebaseToken();

        // Perform initial data load
        fetchActiveAlerts();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Restart auto-refresh when farmer returns to this screen
        startAutoRefresh();
        // Fetch latest data immediately when screen becomes visible
        fetchActiveAlerts();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Stop auto-refresh when farmer leaves this screen to save battery
        stopAutoRefresh();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up the handler to prevent memory leaks
        stopAutoRefresh();
    }

    // ========================================================================
    // INITIALIZATION METHODS
    // ========================================================================

    /**
     * Initializes all UI component references from the activity_dashboard.xml layout.
     */
    private void initializeViews() {
        // Summary card components
        cardSummary = findViewById(R.id.card_summary);
        tvActiveCount = findViewById(R.id.tv_active_count);
        tvHighestSeverity = findViewById(R.id.tv_highest_severity);
        tvHighestZone = findViewById(R.id.tv_highest_zone);
        tvLastUpdated = findViewById(R.id.tv_last_updated);

        // Status indicator
        viewStatusIndicator = findViewById(R.id.view_status_indicator);
        tvStatusText = findViewById(R.id.tv_status_text);

        // RecyclerView and empty state
        recyclerAlerts = findViewById(R.id.recycler_active_alerts);
        tvEmptyState = findViewById(R.id.tv_empty_state);

        // Bottom navigation
        bottomNavigation = findViewById(R.id.bottom_navigation);

        // Loading overlay
        progressOverlay = findViewById(R.id.progress_overlay);
    }

    /**
     * Sets up the RecyclerView with a LinearLayoutManager and AlertAdapter.
     * The adapter is initialized with an empty list that gets populated
     * after the first API call completes.
     */
    private void setupRecyclerView() {
        activeAlertsList = new ArrayList<>();
        alertAdapter = new AlertAdapter(activeAlertsList, this);
        recyclerAlerts.setLayoutManager(new LinearLayoutManager(this));
        recyclerAlerts.setAdapter(alertAdapter);
        // Optimize RecyclerView performance — all items have the same size
        recyclerAlerts.setHasFixedSize(true);
    }

    /**
     * Sets up the bottom navigation bar with three destinations:
     * 1. Dashboard (current screen) — active alerts
     * 2. Alert History — full event log with filtering
     * 3. Profile — farmer details and logout
     */
    private void setupBottomNavigation() {
        // Set Dashboard as the initially selected item
        bottomNavigation.setSelectedItemId(R.id.nav_dashboard);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_dashboard) {
                // Already on Dashboard — do nothing
                return true;
            } else if (itemId == R.id.nav_heatmap) {
                // Navigate to Heatmap screen
                startActivity(new Intent(DashboardActivity.this, HeatmapActivity.class));
                return true;
            } else if (itemId == R.id.nav_alerts) {
                // Navigate to Alert History screen
                startActivity(new Intent(DashboardActivity.this, AlertListActivity.class));
                return true;
            } else if (itemId == R.id.nav_profile) {
                // Navigate to Profile screen
                startActivity(new Intent(DashboardActivity.this, ProfileActivity.class));
                return true;
            }
            return false;
        });
    }

    // ========================================================================
    // AUTO-REFRESH MECHANISM
    // Using Handler + Runnable to periodically fetch active alerts
    // ========================================================================

    /**
     * Initializes the auto-refresh Handler and Runnable.
     * The Runnable fetches active alerts and then posts itself again
     * after REFRESH_INTERVAL_MS (30 seconds), creating a periodic loop.
     */
    private void setupAutoRefresh() {
        refreshHandler = new Handler(Looper.getMainLooper());
        refreshRunnable = new Runnable() {
            @Override
            public void run() {
                // Fetch the latest active alerts from the backend
                fetchActiveAlerts();
                // Schedule the next refresh after 30 seconds
                refreshHandler.postDelayed(this, REFRESH_INTERVAL_MS);
            }
        };
    }

    /**
     * Starts the auto-refresh cycle if not already running.
     * Called in onResume() when the farmer returns to the Dashboard.
     */
    private void startAutoRefresh() {
        if (!isRefreshing) {
            isRefreshing = true;
            refreshHandler.postDelayed(refreshRunnable, REFRESH_INTERVAL_MS);
        }
    }

    /**
     * Stops the auto-refresh cycle to conserve battery.
     * Called in onPause() when the farmer leaves the Dashboard
     * and in onDestroy() for cleanup.
     */
    private void stopAutoRefresh() {
        isRefreshing = false;
        if (refreshHandler != null) {
            refreshHandler.removeCallbacks(refreshRunnable);
        }
    }

    // ========================================================================
    // DATA FETCHING
    // ========================================================================

    /**
     * Fetches currently active (non-false-alarm, recent) intrusion alerts
     * from the Spring Boot backend via Retrofit.
     *
     * The request includes the Firebase ID token as a Bearer token in the
     * Authorization header. On success, the RecyclerView and summary card
     * are updated with the latest data.
     */
    private void fetchActiveAlerts() {
        String token = getStoredToken();
        if (token.isEmpty()) {
            Toast.makeText(this, "Authentication required. Please log in again.",
                    Toast.LENGTH_LONG).show();
            performLogout();
            return;
        }

        // Show loading overlay on initial load (not on subsequent refreshes)
        if (activeAlertsList.isEmpty()) {
            showLoading(true);
        }

        // Make the API call to fetch active alerts
        ApiClient.getApiService()
                .getActiveAlerts(ApiClient.getBearerToken(token))
                .enqueue(new Callback<List<IntrusionEvent>>() {
                    @Override
                    public void onResponse(Call<List<IntrusionEvent>> call,
                                           Response<List<IntrusionEvent>> response) {
                        showLoading(false);

                        if (response.isSuccessful() && response.body() != null) {
                            List<IntrusionEvent> alerts = response.body();
                            updateAlertsList(alerts);
                            updateSummaryCard(alerts);
                            updateStatusIndicator(alerts);
                        } else if (response.code() == 401 || response.code() == 403) {
                            // Token expired or unauthorized — refresh token and retry
                            refreshFirebaseToken();
                            Toast.makeText(DashboardActivity.this,
                                    "Refreshing authentication...",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(DashboardActivity.this,
                                    "Failed to load alerts. Server error: " + response.code(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<IntrusionEvent>> call, Throwable t) {
                        showLoading(false);
                        Toast.makeText(DashboardActivity.this,
                                "Network error: " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ========================================================================
    // UI UPDATE METHODS
    // ========================================================================

    /**
     * Updates the RecyclerView with the latest active alerts.
     * Clears the existing list and replaces it with fresh data.
     * Shows/hides the empty state message accordingly.
     *
     * @param alerts The list of active IntrusionEvent objects from the backend
     */
    private void updateAlertsList(List<IntrusionEvent> alerts) {
        activeAlertsList.clear();
        activeAlertsList.addAll(alerts);
        alertAdapter.notifyDataSetChanged();

        // Show empty state if no active alerts
        if (alerts.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            recyclerAlerts.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            recyclerAlerts.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Updates the summary card with aggregated alert information:
     * - Total number of active alerts
     * - Highest severity level among active alerts
     * - The zone with the highest severity alert
     * - Last updated timestamp
     *
     * @param alerts The list of active IntrusionEvent objects
     */
    private void updateSummaryCard(List<IntrusionEvent> alerts) {
        // Update active alert count
        tvActiveCount.setText(String.valueOf(alerts.size()));

        if (!alerts.isEmpty()) {
            // Find the highest severity alert
            // Priority: HIGH > MEDIUM > LOW
            IntrusionEvent highestSeverityEvent = findHighestSeverityEvent(alerts);

            if (highestSeverityEvent != null) {
                // Display the highest severity level with color coding
                tvHighestSeverity.setText(highestSeverityEvent.getSeverityLabel());
                tvHighestSeverity.setTextColor(Color.parseColor(
                        highestSeverityEvent.getSeverityColor()));

                // Display the zone with the highest severity
                tvHighestZone.setText(highestSeverityEvent.getZone());
                tvHighestZone.setTextColor(Color.parseColor(
                        highestSeverityEvent.getSeverityColor()));
            }
        } else {
            // No active alerts — show safe status
            tvHighestSeverity.setText("All Clear");
            tvHighestSeverity.setTextColor(Color.parseColor("#44BB44"));
            tvHighestZone.setText("No active zones");
            tvHighestZone.setTextColor(Color.parseColor("#80FFFFFF"));
        }

        // Update the last refreshed timestamp
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(
                "HH:mm:ss", java.util.Locale.getDefault());
        tvLastUpdated.setText("Updated: " + sdf.format(new java.util.Date()));
    }

    /**
     * Updates the status indicator dot and text based on active alerts.
     * - Red pulsing dot + "ALERT ACTIVE" if HIGH severity alerts exist
     * - Orange dot + "MONITORING" if MEDIUM/LOW alerts exist
     * - Green dot + "ALL CLEAR" if no active alerts
     *
     * @param alerts The list of active IntrusionEvent objects
     */
    private void updateStatusIndicator(List<IntrusionEvent> alerts) {
        boolean hasHighSeverity = false;
        for (IntrusionEvent event : alerts) {
            if ("HIGH".equalsIgnoreCase(event.getSeverity())) {
                hasHighSeverity = true;
                break;
            }
        }

        if (hasHighSeverity) {
            // HIGH severity — red indicator, immediate danger
            viewStatusIndicator.setBackgroundColor(Color.parseColor("#FF4444"));
            tvStatusText.setText("⚠ ALERT ACTIVE");
            tvStatusText.setTextColor(Color.parseColor("#FF4444"));
        } else if (!alerts.isEmpty()) {
            // MEDIUM/LOW severity — orange indicator, monitoring
            viewStatusIndicator.setBackgroundColor(Color.parseColor("#FF8800"));
            tvStatusText.setText("⚡ MONITORING");
            tvStatusText.setTextColor(Color.parseColor("#FF8800"));
        } else {
            // No alerts — green indicator, all clear
            viewStatusIndicator.setBackgroundColor(Color.parseColor("#44BB44"));
            tvStatusText.setText("✓ ALL CLEAR");
            tvStatusText.setTextColor(Color.parseColor("#44BB44"));
        }
    }

    /**
     * Finds the IntrusionEvent with the highest severity level from the list.
     * Priority order: HIGH > MEDIUM > LOW
     *
     * OOP: Polymorphism - the severity comparison leverages the getSeverityColor()
     * and getSeverityLabel() methods which behave differently per severity value.
     *
     * @param alerts List of IntrusionEvent objects to search
     * @return The IntrusionEvent with the highest severity, or null if list is empty
     */
    // OOP: Polymorphism - behaviour varies based on severity value
    private IntrusionEvent findHighestSeverityEvent(List<IntrusionEvent> alerts) {
        IntrusionEvent highest = null;
        int highestPriority = -1;

        for (IntrusionEvent event : alerts) {
            int priority = getSeverityPriority(event.getSeverity());
            if (priority > highestPriority) {
                highestPriority = priority;
                highest = event;
            }
        }
        return highest;
    }

    /**
     * Converts a severity string to a numeric priority for comparison.
     * Higher number = higher priority/danger.
     *
     * @param severity The severity string ("LOW", "MEDIUM", "HIGH")
     * @return Numeric priority (0 for LOW, 1 for MEDIUM, 2 for HIGH)
     */
    private int getSeverityPriority(String severity) {
        if (severity == null) return -1;
        switch (severity.toUpperCase()) {
            case "HIGH":
                return 2;
            case "MEDIUM":
                return 1;
            case "LOW":
                return 0;
            default:
                return -1;
        }
    }

    /**
     * Shows or hides the loading overlay.
     *
     * @param show true to show loading, false to hide
     */
    private void showLoading(boolean show) {
        if (progressOverlay != null) {
            progressOverlay.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }
}
