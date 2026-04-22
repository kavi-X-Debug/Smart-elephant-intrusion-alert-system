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
     * The system monitors 6 zones around the farming area:
     * Zone-A, Zone-B, Zone-C, Zone-D, Zone-E, Zone-F
     * Each zone has independent geophone sensor coverage.
     *
     * Endpoint: GET /api/events/{zone}
     * Authorization: Bearer <firebase_id_token>
     *
     * @param authToken Firebase ID token in "Bearer <token>" format
     * @param zone      The zone identifier (e.g., "Zone-A", "Zone-B")
     * @return Call wrapping a List of IntrusionEvent objects for the specified zone
     */
    @GET("events/{zone}")
    Call<List<IntrusionEvent>> getEventsByZone(
            @Header("Authorization") String authToken,
            @Path("zone") String zone
    );
}
