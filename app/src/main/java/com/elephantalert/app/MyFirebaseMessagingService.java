// FILE: app/src/main/java/com/elephantalert/app/MyFirebaseMessagingService.java
// Smart Elephant Intrusion Alert and Prediction System
// MyFirebaseMessagingService — Handles incoming FCM push notifications
// when the Spring Boot backend detects HIGH severity elephant intrusions.

package com.elephantalert.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/**
 * MyFirebaseMessagingService handles incoming Firebase Cloud Messaging (FCM)
 * push notifications sent by the Spring Boot backend when HIGH severity
 * elephant intrusion events are detected by the geophone sensor network.
 *
 * This service runs in the background and can receive notifications even when
 * the app is closed or the farmer's phone is locked. This is critical for
 * the safety of Sri Lankan farmers who need immediate alerts about approaching
 * elephants, especially during nighttime when intrusions are most common.
 *
 * The backend sends FCM notifications containing:
 * - Zone information (e.g., "Zone-A")
 * - Severity level (typically "HIGH" for push notifications)
 * - Amplitude reading from the geophone sensor
 * - Alert message describing the intrusion
 *
 * OOP: Inheritance - extends FirebaseMessagingService for FCM handling
 */
// OOP: Inheritance - extends FirebaseMessagingService for FCM handling
public class MyFirebaseMessagingService extends FirebaseMessagingService {

    // Log tag for debugging FCM-related operations
    private static final String TAG = "ElephantFCM";

    // Notification channel ID — must match the value in AndroidManifest.xml
    private static final String CHANNEL_ID = "elephant_alert_channel";

    // Notification channel name — visible to the farmer in system settings
    private static final String CHANNEL_NAME = "Elephant Intrusion Alerts";

    // Notification channel description — explains what this channel is for
    private static final String CHANNEL_DESCRIPTION =
            "Immediate alerts when elephants are detected near your farmland";

    // Counter for unique notification IDs — ensures each notification is distinct
    private static int notificationIdCounter = 0;

    // ========================================================================
    // FCM TOKEN MANAGEMENT
    // ========================================================================

    /**
     * Called when a new FCM registration token is generated.
     * This happens when:
     * 1. The app is installed for the first time
     * 2. The user clears app data
     * 3. The app is restored on a new device
     * 4. The previous token expires (rare)
     *
     * The new token should be sent to the Spring Boot backend so it can
     * target this specific device for push notifications.
     *
     * @param token The new FCM registration token for this device
     */
    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "New FCM token generated: " + token);

        // Save the FCM token to SharedPreferences for later use
        getSharedPreferences("ElephantAlertPrefs", MODE_PRIVATE)
                .edit()
                .putString("fcm_token", token)
                .apply();

        // In a production environment, this token would be sent to the
        // Spring Boot backend via a REST API call so the backend knows
        // which device to target for push notifications.
        // For this project, FCM topic subscription or manual token
        // registration in the backend handles notification targeting.
        Log.d(TAG, "FCM token saved to SharedPreferences");
    }

    // ========================================================================
    // MESSAGE HANDLING
    // ========================================================================

    /**
     * Called when an FCM message is received while the app is in the foreground.
     * For background/killed states, the system tray handles notification display
     * automatically using the notification payload.
     *
     * This method handles both:
     * 1. Data messages — custom key-value pairs from the backend
     * 2. Notification messages — title and body for system tray display
     *
     * When the Spring Boot backend detects a HIGH severity intrusion event,
     * it sends an FCM message to all registered farmer devices. This method
     * processes that message and displays a high-priority notification with
     * sound and vibration to alert the farmer immediately.
     *
     * @param remoteMessage The FCM message received from the backend
     */
    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        Log.d(TAG, "FCM message received from: " + remoteMessage.getFrom());

        // Extract notification title and body
        String title = "🐘 Elephant Alert!";
        String body = "An elephant intrusion has been detected near your farmland.";
        String zone = "";
        String severity = "HIGH";

        // ====================================================================
        // Handle notification payload (title + body)
        // Sent by the backend for system tray display
        // ====================================================================
        if (remoteMessage.getNotification() != null) {
            title = remoteMessage.getNotification().getTitle() != null ?
                    remoteMessage.getNotification().getTitle() : title;
            body = remoteMessage.getNotification().getBody() != null ?
                    remoteMessage.getNotification().getBody() : body;
            Log.d(TAG, "Notification payload - Title: " + title + ", Body: " + body);
        }

        // ====================================================================
        // Handle data payload (custom key-value pairs)
        // Contains zone, severity, amplitude from the backend
        // ====================================================================
        if (remoteMessage.getData().size() > 0) {
            Map<String, String> data = remoteMessage.getData();
            Log.d(TAG, "Data payload: " + data.toString());

            // Extract zone information
            if (data.containsKey("zone")) {
                zone = data.get("zone");
            }

            // Extract severity level
            if (data.containsKey("severity")) {
                severity = data.get("severity");
            }

            // Extract amplitude reading
            if (data.containsKey("amplitude")) {
                String amplitudeStr = data.get("amplitude");
                body = body + "\nAmplitude: " + amplitudeStr + " mV";
            }

            // Build a more informative notification body from data payload
            if (!zone.isEmpty()) {
                title = "🐘 Elephant Alert — " + zone;
                body = "⚠ " + severity + " severity intrusion detected in " + zone + "!\n" + body;
            }

            // Extract custom message if provided
            if (data.containsKey("message")) {
                body = data.get("message");
            }
        }

        // Create the notification channel (required for Android 8.0+)
        createNotificationChannel();

        // Display the notification to the farmer
        showNotification(title, body, severity);
    }

    // ========================================================================
    // NOTIFICATION DISPLAY
    // ========================================================================

    /**
     * Creates the notification channel for elephant intrusion alerts.
     * Notification channels are required on Android 8.0 (API 26) and above.
     *
     * The channel is configured with:
     * - HIGH importance — shows as a heads-up notification
     * - Vibration pattern — distinct pattern to alert the farmer
     * - LED light — green color matching the app theme
     * - Sound — default notification sound
     * - Lock screen visibility — PUBLIC so the farmer can see alerts immediately
     */
    private void createNotificationChannel() {
        // Notification channels are only needed on Android 8.0+ (API 26+)
        // Since our minSdk is 26, we always create the channel
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
        );

        // Configure channel properties
        channel.setDescription(CHANNEL_DESCRIPTION);
        channel.enableLights(true);
        channel.setLightColor(Color.parseColor("#4CAF50")); // Green LED
        channel.enableVibration(true);

        // Custom vibration pattern: wait 0ms, vibrate 500ms, wait 200ms,
        // vibrate 500ms, wait 200ms, vibrate 800ms — urgent triple pulse
        channel.setVibrationPattern(new long[]{0, 500, 200, 500, 200, 800});

        // Set notification sound
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .build();
        channel.setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                audioAttributes
        );

        // Show notifications on lock screen
        channel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);

        // Register the channel with the system
        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.createNotificationChannel(channel);
        }
    }

    /**
     * Builds and displays a high-priority notification for the elephant alert.
     *
     * The notification includes:
     * - Elephant emoji and zone name in the title
     * - Alert details in the body (severity, amplitude)
     * - Color-coded based on severity level (red/orange/green)
     * - Tap action opens the DashboardActivity
     * - Sound, vibration, and LED light
     * - Auto-cancel — dismissed when the farmer taps on it
     *
     * @param title    The notification title (e.g., "🐘 Elephant Alert — Zone-A")
     * @param body     The notification body with alert details
     * @param severity The severity level for color coding ("HIGH", "MEDIUM", "LOW")
     */
    private void showNotification(String title, String body, String severity) {
        // Create an intent to open DashboardActivity when notification is tapped
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        // Create a PendingIntent for the notification tap action
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE
        );

        // Determine notification color based on severity
        // OOP: Polymorphism - colour selection varies based on severity value
        int notificationColor = getNotificationColor(severity);

        // Build the notification using NotificationCompat for backward compatibility
        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)  // Alert icon
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body)) // Expandable text
                .setColor(notificationColor) // Severity-based color
                .setPriority(NotificationCompat.PRIORITY_HIGH) // High priority for heads-up
                .setCategory(NotificationCompat.CATEGORY_ALARM) // Alarm category
                .setContentIntent(pendingIntent) // Tap action
                .setAutoCancel(true) // Dismiss on tap
                .setDefaults(NotificationCompat.DEFAULT_ALL) // Sound + vibrate + lights
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC); // Show on lock screen

        // Display the notification
        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            // Use incrementing ID so multiple notifications don't overwrite each other
            notificationIdCounter++;
            notificationManager.notify(notificationIdCounter, notificationBuilder.build());
            Log.d(TAG, "Notification displayed with ID: " + notificationIdCounter);
        }
    }

    /**
     * Returns the notification color based on the severity level.
     * This method demonstrates polymorphic behaviour — the return value
     * changes based on the severity input parameter.
     *
     * OOP: Polymorphism - behaviour varies based on severity value
     *
     * @param severity The severity level string ("HIGH", "MEDIUM", "LOW")
     * @return The Android Color int value for the notification accent
     */
    // OOP: Polymorphism - behaviour varies based on severity value
    private int getNotificationColor(String severity) {
        if (severity == null) {
            return Color.parseColor("#AAAAAA");
        }
        switch (severity.toUpperCase()) {
            case "HIGH":
                return Color.parseColor("#FF4444");   // Red — immediate danger
            case "MEDIUM":
                return Color.parseColor("#FF8800");   // Orange — approaching
            case "LOW":
                return Color.parseColor("#44BB44");   // Green — distant movement
            default:
                return Color.parseColor("#4CAF50");   // Default green
        }
    }
}
