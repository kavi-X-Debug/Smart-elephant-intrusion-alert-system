// FILE: backend/src/main/java/com/elephantalert/backend/config/FirebaseConfig.java
// Smart Elephant Intrusion Alert and Prediction System
// FirebaseConfig — Initializes Firebase Admin SDK with service account credentials.

package com.elephantalert.backend.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;

/**
 * Firebase configuration class that initializes the Firebase Admin SDK
 * using the service account key file downloaded from Firebase Console.
 *
 * This allows the backend to:
 * - Read/write Firestore database
 * - Verify Firebase ID tokens from the Android app
 * - Send FCM push notifications
 */
@Configuration
public class FirebaseConfig {

    private static final Logger logger = LoggerFactory.getLogger(FirebaseConfig.class);

    @Value("${firebase.config.path}")
    private Resource firebaseConfigResource;

    /**
     * Initializes Firebase Admin SDK on application startup.
     * Reads the service account JSON file and creates the FirebaseApp instance.
     */
    @PostConstruct
    public void initializeFirebase() {
        try {
            if (FirebaseApp.getApps().isEmpty()) {
                InputStream serviceAccount = firebaseConfigResource.getInputStream();

                FirebaseOptions options = FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                        .build();

                FirebaseApp.initializeApp(options);
                logger.info("Firebase Admin SDK initialized successfully");
            } else {
                logger.info("Firebase Admin SDK already initialized");
            }
        } catch (IOException e) {
            logger.error("Failed to initialize Firebase Admin SDK: {}", e.getMessage());
            logger.error("Make sure serviceAccountKey.json is in src/main/resources/");
            throw new RuntimeException("Firebase initialization failed. " +
                    "Place your serviceAccountKey.json in backend/src/main/resources/", e);
        }
    }

    /**
     * Creates and returns the Firestore client bean.
     * This bean is injected into FirestoreService for database operations.
     *
     * @return Firestore client instance connected to the project's Firestore database
     */
    @Bean
    public Firestore firestore() {
        return FirestoreClient.getFirestore();
    }
}
