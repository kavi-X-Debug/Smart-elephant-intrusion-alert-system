// FILE: backend/src/main/java/com/elephantalert/backend/ElephantAlertBackendApplication.java
// Smart Elephant Intrusion Alert and Prediction System
// Spring Boot main application class — entry point for the backend REST API server.

package com.elephantalert.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the Elephant Alert Backend REST API.
 * Starts the Spring Boot embedded Tomcat server on port 8080.
 *
 * The Android app running in the emulator connects to this server
 * via http://10.0.2.2:8080/api/ to fetch intrusion event data
 * stored in Firebase Firestore.
 */
@SpringBootApplication
public class ElephantAlertBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(ElephantAlertBackendApplication.class, args);
        System.out.println("========================================");
        System.out.println("  Elephant Alert Backend is running!");
        System.out.println("  API: http://localhost:8080/api/");
        System.out.println("========================================");
    }
}
