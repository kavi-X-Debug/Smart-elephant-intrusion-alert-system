// FILE: backend/src/main/java/com/elephantalert/backend/service/FirestoreService.java
// Smart Elephant Intrusion Alert and Prediction System
// FirestoreService — Reads intrusion event data from the Firestore database.

package com.elephantalert.backend.service;

import com.elephantalert.backend.model.IntrusionEvent;
import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * FirestoreService handles all database operations for intrusion events.
 * It reads from the 'intrusion_events' Firestore collection and returns
 * Java objects that are serialized to JSON by the REST controller.
 */
@Service
public class FirestoreService {

    private static final Logger logger = LoggerFactory.getLogger(FirestoreService.class);

    // Firestore collection name — must match what you created in Firebase Console
    private static final String COLLECTION_NAME = "intrusion_events";

    private final Firestore firestore;

    /**
     * Constructor injection — Spring injects the Firestore bean created in FirebaseConfig.
     */
    public FirestoreService(Firestore firestore) {
        this.firestore = firestore;
    }

    /**
     * Fetches all intrusion events from Firestore.
     * Used by GET /api/events endpoint.
     *
     * @return List of all IntrusionEvent documents
     */
    public List<IntrusionEvent> getAllEvents() {
        logger.debug("Fetching all intrusion events from Firestore");
        try {
            ApiFuture<QuerySnapshot> future = firestore.collection(COLLECTION_NAME).get();
            List<QueryDocumentSnapshot> documents = future.get().getDocuments();

            List<IntrusionEvent> events = new ArrayList<>();
            for (QueryDocumentSnapshot document : documents) {
                IntrusionEvent event = documentToEvent(document);
                events.add(event);
            }

            logger.info("Fetched {} intrusion events from Firestore", events.size());
            return events;

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching all events from Firestore: {}", e.getMessage());
            throw new RuntimeException("Failed to fetch events from Firestore", e);
        }
    }

    /**
     * Fetches active (non-false-alarm) intrusion events from Firestore.
     * Used by GET /api/alerts/active endpoint.
     *
     * Active alerts are events where falseAlarm == false.
     *
     * @return List of active IntrusionEvent documents
     */
    public List<IntrusionEvent> getActiveAlerts() {
        logger.debug("Fetching active alerts from Firestore (falseAlarm == false)");
        try {
            ApiFuture<QuerySnapshot> future = firestore.collection(COLLECTION_NAME)
                    .whereEqualTo("falseAlarm", false)
                    .get();
            List<QueryDocumentSnapshot> documents = future.get().getDocuments();

            List<IntrusionEvent> events = new ArrayList<>();
            for (QueryDocumentSnapshot document : documents) {
                IntrusionEvent event = documentToEvent(document);
                events.add(event);
            }

            logger.info("Fetched {} active alerts from Firestore", events.size());
            return events;

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching active alerts from Firestore: {}", e.getMessage());
            throw new RuntimeException("Failed to fetch active alerts from Firestore", e);
        }
    }

    /**
     * Fetches intrusion events filtered by a specific monitoring zone.
     * Used by GET /api/events/{zone} endpoint.
     *
     * @param zone The zone identifier (e.g., "Zone-A", "Zone-B")
     * @return List of IntrusionEvent documents for the specified zone
     */
    public List<IntrusionEvent> getEventsByZone(String zone) {
        logger.debug("Fetching events for zone: {}", zone);
        try {
            ApiFuture<QuerySnapshot> future = firestore.collection(COLLECTION_NAME)
                    .whereEqualTo("zone", zone)
                    .get();
            List<QueryDocumentSnapshot> documents = future.get().getDocuments();

            List<IntrusionEvent> events = new ArrayList<>();
            for (QueryDocumentSnapshot document : documents) {
                IntrusionEvent event = documentToEvent(document);
                events.add(event);
            }

            logger.info("Fetched {} events for zone {}", events.size(), zone);
            return events;

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching events for zone {}: {}", zone, e.getMessage());
            throw new RuntimeException("Failed to fetch events for zone " + zone, e);
        }
    }

    /**
     * Converts a Firestore document snapshot into an IntrusionEvent object.
     * Handles potential null values gracefully.
     *
     * @param document The Firestore document snapshot
     * @return An IntrusionEvent object populated from the document fields
     */
    private IntrusionEvent documentToEvent(QueryDocumentSnapshot document) {
        IntrusionEvent event = new IntrusionEvent();

        // Use the Firestore document ID as fallback if 'id' field is missing
        event.setId(document.contains("id") ?
                document.getString("id") : document.getId());

        event.setZone(document.getString("zone"));
        event.setSeverity(document.getString("severity"));
        event.setTimestamp(document.getString("timestamp"));
        event.setOutcome(document.getString("outcome"));

        // Handle amplitude — could be stored as Long or Double in Firestore
        if (document.contains("amplitude")) {
            Object ampValue = document.get("amplitude");
            if (ampValue instanceof Number) {
                event.setAmplitude(((Number) ampValue).doubleValue());
            }
        }

        // Handle falseAlarm boolean field
        if (document.contains("falseAlarm")) {
            Boolean falseAlarm = document.getBoolean("falseAlarm");
            event.setFalseAlarm(falseAlarm != null ? falseAlarm : false);
        }

        return event;
    }
}
