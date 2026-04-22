// FILE: app/src/main/java/com/elephantalert/app/AlertListActivity.java
// Smart Elephant Intrusion Alert and Prediction System
// AlertListActivity — Full intrusion event history with severity filtering
// and pull-to-refresh functionality.

package com.elephantalert.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * AlertListActivity displays the complete history of all intrusion events
 * detected by the geophone sensor network. Unlike the Dashboard which shows
 * only active alerts, this screen includes all events: active, resolved,
 * and false alarms.
 *
 * Features:
 * - Full event history displayed in a RecyclerView
 * - Spinner dropdown filter: All / HIGH / MEDIUM / LOW severity
 * - SwipeRefreshLayout for pull-to-refresh gesture
 * - False alarm badge visible on events flagged by the backend
 * - Bottom navigation for switching between screens
 * - Event count display showing total and filtered results
 *
 * OOP: Inheritance - extends BaseActivity for shared behaviour
 */
// OOP: Inheritance - extends BaseActivity for shared behaviour
public class AlertListActivity extends BaseActivity {

    // ========================================================================
    // UI COMPONENTS
    // ========================================================================

    // Severity filter dropdown — allows filtering by ALL/HIGH/MEDIUM/LOW
    private Spinner spinnerFilter;

    // Pull-to-refresh wrapper for the RecyclerView
    private SwipeRefreshLayout swipeRefreshLayout;

    // RecyclerView for displaying the event history list
    private RecyclerView recyclerEvents;
    private AlertAdapter alertAdapter;

    // Event count display — shows "X events" or "X of Y events"
    private TextView tvEventCount;

    // Empty state message — shown when no events match the filter
    private TextView tvEmptyState;

    // Bottom navigation bar
    private BottomNavigationView bottomNavigation;

    // ========================================================================
    // DATA
    // ========================================================================

    /** Complete list of all events fetched from the backend */
    private List<IntrusionEvent> allEventsList;

    /** Filtered list currently displayed in the RecyclerView */
    private List<IntrusionEvent> filteredEventsList;

    /** Currently selected severity filter value */
    private String currentFilter = "All";

    // ========================================================================
    // LIFECYCLE METHODS
    // ========================================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alert_list);

        // Verify farmer is logged in
        if (!isUserLoggedIn()) {
            performLogout();
            return;
        }

        // Initialize UI components
        initializeViews();

        // Set up toolbar with back arrow
        setupToolbar(R.id.toolbar_alert_list, "Alert History", true);

        // Set up RecyclerView
        setupRecyclerView();

        // Set up severity filter spinner
        setupFilterSpinner();

        // Set up pull-to-refresh
        setupSwipeRefresh();

        // Set up bottom navigation
        setupBottomNavigation();

        // Refresh Firebase token
        refreshFirebaseToken();

        // Load event data from backend
        fetchAllEvents();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Update bottom navigation selected state when returning to this screen
        bottomNavigation.setSelectedItemId(R.id.nav_alerts);
    }

    // ========================================================================
    // INITIALIZATION METHODS
    // ========================================================================

    /**
     * Initializes all UI component references from activity_alert_list.xml.
     */
    private void initializeViews() {
        spinnerFilter = findViewById(R.id.spinner_filter);
        swipeRefreshLayout = findViewById(R.id.swipe_refresh);
        recyclerEvents = findViewById(R.id.recycler_events);
        tvEventCount = findViewById(R.id.tv_event_count);
        tvEmptyState = findViewById(R.id.tv_empty_state_history);
        bottomNavigation = findViewById(R.id.bottom_navigation_alerts);
    }

    /**
     * Sets up the RecyclerView with a LinearLayoutManager and empty AlertAdapter.
     */
    private void setupRecyclerView() {
        allEventsList = new ArrayList<>();
        filteredEventsList = new ArrayList<>();
        alertAdapter = new AlertAdapter(filteredEventsList, this);
        recyclerEvents.setLayoutManager(new LinearLayoutManager(this));
        recyclerEvents.setAdapter(alertAdapter);
        recyclerEvents.setHasFixedSize(true);
    }

    /**
     * Sets up the severity filter Spinner with options:
     * - All: shows all events regardless of severity
     * - HIGH: shows only HIGH severity events (red — immediate danger)
     * - MEDIUM: shows only MEDIUM severity events (orange — approaching)
     * - LOW: shows only LOW severity events (green — distant movement)
     *
     * When the farmer selects a filter, the displayed list is updated
     * to show only matching events.
     */
    private void setupFilterSpinner() {
        // Define filter options
        String[] filterOptions = {"All", "HIGH", "MEDIUM", "LOW"};

        // Create adapter for the Spinner using a custom dark-themed layout
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                filterOptions
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilter.setAdapter(spinnerAdapter);

        // Set listener for filter selection changes
        spinnerFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentFilter = filterOptions[position];
                applyFilter();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing — keep current filter
            }
        });
    }

    /**
     * Sets up the SwipeRefreshLayout for pull-to-refresh gesture.
     * When the farmer swipes down on the list, fresh data is fetched
     * from the Spring Boot backend.
     *
     * The refresh indicator uses the app's green color scheme.
     */
    private void setupSwipeRefresh() {
        // Set refresh indicator colors — green to match app theme
        swipeRefreshLayout.setColorSchemeColors(
                getResources().getColor(android.R.color.holo_green_dark, getTheme()),
                getResources().getColor(android.R.color.holo_green_light, getTheme()),
                getResources().getColor(android.R.color.holo_orange_dark, getTheme())
        );

        // Set dark background for the refresh indicator
        swipeRefreshLayout.setProgressBackgroundColorSchemeColor(0xFF0F2040);

        // Set the refresh listener
        swipeRefreshLayout.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                fetchAllEvents();
            }
        });
    }

    /**
     * Sets up bottom navigation with Alerts tab selected.
     */
    private void setupBottomNavigation() {
        bottomNavigation.setSelectedItemId(R.id.nav_alerts);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_dashboard) {
                // Navigate to Dashboard
                Intent dashIntent = new Intent(AlertListActivity.this, DashboardActivity.class);
                dashIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(dashIntent);
                finish();
                return true;
            } else if (itemId == R.id.nav_alerts) {
                // Already on Alerts — do nothing
                return true;
            } else if (itemId == R.id.nav_profile) {
                // Navigate to Profile
                startActivity(new Intent(AlertListActivity.this, ProfileActivity.class));
                return true;
            }
            return false;
        });
    }

    // ========================================================================
    // DATA FETCHING
    // ========================================================================

    /**
     * Fetches the complete event history from the Spring Boot backend.
     * Uses the GET /api/events endpoint via Retrofit.
     *
     * On success:
     * - Updates the allEventsList with the full event data
     * - Applies the current severity filter
     * - Updates the event count display
     * - Stops the SwipeRefreshLayout loading indicator
     *
     * On failure:
     * - Shows an error Toast message
     * - Stops the loading indicator
     */
    private void fetchAllEvents() {
        String token = getStoredToken();
        if (token.isEmpty()) {
            Toast.makeText(this, "Authentication required. Please log in again.",
                    Toast.LENGTH_LONG).show();
            performLogout();
            return;
        }

        // Show loading state if not already refreshing via swipe
        if (!swipeRefreshLayout.isRefreshing()) {
            swipeRefreshLayout.setRefreshing(true);
        }

        // Make the API call to fetch all events
        ApiClient.getApiService()
                .getAllEvents(ApiClient.getBearerToken(token))
                .enqueue(new Callback<List<IntrusionEvent>>() {
                    @Override
                    public void onResponse(Call<List<IntrusionEvent>> call,
                                           Response<List<IntrusionEvent>> response) {
                        // Stop the loading indicator
                        swipeRefreshLayout.setRefreshing(false);

                        if (response.isSuccessful() && response.body() != null) {
                            // Update the complete events list
                            allEventsList.clear();
                            allEventsList.addAll(response.body());

                            // Apply the current filter and update the display
                            applyFilter();

                            Toast.makeText(AlertListActivity.this,
                                    "Loaded " + allEventsList.size() + " events",
                                    Toast.LENGTH_SHORT).show();
                        } else if (response.code() == 401 || response.code() == 403) {
                            // Token expired — refresh and notify
                            refreshFirebaseToken();
                            Toast.makeText(AlertListActivity.this,
                                    "Refreshing authentication...",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(AlertListActivity.this,
                                    "Failed to load events. Error: " + response.code(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<IntrusionEvent>> call, Throwable t) {
                        swipeRefreshLayout.setRefreshing(false);
                        Toast.makeText(AlertListActivity.this,
                                "Network error: " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ========================================================================
    // FILTERING
    // ========================================================================

    /**
     * Applies the current severity filter to the complete events list.
     * Creates a filtered list containing only events matching the selected
     * severity level, then updates the RecyclerView adapter.
     *
     * Filter options:
     * - "All"    → shows all events
     * - "HIGH"   → shows only HIGH severity events
     * - "MEDIUM" → shows only MEDIUM severity events
     * - "LOW"    → shows only LOW severity events
     *
     * OOP: Polymorphism — each IntrusionEvent's getSeverity() is compared
     * against the filter, and the display uses polymorphic getSeverityColor()
     * and getSeverityLabel() methods for styling.
     */
    // OOP: Polymorphism - behaviour varies based on severity value
    private void applyFilter() {
        filteredEventsList.clear();

        if ("All".equals(currentFilter)) {
            // No filter — show all events
            filteredEventsList.addAll(allEventsList);
        } else {
            // Filter by severity level
            for (IntrusionEvent event : allEventsList) {
                if (currentFilter.equalsIgnoreCase(event.getSeverity())) {
                    filteredEventsList.add(event);
                }
            }
        }

        // Update the adapter with filtered data
        alertAdapter.updateList(filteredEventsList);

        // Update the event count display
        updateEventCount();

        // Show/hide empty state
        if (filteredEventsList.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            recyclerEvents.setVisibility(View.GONE);

            if ("All".equals(currentFilter)) {
                tvEmptyState.setText("📭 No intrusion events recorded yet.\n\n" +
                        "Events will appear here as the\ngeophone sensors detect movement.");
            } else {
                tvEmptyState.setText("🔍 No " + currentFilter + " severity events found.\n\n" +
                        "Try selecting a different filter.");
            }
        } else {
            tvEmptyState.setVisibility(View.GONE);
            recyclerEvents.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Updates the event count display text.
     * Shows "X events" when no filter is applied, or
     * "X of Y events (FILTER)" when a filter is active.
     */
    private void updateEventCount() {
        if ("All".equals(currentFilter)) {
            tvEventCount.setText(filteredEventsList.size() + " events");
        } else {
            tvEventCount.setText(filteredEventsList.size() + " of " +
                    allEventsList.size() + " events (" + currentFilter + ")");
        }
    }
}
