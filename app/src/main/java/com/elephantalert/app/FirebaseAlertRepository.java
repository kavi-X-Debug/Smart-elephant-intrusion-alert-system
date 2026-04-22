// FILE: app/src/main/java/com/elephantalert/app/FirebaseAlertRepository.java
// Smart Elephant Intrusion Alert and Prediction System
// FirebaseAlertRepository — Concrete implementation of AlertRepository interface.
// Fetches intrusion event data from the Spring Boot backend via Retrofit HTTP calls.

package com.elephantalert.app;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * FirebaseAlertRepository is the concrete implementation of the AlertRepository interface.
 * It uses Retrofit to make HTTP requests to the Spring Boot backend REST API
 * and returns the results through the DataCallback interface.
 *
 * This class demonstrates OOP Abstraction — it implements the AlertRepository interface,
 * hiding all HTTP networking details (Retrofit, API endpoints, response parsing)
 * from the calling code. Activities interact only with the AlertRepository interface,
 * not with this implementation directly.
 *
 * If the data source changes in the future (e.g., switching from REST API to
 * Firebase Firestore direct access, or local Room database), only this class
 * needs to change — the Activities remain unaffected.
 *
 * OOP: Abstraction - implementation hidden behind interface
 */
// OOP: Abstraction - implementation hidden behind interface
public class FirebaseAlertRepository implements AlertRepository {

    // Singleton instance — only one repository is needed throughout the app
    private static FirebaseAlertRepository instance;

    // Reference to the Retrofit ApiService for making HTTP calls
    private final ApiService apiService;

    /**
     * Private constructor — enforces Singleton pattern.
     * Initializes the Retrofit ApiService reference from ApiClient.
     *
     * OOP: Encapsulation - constructor is private, instance accessed via getInstance()
     */
    // OOP: Encapsulation - private constructor controls instantiation
    private FirebaseAlertRepository() {
        this.apiService = ApiClient.getApiService();
    }

    /**
     * Returns the Singleton instance of FirebaseAlertRepository.
     * Creates the instance on first call (lazy initialization).
     *
     * @return The single FirebaseAlertRepository instance
     */
    public static synchronized FirebaseAlertRepository getInstance() {
        if (instance == null) {
            instance = new FirebaseAlertRepository();
        }
        return instance;
    }

    /**
     * Fetches all currently active (non-false-alarm, recent) intrusion alerts
     * from the Spring Boot backend via GET /api/alerts/active.
     *
     * The response is a list of IntrusionEvent objects that are:
     * - Not flagged as false alarms by the backend filtering system
     * - Detected recently within the monitoring window
     *
     * OOP: Abstraction - the caller (DashboardActivity) doesn't know that
     * Retrofit is used internally. It only knows about the AlertRepository interface.
     *
     * @param token    The Firebase ID token for API authorization
     * @param callback Callback to receive the list of active alerts or an error
     */
    // OOP: Abstraction - implementation hidden behind interface
    @Override
    public void getActiveAlerts(String token, DataCallback<List<IntrusionEvent>> callback) {
        String bearerToken = ApiClient.getBearerToken(token);

        apiService.getActiveAlerts(bearerToken).enqueue(new Callback<List<IntrusionEvent>>() {
            @Override
            public void onResponse(Call<List<IntrusionEvent>> call,
                                   Response<List<IntrusionEvent>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    // Success — return the list of active alerts
                    callback.onSuccess(response.body());
                } else if (response.code() == 401 || response.code() == 403) {
                    // Authentication error — token expired or invalid
                    callback.onError("Authentication failed. Please log in again.");
                } else {
                    // Other server error
                    callback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<IntrusionEvent>> call, Throwable t) {
                // Network failure — device may be offline or backend is unreachable
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    /**
     * Fetches the complete history of all intrusion events from the Spring Boot
     * backend via GET /api/events.
     *
     * This includes all events: active alerts, resolved events, and false alarms.
     * The AlertListActivity applies client-side severity filtering after receiving
     * this complete list.
     *
     * OOP: Abstraction - the caller (AlertListActivity) doesn't know about
     * Retrofit, HTTP methods, or JSON parsing. It only calls getAllEvents().
     *
     * @param token    The Firebase ID token for API authorization
     * @param callback Callback to receive the list of all events or an error
     */
    // OOP: Abstraction - implementation hidden behind interface
    @Override
    public void getAllEvents(String token, DataCallback<List<IntrusionEvent>> callback) {
        String bearerToken = ApiClient.getBearerToken(token);

        apiService.getAllEvents(bearerToken).enqueue(new Callback<List<IntrusionEvent>>() {
            @Override
            public void onResponse(Call<List<IntrusionEvent>> call,
                                   Response<List<IntrusionEvent>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    // Success — return the complete event history
                    callback.onSuccess(response.body());
                } else if (response.code() == 401 || response.code() == 403) {
                    callback.onError("Authentication failed. Please log in again.");
                } else {
                    callback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<IntrusionEvent>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    /**
     * Fetches intrusion events filtered by a specific monitoring zone from the
     * Spring Boot backend via GET /api/events/{zone}.
     *
     * The system monitors 6 zones: Zone-A through Zone-F, each with
     * independent geophone sensor coverage. This method returns events
     * from only the specified zone.
     *
     * OOP: Abstraction - the caller doesn't know how zone filtering is
     * implemented (it could be server-side SQL, Firestore query, or
     * client-side filtering — the interface hides this decision).
     *
     * @param token    The Firebase ID token for API authorization
     * @param zone     The zone identifier (e.g., "Zone-A", "Zone-B")
     * @param callback Callback to receive the zone-filtered events or an error
     */
    // OOP: Abstraction - implementation hidden behind interface
    @Override
    public void getEventsByZone(String token, String zone,
                                DataCallback<List<IntrusionEvent>> callback) {
        String bearerToken = ApiClient.getBearerToken(token);

        apiService.getEventsByZone(bearerToken, zone).enqueue(new Callback<List<IntrusionEvent>>() {
            @Override
            public void onResponse(Call<List<IntrusionEvent>> call,
                                   Response<List<IntrusionEvent>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    // Success — return the zone-filtered events
                    callback.onSuccess(response.body());
                } else if (response.code() == 401 || response.code() == 403) {
                    callback.onError("Authentication failed. Please log in again.");
                } else {
                    callback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<IntrusionEvent>> call, Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }
}
