// FILE: app/src/main/java/com/elephantalert/app/AlertRepository.java
// Smart Elephant Intrusion Alert and Prediction System
// AlertRepository — Abstract interface defining data access operations
// for intrusion events. Implementation details are hidden behind this interface.

package com.elephantalert.app;

import java.util.List;

/**
 * AlertRepository defines the contract for accessing intrusion event data.
 * Any class implementing this interface must provide concrete implementations
 * for fetching active alerts, fetching all events, and fetching events by zone.
 *
 * This interface demonstrates OOP Abstraction — the DashboardActivity and
 * AlertListActivity interact with this interface without knowing HOW the data
 * is actually fetched (whether from a REST API, local database, or mock data).
 * The implementation details are hidden behind this abstraction layer.
 *
 * OOP: Abstraction - implementation hidden behind interface
 */
// OOP: Abstraction - implementation hidden behind interface
public interface AlertRepository {

    /**
     * Callback interface for asynchronous data operations.
     * Since network requests are asynchronous, this callback pattern
     * allows the caller to receive results when the operation completes.
     *
     * @param <T> The type of data returned on success
     */
    interface DataCallback<T> {
        /**
         * Called when the data operation completes successfully.
         *
         * @param data The result data from the operation
         */
        void onSuccess(T data);

        /**
         * Called when the data operation fails.
         *
         * @param errorMessage A human-readable error message describing the failure
         */
        void onError(String errorMessage);
    }

    /**
     * Fetches all currently active (non-false-alarm, recent) intrusion alerts.
     * Active alerts are displayed on the Dashboard screen in real-time.
     *
     * @param token    The Firebase ID token for API authorization
     * @param callback Callback to receive the list of active alerts or an error
     */
    // OOP: Abstraction - callers don't know how alerts are fetched
    void getActiveAlerts(String token, DataCallback<List<IntrusionEvent>> callback);

    /**
     * Fetches the complete history of all intrusion events.
     * Used by the Alert History screen to display all past events.
     *
     * @param token    The Firebase ID token for API authorization
     * @param callback Callback to receive the list of all events or an error
     */
    // OOP: Abstraction - callers don't know how events are retrieved
    void getAllEvents(String token, DataCallback<List<IntrusionEvent>> callback);

    /**
     * Fetches intrusion events filtered by a specific monitoring zone.
     * Allows viewing events from a single zone (Zone-A to Zone-F).
     *
     * @param token    The Firebase ID token for API authorization
     * @param zone     The zone identifier (e.g., "Zone-A")
     * @param callback Callback to receive the zone-filtered events or an error
     */
    // OOP: Abstraction - callers don't know the filtering mechanism
    void getEventsByZone(String token, String zone, DataCallback<List<IntrusionEvent>> callback);
}
