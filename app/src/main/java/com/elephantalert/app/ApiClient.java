// FILE: app/src/main/java/com/elephantalert/app/ApiClient.java
// Smart Elephant Intrusion Alert and Prediction System
// ApiClient — Singleton Retrofit HTTP client for communicating with the Spring Boot backend.

package com.elephantalert.app;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * ApiClient provides a singleton Retrofit instance configured to communicate
 * with the Spring Boot backend REST API. It uses the Singleton design pattern
 * to ensure only one Retrofit instance exists throughout the app's lifecycle,
 * preventing unnecessary resource allocation.
 *
 * The base URL points to 10.0.2.2:8080 which is the Android emulator's alias
 * for the host machine's localhost. This allows the app running in the emulator
 * to communicate with the Spring Boot backend running on the development machine.
 *
 * OOP: Encapsulation - Retrofit instance creation is hidden inside this class.
 * External classes only access the API through getApiService().
 */
public class ApiClient {

    // Base URL for the Spring Boot backend REST API
    // 10.0.2.2 is the Android emulator's alias for the host machine's localhost
    private static final String BASE_URL = "http://10.0.2.2:8080/api/";

    // Singleton Retrofit instance — created only once and reused across the app
    private static Retrofit retrofit = null;

    // Singleton ApiService instance — the interface through which all API calls are made
    private static ApiService apiService = null;

    /**
     * Private constructor to prevent external instantiation.
     * This enforces the Singleton pattern — only one instance exists.
     */
    private ApiClient() {
        // Private constructor prevents instantiation from outside
    }

    /**
     * Returns the singleton Retrofit instance, creating it if it doesn't exist.
     * The Retrofit client is configured with:
     * - Base URL pointing to the Spring Boot backend
     * - Gson converter for JSON serialization/deserialization
     * - OkHttpClient with connection timeouts suitable for field conditions
     *
     * OOP: Encapsulation - the creation logic is hidden; callers just get the instance
     *
     * @return The configured Retrofit singleton instance
     */
    private static Retrofit getRetrofitInstance() {
        if (retrofit == null) {
            // Configure OkHttpClient with timeouts appropriate for rural network conditions
            // Sri Lankan farmers may have slower mobile connections in remote areas
            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                    .connectTimeout(30, TimeUnit.SECONDS)  // Allow 30s for connection
                    .readTimeout(30, TimeUnit.SECONDS)     // Allow 30s for reading response
                    .writeTimeout(30, TimeUnit.SECONDS)    // Allow 30s for writing request
                    .build();

            // Build the Retrofit instance with base URL, Gson converter, and custom OkHttpClient
            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    /**
     * Returns the singleton ApiService instance for making REST API calls.
     * This is the primary method used by activities and repositories to
     * access the backend API endpoints.
     *
     * Usage example:
     *   ApiClient.getApiService().getActiveAlerts(token).enqueue(callback);
     *
     * @return The ApiService interface implementation created by Retrofit
     */
    public static ApiService getApiService() {
        if (apiService == null) {
            apiService = getRetrofitInstance().create(ApiService.class);
        }
        return apiService;
    }

    /**
     * Formats the Authorization header value with the Bearer token prefix.
     * The Spring Boot backend expects the Firebase ID token in the format:
     * "Bearer <token>" in the Authorization header of every request.
     *
     * @param token The Firebase ID token obtained after authentication
     * @return The formatted Bearer token string for the Authorization header
     */
    public static String getBearerToken(String token) {
        return "Bearer " + token;
    }
}
