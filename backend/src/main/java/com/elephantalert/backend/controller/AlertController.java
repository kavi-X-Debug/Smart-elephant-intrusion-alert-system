// FILE: backend/src/main/java/com/elephantalert/backend/controller/AlertController.java
// Smart Elephant Intrusion Alert and Prediction System
// AlertController — REST API endpoints matching the Android app's Retrofit ApiService.

package com.elephantalert.backend.controller;

import com.elephantalert.backend.model.IntrusionEvent;
import com.elephantalert.backend.service.FirestoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * AlertController exposes the REST API endpoints that the Android app
 * calls via Retrofit. Each endpoint matches the ApiService interface
 * defined in the Android app:
 *
 *   GET /api/alerts/active   → Active (non-false-alarm) alerts for Dashboard
 *   GET /api/events          → All intrusion events for Alert List screen
 *   GET /api/events/{zone}   → Zone-filtered events
 *
 * All endpoints accept an Authorization header with a Firebase ID token,
 * which is logged for debugging but not strictly verified in development mode.
 */
@RestController
@RequestMapping("/api")
public class AlertController {

    private static final Logger logger = LoggerFactory.getLogger(AlertController.class);

    private final FirestoreService firestoreService;

    /**
     * Constructor injection — Spring injects the FirestoreService bean.
     */
    public AlertController(FirestoreService firestoreService) {
        this.firestoreService = firestoreService;
    }

    /**
     * GET /api/alerts/active
     * Returns all active (non-false-alarm) intrusion alerts.
     * Used by the Android DashboardActivity to display real-time alerts.
     *
     * @param authToken Firebase ID token from the Authorization header
     * @return List of active IntrusionEvent objects as JSON
     */
    @GetMapping("/alerts/active")
    public ResponseEntity<List<IntrusionEvent>> getActiveAlerts(
            @RequestHeader(value = "Authorization", required = false) String authToken) {

        logger.debug("GET /api/alerts/active — Token present: {}", authToken != null);

        List<IntrusionEvent> activeAlerts = firestoreService.getActiveAlerts();
        logger.info("Returning {} active alerts", activeAlerts.size());

        return ResponseEntity.ok(activeAlerts);
    }

    /**
     * GET /api/events
     * Returns all intrusion events (including false alarms).
     * Used by the Android AlertListActivity to show the full event history.
     *
     * @param authToken Firebase ID token from the Authorization header
     * @return List of all IntrusionEvent objects as JSON
     */
    @GetMapping("/events")
    public ResponseEntity<List<IntrusionEvent>> getAllEvents(
            @RequestHeader(value = "Authorization", required = false) String authToken) {

        logger.debug("GET /api/events — Token present: {}", authToken != null);

        List<IntrusionEvent> allEvents = firestoreService.getAllEvents();
        logger.info("Returning {} total events", allEvents.size());

        return ResponseEntity.ok(allEvents);
    }

    /**
     * GET /api/events/{zone}
     * Returns intrusion events filtered by monitoring zone.
     * Allows farmers to view events only from their nearby zone.
     *
     * @param zone      The zone identifier (e.g., "Zone-A", "Zone-B")
     * @param authToken Firebase ID token from the Authorization header
     * @return List of IntrusionEvent objects for the specified zone as JSON
     */
    @GetMapping("/events/{zone}")
    public ResponseEntity<List<IntrusionEvent>> getEventsByZone(
            @PathVariable String zone,
            @RequestHeader(value = "Authorization", required = false) String authToken) {

        logger.debug("GET /api/events/{} — Token present: {}", zone, authToken != null);

        List<IntrusionEvent> zoneEvents = firestoreService.getEventsByZone(zone);
        logger.info("Returning {} events for zone {}", zoneEvents.size(), zone);

        return ResponseEntity.ok(zoneEvents);
    }
}
