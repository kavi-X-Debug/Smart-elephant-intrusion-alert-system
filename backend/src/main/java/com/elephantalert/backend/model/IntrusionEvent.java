// FILE: backend/src/main/java/com/elephantalert/backend/model/IntrusionEvent.java
// Smart Elephant Intrusion Alert and Prediction System
// IntrusionEvent — Data model matching the Android app's IntrusionEvent class.

package com.elephantalert.backend.model;

/**
 * IntrusionEvent represents a single elephant intrusion event detected by the
 * geophone sensor network. This model matches the Android app's IntrusionEvent
 * class field-for-field to ensure seamless JSON serialization/deserialization.
 *
 * Fields match the Firestore document structure in the 'intrusion_events' collection.
 */
public class IntrusionEvent {

    /** Unique identifier for this intrusion event */
    private String id;

    /** The monitoring zone where the elephant was detected (Zone-A to Zone-F) */
    private String zone;

    /** Severity level of the intrusion: "LOW", "MEDIUM", or "HIGH" */
    private String severity;

    /** Geophone amplitude reading from the seismic sensor (0.0 to 10.0) */
    private double amplitude;

    /** Timestamp of when the intrusion was detected, in ISO 8601 format */
    private String timestamp;

    /** Whether this event was flagged as a false alarm by the filtering system */
    private boolean falseAlarm;

    /** The outcome or current status of this intrusion event */
    private String outcome;

    // Default constructor required for Firestore deserialization
    public IntrusionEvent() {
    }

    public IntrusionEvent(String id, String zone, String severity, double amplitude,
                          String timestamp, boolean falseAlarm, String outcome) {
        this.id = id;
        this.zone = zone;
        this.severity = severity;
        this.amplitude = amplitude;
        this.timestamp = timestamp;
        this.falseAlarm = falseAlarm;
        this.outcome = outcome;
    }

    // Getters and Setters

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public double getAmplitude() { return amplitude; }
    public void setAmplitude(double amplitude) { this.amplitude = amplitude; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public boolean isFalseAlarm() { return falseAlarm; }
    public void setFalseAlarm(boolean falseAlarm) { this.falseAlarm = falseAlarm; }

    public String getOutcome() { return outcome; }
    public void setOutcome(String outcome) { this.outcome = outcome; }

    @Override
    public String toString() {
        return "IntrusionEvent{id='" + id + "', zone='" + zone +
                "', severity='" + severity + "', amplitude=" + amplitude +
                ", falseAlarm=" + falseAlarm + "}";
    }
}
