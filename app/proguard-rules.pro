# FILE: app/proguard-rules.pro
# Smart Elephant Intrusion Alert and Prediction System
# ProGuard rules for release builds

# ============================================================
# Retrofit2 — Keep API service interfaces and model classes
# ============================================================
-keepattributes Signature
-keepattributes *Annotation*

# Keep Retrofit service interface methods
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# Keep Gson @SerializedName annotations
-keepattributes Signature
-keep class com.elephantalert.app.IntrusionEvent { *; }

# ============================================================
# OkHttp — Keep platform classes
# ============================================================
-dontwarn okhttp3.**
-dontwarn okio.**

# ============================================================
# Firebase — Keep Firebase classes
# ============================================================
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
