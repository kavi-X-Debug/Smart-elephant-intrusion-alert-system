// FILE: app/src/main/java/com/elephantalert/app/HeatmapActivity.java
// Smart Elephant Intrusion Alert and Prediction System
// HeatmapActivity — Dual-mode farm heatmap: LIVE real-time + HISTORY time-window browsing

package com.elephantalert.app;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// OOP: Inheritance - extends BaseActivity for shared toolbar, auth, token logic
public class HeatmapActivity extends BaseActivity {

    private static final long REFRESH_INTERVAL_MS = 10000;
    private static final int SENSOR_COUNT = 14;
    private static final int HISTORY_SLOTS = 72; // 3 days x 24 hours

    // OOP: Encapsulation — severity color constants centralized
    private static final String COLOR_HIGH = "#FF4444";
    private static final String COLOR_MEDIUM = "#FF8800";
    private static final String COLOR_LOW = "#FFD700";
    private static final String COLOR_SAFE = "#1A3A1A";

    // Mode flag: true = LIVE, false = HISTORY
    private boolean isLiveMode = true;

    // UI — mode tabs
    private TextView tabLive, tabHistory;

    // UI — live status bar
    private View layoutLiveStatus, viewLiveDot;
    private TextView tvLastUpdated;

    // UI — history navigation bar
    private View layoutHistoryNav;
    private TextView tvTimeWindowLabel, btnPrev, btnNext;
    private SeekBar seekbarTime;

    // UI — loading overlay
    private View loadingOverlay;

    // Sensor cells and labels
    private FrameLayout[] sensorCells = new FrameLayout[SENSOR_COUNT];
    private TextView[] sensorLabels = new TextView[SENSOR_COUNT];

    // OOP: Encapsulation — zone mapping and event data stored privately
    private final String[] sensorZoneMap = new String[SENSOR_COUNT];
    private final Map<String, IntrusionEvent> liveEventsByZone = new HashMap<>();
    private final Map<String, List<IntrusionEvent>> historyEventsByZone = new HashMap<>();
    private final Map<String, String> historySeverityByZone = new HashMap<>();

    // Current history slot index (0 = oldest, 71 = most recent hour)
    private int currentSlotIndex = HISTORY_SLOTS - 1;

    // Auto-refresh
    private Handler refreshHandler;
    private Runnable refreshRunnable;
    private ValueAnimator liveDotAnimator;
    private final List<ValueAnimator> activeAnimators = new ArrayList<>();

    // Formatted time window for the current history slot (for dialog display)
    private String currentTimeWindowLabel = "";

    // OOP: Composition — Firestore manager handles elephant location tracking
    // and sensor online/offline status as a separate encapsulated component
    private FirestoreHeatmapManager firestoreManager;

    // Overlay container for dynamically placed elephant boundary icons
    private FrameLayout elephantOverlayContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_heatmap);

        if (!isUserLoggedIn()) { performLogout(); return; }

        initSensorZoneMapping();
        initializeViews();
        setupToolbar(R.id.toolbar_heatmap, "Farm Heatmap", true);
        setupModeTabs();
        setupHistoryNav();
        setupAutoRefresh();
        startLiveDotPulse();
        refreshFirebaseToken();
        fetchLiveData();

        // OOP: Composition — initialize Firestore manager for real-time elephant tracking
        elephantOverlayContainer = findViewById(R.id.elephant_overlay_container);
        firestoreManager = new FirestoreHeatmapManager(this, elephantOverlayContainer, sensorCells);
        firestoreManager.startListening();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isLiveMode) startAutoRefresh();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopAutoRefresh();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAutoRefresh();
        cancelAllAnimators();
        // OOP: Encapsulation — Firestore listeners cleaned up via manager
        if (firestoreManager != null) firestoreManager.stopListening();
    }

    // OOP: Encapsulation — mapping creation is private
    private void initSensorZoneMapping() {
        for (int i = 0; i < SENSOR_COUNT; i++) {
            sensorZoneMap[i] = "Zone-" + (i + 1);
        }
    }

    private void initializeViews() {
        tabLive = findViewById(R.id.tab_live);
        tabHistory = findViewById(R.id.tab_history);
        layoutLiveStatus = findViewById(R.id.layout_live_status);
        viewLiveDot = findViewById(R.id.view_live_dot);
        tvLastUpdated = findViewById(R.id.tv_heatmap_last_updated);
        layoutHistoryNav = findViewById(R.id.layout_history_nav);
        tvTimeWindowLabel = findViewById(R.id.tv_time_window_label);
        btnPrev = findViewById(R.id.btn_prev_hour);
        btnNext = findViewById(R.id.btn_next_hour);
        seekbarTime = findViewById(R.id.seekbar_time);
        loadingOverlay = findViewById(R.id.heatmap_loading_overlay);

        int[] cellIds = { R.id.cell_s1, R.id.cell_s2, R.id.cell_s3, R.id.cell_s4,
                R.id.cell_s5, R.id.cell_s6, R.id.cell_s7, R.id.cell_s8,
                R.id.cell_s9, R.id.cell_s10, R.id.cell_s11, R.id.cell_s12,
                R.id.cell_s13, R.id.cell_s14 };
        int[] labelIds = { R.id.tv_s1, R.id.tv_s2, R.id.tv_s3, R.id.tv_s4,
                R.id.tv_s5, R.id.tv_s6, R.id.tv_s7, R.id.tv_s8,
                R.id.tv_s9, R.id.tv_s10, R.id.tv_s11, R.id.tv_s12,
                R.id.tv_s13, R.id.tv_s14 };

        for (int i = 0; i < SENSOR_COUNT; i++) {
            sensorCells[i] = findViewById(cellIds[i]);
            sensorLabels[i] = findViewById(labelIds[i]);
            final int idx = i;
            // OOP: Polymorphism — click behaviour varies based on mode and sensor data
            sensorCells[i].setOnClickListener(v -> showSensorDetailDialog(idx));
        }
    }

    // ========================================================================
    // MODE SWITCHING
    // ========================================================================

    private void setupModeTabs() {
        tabLive.setOnClickListener(v -> switchToLiveMode());
        tabHistory.setOnClickListener(v -> switchToHistoryMode());
    }

    private void switchToLiveMode() {
        if (isLiveMode) return;
        isLiveMode = true;

        // Update tab appearance
        tabLive.setTextColor(Color.parseColor("#4CAF50"));
        tabHistory.setTextColor(Color.parseColor("#80FFFFFF"));

        // Show live status, hide history nav
        layoutLiveStatus.setVisibility(View.VISIBLE);
        layoutHistoryNav.setVisibility(View.GONE);

        // Reconnect ScrollView constraint to live status bar
        updateScrollViewAnchor(R.id.layout_live_status);

        // Restart auto-refresh and fetch live data
        startAutoRefresh();
        startLiveDotPulse();
        fetchLiveData();
    }

    private void switchToHistoryMode() {
        if (!isLiveMode) return;
        isLiveMode = false;

        // Update tab appearance
        tabLive.setTextColor(Color.parseColor("#80FFFFFF"));
        tabHistory.setTextColor(Color.parseColor("#4CAF50"));

        // Show history nav, hide live status
        layoutLiveStatus.setVisibility(View.GONE);
        layoutHistoryNav.setVisibility(View.VISIBLE);

        // Reconnect ScrollView constraint to history nav
        updateScrollViewAnchor(R.id.layout_history_nav);

        // Stop auto-refresh and animations
        stopAutoRefresh();
        cancelAllAnimators();

        // Load history for current slot
        currentSlotIndex = HISTORY_SLOTS - 1;
        seekbarTime.setProgress(currentSlotIndex);
        fetchHistoryData(currentSlotIndex);
    }

    /**
     * Dynamically updates the ScrollView's top constraint to anchor
     * below either the live status bar or history nav bar.
     */
    private void updateScrollViewAnchor(int anchorId) {
        View scroll = findViewById(R.id.scroll_heatmap);
        if (scroll != null) {
            androidx.constraintlayout.widget.ConstraintLayout.LayoutParams params =
                    (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) scroll.getLayoutParams();
            params.topToBottom = anchorId;
            scroll.setLayoutParams(params);
        }
    }

    // ========================================================================
    // HISTORY NAVIGATION
    // ========================================================================

    private void setupHistoryNav() {
        btnPrev.setOnClickListener(v -> {
            if (currentSlotIndex > 0) {
                currentSlotIndex--;
                seekbarTime.setProgress(currentSlotIndex);
                fetchHistoryData(currentSlotIndex);
            }
        });
        btnNext.setOnClickListener(v -> {
            if (currentSlotIndex < HISTORY_SLOTS - 1) {
                currentSlotIndex++;
                seekbarTime.setProgress(currentSlotIndex);
                fetchHistoryData(currentSlotIndex);
            }
        });
        seekbarTime.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) {
                    currentSlotIndex = progress;
                    fetchHistoryData(currentSlotIndex);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
    }

    /**
     * Calculates the from/to Date pair for a given slot index (0-71).
     * Slot 71 = most recent completed hour, Slot 0 = 72 hours ago.
     */
    private Date[] getTimeWindow(int slotIndex) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        cal.add(Calendar.HOUR_OF_DAY, -(71 - slotIndex));
        Date from = cal.getTime();
        cal.add(Calendar.HOUR_OF_DAY, 1);
        Date to = cal.getTime();
        return new Date[]{from, to};
    }

    private void updateTimeWindowLabel(Date from, Date to) {
        SimpleDateFormat dateFmt = new SimpleDateFormat("MMM dd", Locale.getDefault());
        SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
        currentTimeWindowLabel = dateFmt.format(from) + " · " + timeFmt.format(from) + " – " + timeFmt.format(to);
        tvTimeWindowLabel.setText(currentTimeWindowLabel);

        // Update prev/next button states
        btnPrev.setAlpha(currentSlotIndex > 0 ? 1.0f : 0.3f);
        btnNext.setAlpha(currentSlotIndex < HISTORY_SLOTS - 1 ? 1.0f : 0.3f);
        btnPrev.setEnabled(currentSlotIndex > 0);
        btnNext.setEnabled(currentSlotIndex < HISTORY_SLOTS - 1);
    }

    // ========================================================================
    // AUTO-REFRESH (LIVE MODE)
    // ========================================================================

    private void setupAutoRefresh() {
        refreshHandler = new Handler(Looper.getMainLooper());
        refreshRunnable = () -> {
            if (isLiveMode) {
                fetchLiveData();
                refreshHandler.postDelayed(refreshRunnable, REFRESH_INTERVAL_MS);
            }
        };
    }

    private void startAutoRefresh() {
        refreshHandler.removeCallbacks(refreshRunnable);
        refreshHandler.postDelayed(refreshRunnable, REFRESH_INTERVAL_MS);
    }

    private void stopAutoRefresh() {
        if (refreshHandler != null) refreshHandler.removeCallbacks(refreshRunnable);
    }

    private void startLiveDotPulse() {
        if (liveDotAnimator != null && liveDotAnimator.isRunning()) return;
        liveDotAnimator = ValueAnimator.ofFloat(1f, 0.2f);
        liveDotAnimator.setDuration(1000);
        liveDotAnimator.setRepeatCount(ValueAnimator.INFINITE);
        liveDotAnimator.setRepeatMode(ValueAnimator.REVERSE);
        liveDotAnimator.addUpdateListener(a -> viewLiveDot.setAlpha((float) a.getAnimatedValue()));
        liveDotAnimator.start();
    }

    // ========================================================================
    // DATA FETCHING — LIVE MODE
    // OOP: Abstraction — networking hidden behind ApiClient/ApiService
    // ========================================================================

    private void fetchLiveData() {
        String token = getStoredToken();
        if (token.isEmpty()) { performLogout(); return; }

        ApiClient.getApiService().getActiveAlerts(ApiClient.getBearerToken(token))
                .enqueue(new Callback<List<IntrusionEvent>>() {
                    @Override
                    public void onResponse(Call<List<IntrusionEvent>> call, Response<List<IntrusionEvent>> resp) {
                        if (resp.isSuccessful() && resp.body() != null) {
                            processLiveEvents(resp.body());
                            updateTimestamp();
                        } else if (resp.code() == 401 || resp.code() == 403) {
                            refreshFirebaseToken();
                        }
                    }
                    @Override
                    public void onFailure(Call<List<IntrusionEvent>> call, Throwable t) {
                        Toast.makeText(HeatmapActivity.this, "Network error", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void processLiveEvents(List<IntrusionEvent> events) {
        liveEventsByZone.clear();
        for (IntrusionEvent e : events) {
            if (e.getZone() == null) continue;
            IntrusionEvent existing = liveEventsByZone.get(e.getZone());
            if (existing == null || (e.getTimestamp() != null && existing.getTimestamp() != null
                    && e.getTimestamp().compareTo(existing.getTimestamp()) > 0)) {
                liveEventsByZone.put(e.getZone(), e);
            }
        }
        cancelAllAnimators();
        for (int i = 0; i < SENSOR_COUNT; i++) {
            IntrusionEvent ev = liveEventsByZone.get(sensorZoneMap[i]);
            applyCellColor(i, ev != null ? ev.getSeverity() : null, true);
        }
    }

    private void updateTimestamp() {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        tvLastUpdated.setText("Last updated: " + sdf.format(new Date()));
    }

    // ========================================================================
    // DATA FETCHING — HISTORY MODE
    // Fires 14 parallel Retrofit calls (one per zone) for a 1-hour window
    // ========================================================================

    private void fetchHistoryData(int slotIndex) {
        String token = getStoredToken();
        if (token.isEmpty()) { performLogout(); return; }

        Date[] window = getTimeWindow(slotIndex);
        updateTimeWindowLabel(window[0], window[1]);

        SimpleDateFormat isoFmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
        String fromStr = isoFmt.format(window[0]);
        String toStr = isoFmt.format(window[1]);

        loadingOverlay.setVisibility(View.VISIBLE);
        historyEventsByZone.clear();
        historySeverityByZone.clear();

        // OOP: Abstraction — parallel API calls abstracted; AtomicInteger tracks completion
        AtomicInteger completedCount = new AtomicInteger(0);
        String bearer = ApiClient.getBearerToken(token);

        for (int i = 0; i < SENSOR_COUNT; i++) {
            final String zone = sensorZoneMap[i];
            ApiClient.getApiService().getZoneHistory(bearer, zone, fromStr, toStr)
                    .enqueue(new Callback<List<IntrusionEvent>>() {
                        @Override
                        public void onResponse(Call<List<IntrusionEvent>> c, Response<List<IntrusionEvent>> r) {
                            if (r.isSuccessful() && r.body() != null && !r.body().isEmpty()) {
                                historyEventsByZone.put(zone, r.body());
                                historySeverityByZone.put(zone, findHighestSeverity(r.body()));
                            } else {
                                historySeverityByZone.put(zone, "SAFE");
                            }
                            checkHistoryComplete(completedCount);
                        }
                        @Override
                        public void onFailure(Call<List<IntrusionEvent>> c, Throwable t) {
                            historySeverityByZone.put(zone, "SAFE");
                            checkHistoryComplete(completedCount);
                        }
                    });
        }
    }

    private void checkHistoryComplete(AtomicInteger counter) {
        if (counter.incrementAndGet() >= SENSOR_COUNT) {
            runOnUiThread(() -> {
                loadingOverlay.setVisibility(View.GONE);
                cancelAllAnimators();
                for (int i = 0; i < SENSOR_COUNT; i++) {
                    String sev = historySeverityByZone.get(sensorZoneMap[i]);
                    applyCellColor(i, sev != null && !sev.equals("SAFE") ? sev : null, false);
                }
            });
        }
    }

    // OOP: Polymorphism — severity comparison varies by value
    private String findHighestSeverity(List<IntrusionEvent> events) {
        int highest = -1;
        for (IntrusionEvent e : events) {
            int p = getSeverityPriority(e.getSeverity());
            if (p > highest) highest = p;
        }
        switch (highest) {
            case 2: return "HIGH";
            case 1: return "MEDIUM";
            case 0: return "LOW";
            default: return "SAFE";
        }
    }

    private int getSeverityPriority(String severity) {
        if (severity == null) return -1;
        switch (severity.toUpperCase()) {
            case "HIGH": return 2;
            case "MEDIUM": return 1;
            case "LOW": return 0;
            default: return -1;
        }
    }

    // ========================================================================
    // CELL COLOR + ANIMATION
    // ========================================================================

    private void applyCellColor(int index, String severity, boolean animate) {
        FrameLayout cell = sensorCells[index];
        if (cell == null) return;
        String sev = (severity != null) ? severity.toUpperCase() : "SAFE";

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dpToPx(10));

        switch (sev) {
            case "HIGH":
                bg.setColor(Color.parseColor(COLOR_HIGH));
                bg.setStroke(dpToPx(1), Color.parseColor("#FF6666"));
                cell.setBackground(bg);
                if (animate) startPulseAnimation(cell);
                break;
            case "MEDIUM":
                bg.setColor(Color.parseColor(COLOR_MEDIUM));
                bg.setStroke(dpToPx(1), Color.parseColor("#FFAA33"));
                cell.setBackground(bg);
                if (animate) startGlowAnimation(cell);
                break;
            case "LOW":
                bg.setColor(Color.parseColor(COLOR_LOW));
                bg.setStroke(dpToPx(1), Color.parseColor("#FFE44D"));
                cell.setBackground(bg);
                break;
            default:
                bg.setColor(Color.parseColor(COLOR_SAFE));
                bg.setStroke(dpToPx(1), Color.parseColor("#2A5A2A"));
                cell.setBackground(bg);
                break;
        }
        if (sensorLabels[index] != null) {
            sensorLabels[index].setTextColor("LOW".equals(sev) ? Color.parseColor("#1A1A1A") : Color.WHITE);
        }
    }

    private void startPulseAnimation(FrameLayout cell) {
        ValueAnimator a = ValueAnimator.ofObject(new ArgbEvaluator(),
                Color.parseColor("#FF4444"), Color.parseColor("#AA0000"));
        a.setDuration(600);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.addUpdateListener(anim -> {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.RECTANGLE);
            g.setCornerRadius(dpToPx(10));
            g.setColor((int) anim.getAnimatedValue());
            g.setStroke(dpToPx(1), Color.parseColor("#FF6666"));
            cell.setBackground(g);
        });
        a.start();
        activeAnimators.add(a);
    }

    private void startGlowAnimation(FrameLayout cell) {
        ValueAnimator a = ValueAnimator.ofObject(new ArgbEvaluator(),
                Color.parseColor("#FF8800"), Color.parseColor("#CC6600"));
        a.setDuration(1500);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.addUpdateListener(anim -> {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.RECTANGLE);
            g.setCornerRadius(dpToPx(10));
            g.setColor((int) anim.getAnimatedValue());
            g.setStroke(dpToPx(1), Color.parseColor("#FFAA33"));
            cell.setBackground(g);
        });
        a.start();
        activeAnimators.add(a);
    }

    private void cancelAllAnimators() {
        for (ValueAnimator a : activeAnimators) { if (a != null && a.isRunning()) a.cancel(); }
        activeAnimators.clear();
        if (liveDotAnimator != null && liveDotAnimator.isRunning() && !isLiveMode) liveDotAnimator.cancel();
    }

    // ========================================================================
    // SENSOR DETAIL DIALOG
    // OOP: Polymorphism — dialog content varies based on mode (LIVE vs HISTORY)
    // ========================================================================

    private void showSensorDetailDialog(int sensorIndex) {
        int sensorNum = sensorIndex + 1;
        String zone = sensorZoneMap[sensorIndex];

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_sensor_detail);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.88),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        View dot = dialog.findViewById(R.id.dialog_severity_dot);
        TextView tvTitle = dialog.findViewById(R.id.dialog_sensor_title);
        TextView tvTimeWindow = dialog.findViewById(R.id.dialog_time_window);
        TextView tvSeverity = dialog.findViewById(R.id.dialog_severity_value);
        TextView tvAmplitude = dialog.findViewById(R.id.dialog_amplitude_value);
        TextView tvTsLabel = dialog.findViewById(R.id.dialog_timestamp_label);
        TextView tvTsValue = dialog.findViewById(R.id.dialog_timestamp_value);
        TextView tvOutLabel = dialog.findViewById(R.id.dialog_outcome_label);
        TextView tvOutValue = dialog.findViewById(R.id.dialog_outcome_value);

        tvTitle.setText("Sensor " + sensorNum + " — " + zone);

        if (isLiveMode) {
            populateLiveDialog(zone, dot, tvTimeWindow, tvSeverity, tvAmplitude, tvTsLabel, tvTsValue, tvOutLabel, tvOutValue);
        } else {
            populateHistoryDialog(zone, dot, tvTimeWindow, tvSeverity, tvAmplitude, tvTsLabel, tvTsValue, tvOutLabel, tvOutValue);
        }

        dialog.findViewById(R.id.dialog_btn_close).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void populateLiveDialog(String zone, View dot, TextView tvTime, TextView tvSev,
                                     TextView tvAmp, TextView tvTsL, TextView tvTsV,
                                     TextView tvOutL, TextView tvOutV) {
        tvTime.setVisibility(View.GONE);
        tvTsL.setText("Detected at");
        tvOutL.setText("Outcome");

        IntrusionEvent ev = liveEventsByZone.get(zone);
        if (ev != null) {
            String sev = ev.getSeverity() != null ? ev.getSeverity().toUpperCase() : "UNKNOWN";
            tvSev.setText(sev);
            tvSev.setTextColor(Color.parseColor(getSeverityColorHex(sev)));
            tvAmp.setText(String.format(Locale.getDefault(), "%.1f mV", ev.getAmplitude()));
            tvTsV.setText(ev.getFormattedTimestamp());
            tvOutV.setText(ev.getOutcome() != null ? ev.getOutcome() : "Under observation");
            setDotColor(dot, getSeverityColorHex(sev));
        } else {
            tvSev.setText("No recent activity");
            tvSev.setTextColor(Color.parseColor("#4CAF50"));
            tvAmp.setText("—");
            tvTsV.setText("—");
            tvOutV.setText("—");
            setDotColor(dot, "#4CAF50");
        }
    }

    private void populateHistoryDialog(String zone, View dot, TextView tvTime, TextView tvSev,
                                        TextView tvAmp, TextView tvTsL, TextView tvTsV,
                                        TextView tvOutL, TextView tvOutV) {
        tvTime.setVisibility(View.VISIBLE);
        tvTime.setText(currentTimeWindowLabel);
        tvTsL.setText("Events detected");
        tvOutL.setText("Peak amplitude");

        List<IntrusionEvent> events = historyEventsByZone.get(zone);
        String sev = historySeverityByZone.get(zone);

        if (events != null && !events.isEmpty()) {
            String sevDisplay = sev != null ? sev : "SAFE";
            tvSev.setText(sevDisplay);
            tvSev.setTextColor(Color.parseColor(getSeverityColorHex(sevDisplay)));
            tvTsV.setText(events.size() + " events detected");
            // Find peak amplitude
            double peak = 0;
            for (IntrusionEvent e : events) { if (e.getAmplitude() > peak) peak = e.getAmplitude(); }
            tvAmp.setText(String.format(Locale.getDefault(), "%.1f mV", peak));
            tvOutV.setText(String.format(Locale.getDefault(), "%.1f mV", peak));
            setDotColor(dot, getSeverityColorHex(sevDisplay));
        } else {
            tvSev.setText("No activity in this time window");
            tvSev.setTextColor(Color.parseColor("#4CAF50"));
            tvAmp.setText("—");
            tvTsV.setText("0 events");
            tvOutV.setText("—");
            setDotColor(dot, "#4CAF50");
        }
    }

    private void setDotColor(View dot, String colorHex) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(Color.parseColor(colorHex));
        dot.setBackground(d);
    }

    // ========================================================================
    // UTILITY METHODS
    // ========================================================================

    private String getSeverityColorHex(String severity) {
        if (severity == null) return "#4CAF50";
        switch (severity.toUpperCase()) {
            case "HIGH": return COLOR_HIGH;
            case "MEDIUM": return COLOR_MEDIUM;
            case "LOW": return COLOR_LOW;
            default: return "#4CAF50";
        }
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }
}
