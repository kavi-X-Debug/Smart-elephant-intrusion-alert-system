// FILE: app/src/main/java/com/elephantalert/app/ApiService.java
// Smart Elephant Intrusion Alert and Prediction System
// ApiService — Retrofit interface defining all REST API endpoints
// for communicating with the Spring Boot backend.

package com.elephantalert.app;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * ApiService is a Retrofit interface that defines all REST API endpoints
 * used by the Android app to communicate with the Spring Boot backend.
 *
 * Each method maps to a specific backend endpoint and returns a Retrofit Call
 * object that can be executed asynchronously using enqueue(). All endpoints
 * require a Firebase ID token in the Authorization header for security.
 *
 * The Spring Boot backend processes geophone sensor data, applies false alarm
 * filtering (amplitude threshold, burst filtering, pattern matching), and
 * serves the processed intrusion events through these endpoints.
 *
 * OOP: Abstraction - this interface defines WHAT the API does without
 * specifying HOW it communicates. Retrofit generates the implementation
 * at runtime, hiding all HTTP networking details.
 */
// OOP: Abstraction - interface defines API contract without implementation details
public interface ApiService {

    /**
     * Fetches all currently active (non-false-alarm, recent) intrusion alerts.
     * Used by DashboardActivity to display real-time alerts to farmers.
     *
     * Active alerts are events that:
     * - Are NOT flagged as false alarms by the backend filtering system
     * - Were detected recently (within the monitoring window)
     *
     * Endpoint: GET /api/alerts/active
     * Authorization: Bearer <firebase_id_token>
     *
     * @param authToken Firebase ID token in "Bearer <token>" format
     * @return Call wrapping a List of active IntrusionEvent objects
     */
    @GET("alerts/active")
    Call<List<IntrusionEvent>> getActiveAlerts(
            @Header("Authorization") String authToken
    );

    /**
     * Fetches the complete history of all intrusion events.
     * Used by AlertListActivity to show the full event log with filtering.
     *
     * This includes all events: active alerts, resolved events, and
     * false alarms. The Android app applies client-side severity filtering
     * using the Spinner dropdown (All / HIGH / MEDIUM / LOW).
     *
     * Endpoint: GET /api/events
     * Authorization: Bearer <firebase_id_token>
     *
     * @param authToken Firebase ID token in "Bearer <token>" format
     * @return Call wrapping a List of all IntrusionEvent objects
     */
    @GET("events")
    Call<List<IntrusionEvent>> getAllEvents(
            @Header("Authorization") String authToken
    );

    /**
     * Fetches intrusion events filtered by a specific monitoring zone.
     * Allows farmers to view events only from their nearby zone.
     *
     * The system monitors 14 zones around the farming area:
     * Zone-1 through Zone-14, each with independent geophone sensor coverage.
     *
     * Endpoint: GET /api/events/{zone}
     * Authorization: Bearer <firebase_id_token>
     *
     * @param authToken Firebase ID token in "Bearer <token>" format
     * @param zone      The zone identifier (e.g., "Zone-1", "Zone-2")
     * @return Call wrapping a List of IntrusionEvent objects for the specified zone
     */
    @GET("events/{zone}")
    Call<List<IntrusionEvent>> getEventsByZone(
            @Header("Authorization") String authToken,
            @Path("zone") String zone
    );

    /**
     * Fetches intrusion events for a specific zone within a given time window.
     * Used by HeatmapActivity's HISTORY mode to show past activity in 1-hour frames.
     *
     * The HeatmapActivity calls this endpoint for all 14 zones in parallel
     * when the farmer navigates through historical time windows.
     *
     * Endpoint: GET /api/events/history?zone={zone}&from={from}&to={to}
     * Authorization: Bearer <firebase_id_token>
     *
     * OOP: Abstraction - time window query parameters abstract the filtering logic
     *
     * @param authToken Firebase ID token in "Bearer <token>" format
     * @param zone      The zone identifier (e.g., "Zone-1")
     * @param from      ISO 8601 start timestamp (e.g., "2024-04-20T14:00:00")
     * @param to        ISO 8601 end timestamp (e.g., "2024-04-20T15:00:00")
     * @return Call wrapping a List of IntrusionEvent objects in that time window
     */
    // OOP: Abstraction - time window filtering is abstracted behind query parameters
    @GET("events/history")
    Call<List<IntrusionEvent>> getZoneHistory(
            @Header("Authorization") String authToken,
            @Query("zone") String zone,
            @Query("from") String from,
            @Query("to") String to
    );
}
