// FILE: app/src/main/java/com/elephantalert/app/ElephantLocation.java
// Smart Elephant Intrusion Alert and Prediction System
// ElephantLocation — Firestore model representing an active elephant detection on the farm boundary.

package com.elephantalert.app;

/**
 * ElephantLocation represents an active elephant detection event read from
 * the Firestore "elephant_locations" collection via real-time snapshot listeners.
 *
 * Each document maps to one sensor detection with GPS coordinates,
 * boundary position info, and detection confidence.
 *
 * OOP: Encapsulation — all fields are private, accessed via getters/setters.
 */
// OOP: Encapsulation - private fields with controlled access
public class ElephantLocation {

    // OOP: Encapsulation - private fields accessed via getters/setters
    private String sensorId;            // e.g. "S7"
    private String zone;                // e.g. "Zone-7"
    private String severity;            // LOW / MEDIUM / HIGH
    private double amplitude;           // geophone reading
    private double latitude;            // GPS lat of sensor
    private double longitude;           // GPS lng of sensor
    private String boundaryPosition;    // TOP / BOTTOM / LEFT / RIGHT
    private double boundaryOffset;      // 0.0–1.0 position along boundary side
    private boolean isActive;           // true = currently active detection
    private boolean falseAlarm;         // true = flagged as false alarm
    private String outcome;             // e.g. "Under observation"
    private int elephantCount;          // estimated number of elephants
    private double detectionConfidence; // 0.0–1.0 confidence score
    private String timestamp;           // ISO 8601 or Firestore timestamp string
    private String documentId;          // Firestore document ID for updates

    /** Default constructor required by Firestore for deserialization */
    public ElephantLocation() {
        // Required empty constructor for Firestore
    }

    /**
     * Full parameterized constructor.
     * OOP: Encapsulation — controlled object creation with all fields
     */
    public ElephantLocation(String sensorId, String zone, String severity, double amplitude,
                            double latitude, double longitude, String boundaryPosition,
                            double boundaryOffset, boolean isActive, boolean falseAlarm,
                            String outcome, int elephantCount, double detectionConfidence,
                            String timestamp) {
        this.sensorId = sensorId;
        this.zone = zone;
        this.severity = severity;
        this.amplitude = amplitude;
        this.latitude = latitude;
        this.longitude = longitude;
        this.boundaryPosition = boundaryPosition;
        this.boundaryOffset = boundaryOffset;
        this.isActive = isActive;
        this.falseAlarm = falseAlarm;
        this.outcome = outcome;
        this.elephantCount = elephantCount;
        this.detectionConfidence = detectionConfidence;
        this.timestamp = timestamp;
    }

    // ========================================================================
    // GETTERS AND SETTERS — OOP: Encapsulation
    // ========================================================================

    public String getSensorId() { return sensorId; }
    public void setSensorId(String sensorId) { this.sensorId = sensorId; }

    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public double getAmplitude() { return amplitude; }
    public void setAmplitude(double amplitude) { this.amplitude = amplitude; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getBoundaryPosition() { return boundaryPosition; }
    public void setBoundaryPosition(String boundaryPosition) { this.boundaryPosition = boundaryPosition; }

    public double getBoundaryOffset() { return boundaryOffset; }
    public void setBoundaryOffset(double boundaryOffset) { this.boundaryOffset = boundaryOffset; }

    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }

    public boolean isFalseAlarm() { return falseAlarm; }
    public void setFalseAlarm(boolean falseAlarm) { this.falseAlarm = falseAlarm; }

    public String getOutcome() { return outcome; }
    public void setOutcome(String outcome) { this.outcome = outcome; }

    public int getElephantCount() { return elephantCount; }
    public void setElephantCount(int elephantCount) { this.elephantCount = elephantCount; }

    public double getDetectionConfidence() { return detectionConfidence; }
    public void setDetectionConfidence(double detectionConfidence) { this.detectionConfidence = detectionConfidence; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }

    /**
     * Returns confidence as a percentage string for display.
     * OOP: Encapsulation — formatting logic contained within the model
     */
    public String getConfidencePercent() {
        return Math.round(detectionConfidence * 100) + "%";
    }

    /**
     * Returns a formatted timestamp for display.
     */
    public String getFormattedTimestamp() {
        if (timestamp == null) return "Unknown";
        String formatted = timestamp.replace("T", "  ");
        if (formatted.contains(".")) formatted = formatted.substring(0, formatted.indexOf("."));
        if (formatted.endsWith("Z")) formatted = formatted.substring(0, formatted.length() - 1);
        return formatted;
    }
}
