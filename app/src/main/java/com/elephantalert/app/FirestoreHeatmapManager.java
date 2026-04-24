// FILE: app/src/main/java/com/elephantalert/app/FirestoreHeatmapManager.java
// Manages Firestore real-time listeners for elephant locations and sensor status
package com.elephantalert.app;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// OOP: Encapsulation — all Firestore logic encapsulated in this manager class
public class FirestoreHeatmapManager {

    private final HeatmapActivity activity;
    private final FirebaseFirestore db;
    private final FrameLayout overlayContainer;
    private final FrameLayout[] sensorCells;
    private ListenerRegistration locationListener;
    private ListenerRegistration sensorRegistryListener;
    private final List<ElephantLocation> activeLocations = new ArrayList<>();
    private final Map<String, Boolean> sensorOnlineStatus = new HashMap<>();
    private final List<View> elephantIconViews = new ArrayList<>();
    private final List<ValueAnimator> blinkAnimators = new ArrayList<>();

    // OOP: Encapsulation — boundary offset mapping
    private static final Map<String, String> SENSOR_BOUNDARY = new HashMap<>();
    private static final Map<String, Double> SENSOR_OFFSET = new HashMap<>();
    static {
        String[] ids = {"S1","S2","S3","S4","S5","S6","S7","S8","S9","S10","S11","S12","S13","S14"};
        String[] pos = {"TOP","TOP","TOP","TOP","RIGHT","RIGHT","RIGHT","BOTTOM","BOTTOM","BOTTOM","BOTTOM","LEFT","LEFT","LEFT"};
        double[] off = {0.17,0.38,0.62,0.83,0.25,0.50,0.75,0.83,0.62,0.38,0.17,0.75,0.50,0.25};
        for (int i = 0; i < 14; i++) { SENSOR_BOUNDARY.put(ids[i], pos[i]); SENSOR_OFFSET.put(ids[i], off[i]); }
    }

    public FirestoreHeatmapManager(HeatmapActivity activity, FrameLayout overlayContainer, FrameLayout[] sensorCells) {
        this.activity = activity;
        this.db = FirebaseFirestore.getInstance();
        this.overlayContainer = overlayContainer;
        this.sensorCells = sensorCells;
    }

    // OOP: Abstraction — start listening hides Firestore query details
    public void startListening() {
        startLocationListener();
        startSensorRegistryListener();
    }

    public void stopListening() {
        if (locationListener != null) locationListener.remove();
        if (sensorRegistryListener != null) sensorRegistryListener.remove();
        cancelBlinkAnimators();
        clearElephantIcons();
    }

    private void startLocationListener() {
        locationListener = db.collection("elephant_locations")
                .whereEqualTo("isActive", true)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        showSnackbar("Firestore error: " + error.getMessage());
                        return;
                    }
                    activeLocations.clear();
                    if (snapshots != null) {
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            ElephantLocation loc = doc.toObject(ElephantLocation.class);
                            if (loc != null) { loc.setDocumentId(doc.getId()); activeLocations.add(loc); }
                        }
                    }
                    activity.runOnUiThread(() -> updateHeatmapWithLocations());
                });
    }

    private void startSensorRegistryListener() {
        sensorRegistryListener = db.collection("sensor_registry")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) return;
                    sensorOnlineStatus.clear();
                    if (snapshots != null) {
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            Boolean online = doc.getBoolean("isOnline");
                            sensorOnlineStatus.put(doc.getId(), online != null && online);
                        }
                    }
                    activity.runOnUiThread(() -> updateOfflineSensors());
                });
    }

    // OOP: Polymorphism — updates vary based on active location data
    private void updateHeatmapWithLocations() {
        cancelBlinkAnimators();
        clearElephantIcons();
        // Map sensorId to location for cell blinking
        Map<String, ElephantLocation> bySensor = new HashMap<>();
        for (ElephantLocation loc : activeLocations) {
            if (loc.getSensorId() != null) bySensor.put(loc.getSensorId(), loc);
        }
        // Blink active cells and place elephant icons
        for (int i = 0; i < 14; i++) {
            String sid = "S" + (i + 1);
            if (bySensor.containsKey(sid)) {
                startBlinkAnimation(sensorCells[i]);
                addWarningIcon(sensorCells[i]);
            }
        }
        // Place elephant boundary icons
        overlayContainer.post(() -> {
            for (ElephantLocation loc : activeLocations) {
                placeElephantIcon(loc);
            }
        });
    }

    private void startBlinkAnimation(FrameLayout cell) {
        if (cell == null) return;
        ValueAnimator a = ValueAnimator.ofObject(new ArgbEvaluator(),
                Color.parseColor("#FF0000"), Color.parseColor("#CC0000"));
        a.setDuration(500);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.addUpdateListener(anim -> {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.RECTANGLE);
            g.setCornerRadius(dp(10));
            g.setColor((int) anim.getAnimatedValue());
            g.setStroke(dp(1), Color.parseColor("#FF6666"));
            cell.setBackground(g);
        });
        a.start();
        blinkAnimators.add(a);
    }

    private void addWarningIcon(FrameLayout cell) {
        if (cell == null) return;
        TextView warn = new TextView(activity);
        warn.setText("⚠️");
        warn.setTextSize(10);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.gravity = Gravity.TOP | Gravity.END;
        p.setMargins(0, dp(2), dp(2), 0);
        warn.setLayoutParams(p);
        warn.setTag("warning_icon");
        cell.addView(warn);
    }

    private void placeElephantIcon(ElephantLocation loc) {
        if (loc.getBoundaryPosition() == null) return;
        int cW = overlayContainer.getWidth();
        int cH = overlayContainer.getHeight();
        if (cW == 0 || cH == 0) return;

        float offset = (float) loc.getBoundaryOffset();
        float x = 0, y = 0;
        String pos = loc.getBoundaryPosition().toUpperCase();
        switch (pos) {
            case "TOP": x = offset * cW; y = 0; break;
            case "BOTTOM": x = offset * cW; y = cH; break;
            case "LEFT": x = 0; y = offset * cH; break;
            case "RIGHT": x = cW; y = offset * cH; break;
        }

        // Elephant icon container
        FrameLayout iconContainer = new FrameLayout(activity);
        iconContainer.setTag("elephant_icon");

        // Red pulsing circle behind icon
        View circle = new View(activity);
        GradientDrawable cd = new GradientDrawable();
        cd.setShape(GradientDrawable.OVAL);
        cd.setColor(Color.parseColor("#44FF0000"));
        cd.setStroke(dp(1), Color.parseColor("#FF4444"));
        circle.setBackground(cd);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(36), dp(36));
        cp.gravity = Gravity.CENTER;
        iconContainer.addView(circle, cp);
        // Pulse the circle
        ValueAnimator pa = ValueAnimator.ofFloat(0.6f, 1.0f);
        pa.setDuration(800); pa.setRepeatCount(ValueAnimator.INFINITE); pa.setRepeatMode(ValueAnimator.REVERSE);
        pa.addUpdateListener(a -> { float s = (float) a.getAnimatedValue(); circle.setScaleX(s); circle.setScaleY(s); });
        pa.start(); blinkAnimators.add(pa);

        // Elephant emoji
        TextView icon = new TextView(activity);
        String label = loc.getElephantCount() > 1 ? "🐘×" + loc.getElephantCount() : "🐘";
        icon.setText(label);
        icon.setTextSize(20);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ip.gravity = Gravity.CENTER;
        iconContainer.addView(icon, ip);

        // Severity label below
        TextView sevLabel = new TextView(activity);
        String sev = loc.getSeverity() != null ? loc.getSeverity() : "";
        String zone = loc.getZone() != null ? loc.getZone() : "";
        sevLabel.setText(sev + " · " + zone);
        sevLabel.setTextSize(8);
        sevLabel.setTextColor(Color.WHITE);
        sevLabel.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        iconContainer.addView(sevLabel, sp);

        // Position the container
        int iconSize = dp(48);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(iconSize, iconSize);
        lp.leftMargin = (int) (x - iconSize / 2f);
        lp.topMargin = (int) (y - iconSize / 2f);
        // Clamp to bounds
        lp.leftMargin = Math.max(0, Math.min(lp.leftMargin, cW - iconSize));
        lp.topMargin = Math.max(0, Math.min(lp.topMargin, cH - iconSize));

        iconContainer.setOnClickListener(v -> showElephantDetailDialog(loc));
        overlayContainer.addView(iconContainer, lp);
        elephantIconViews.add(iconContainer);
    }

    private void updateOfflineSensors() {
        for (int i = 0; i < 14; i++) {
            String sid = "S" + (i + 1);
            Boolean online = sensorOnlineStatus.get(sid);
            if (online != null && !online) {
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.RECTANGLE);
                g.setCornerRadius(dp(10));
                g.setColor(Color.parseColor("#333333"));
                g.setStroke(dp(1), Color.parseColor("#666666"));
                sensorCells[i].setBackground(g);
                // Add offline icon if not already there
                if (sensorCells[i].findViewWithTag("offline_icon") == null) {
                    TextView off = new TextView(activity);
                    off.setText("⚡"); off.setTextSize(12);
                    off.setTag("offline_icon");
                    FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    p.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
                    sensorCells[i].addView(off, p);
                }
            }
        }
    }

    // OOP: Polymorphism — dialog shows different data per elephant
    public void showElephantDetailDialog(ElephantLocation loc) {
        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_elephant_detail);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout((int) (activity.getResources().getDisplayMetrics().widthPixels * 0.9),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        ((TextView) dialog.findViewById(R.id.elephant_dialog_sensor)).setText(loc.getSensorId());
        ((TextView) dialog.findViewById(R.id.elephant_dialog_zone)).setText(loc.getZone());
        ((TextView) dialog.findViewById(R.id.elephant_dialog_boundary)).setText(
                (loc.getBoundaryPosition() != null ? loc.getBoundaryPosition() : "") + " side");
        TextView sv = dialog.findViewById(R.id.elephant_dialog_severity);
        String sev = loc.getSeverity() != null ? loc.getSeverity().toUpperCase() : "UNKNOWN";
        sv.setText(sevEmoji(sev) + " " + sev);
        sv.setTextColor(Color.parseColor(sevColor(sev)));
        ((TextView) dialog.findViewById(R.id.elephant_dialog_amplitude)).setText(
                String.format(Locale.getDefault(), "%.1f", loc.getAmplitude()));
        ((TextView) dialog.findViewById(R.id.elephant_dialog_count)).setText(
                loc.getElephantCount() + " detected");
        ((TextView) dialog.findViewById(R.id.elephant_dialog_confidence)).setText(loc.getConfidencePercent());
        ((TextView) dialog.findViewById(R.id.elephant_dialog_time)).setText(loc.getFormattedTimestamp());
        ((TextView) dialog.findViewById(R.id.elephant_dialog_outcome)).setText(
                loc.getOutcome() != null ? loc.getOutcome() : "Under observation");

        dialog.findViewById(R.id.btn_false_alarm).setOnClickListener(v -> {
            markAsFalseAlarm(loc); dialog.dismiss();
        });
        dialog.findViewById(R.id.btn_resolved).setOnClickListener(v -> {
            markAsResolved(loc); dialog.dismiss();
        });
        dialog.show();
    }

    private void markAsFalseAlarm(ElephantLocation loc) {
        if (loc.getDocumentId() == null) return;
        Map<String, Object> updates = new HashMap<>();
        updates.put("falseAlarm", true);
        updates.put("isActive", false);
        updates.put("outcome", "False alarm");
        db.collection("elephant_locations").document(loc.getDocumentId()).update(updates)
                .addOnSuccessListener(v -> showSnackbar("Marked as false alarm"))
                .addOnFailureListener(e -> showSnackbar("Error: " + e.getMessage()));
    }

    private void markAsResolved(ElephantLocation loc) {
        if (loc.getDocumentId() == null) return;
        Map<String, Object> updates = new HashMap<>();
        updates.put("isActive", false);
        updates.put("outcome", "Resolved");
        db.collection("elephant_locations").document(loc.getDocumentId()).update(updates)
                .addOnSuccessListener(v -> {
                    showSnackbar("Marked as resolved ✓");
                    flashGreenCell(loc.getSensorId());
                })
                .addOnFailureListener(e -> showSnackbar("Error: " + e.getMessage()));
    }

    private void flashGreenCell(String sensorId) {
        if (sensorId == null) return;
        int idx = Integer.parseInt(sensorId.replace("S", "")) - 1;
        if (idx < 0 || idx >= 14) return;
        FrameLayout cell = sensorCells[idx];
        ValueAnimator flash = ValueAnimator.ofObject(new ArgbEvaluator(),
                Color.parseColor("#44BB44"), Color.parseColor("#1A3A1A"));
        flash.setDuration(1000);
        flash.addUpdateListener(a -> {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.RECTANGLE); g.setCornerRadius(dp(10));
            g.setColor((int) a.getAnimatedValue()); cell.setBackground(g);
        });
        flash.start();
    }

    private void cancelBlinkAnimators() {
        for (ValueAnimator a : blinkAnimators) { if (a != null && a.isRunning()) a.cancel(); }
        blinkAnimators.clear();
        // Remove warning icons from cells
        for (FrameLayout cell : sensorCells) {
            if (cell == null) continue;
            View w = cell.findViewWithTag("warning_icon");
            if (w != null) cell.removeView(w);
        }
    }

    private void clearElephantIcons() {
        for (View v : elephantIconViews) { overlayContainer.removeView(v); }
        elephantIconViews.clear();
    }

    public List<ElephantLocation> getActiveLocations() { return activeLocations; }
    public Map<String, Boolean> getSensorOnlineStatus() { return sensorOnlineStatus; }

    private int dp(int v) { return (int) (v * activity.getResources().getDisplayMetrics().density + 0.5f); }
    private void showSnackbar(String msg) {
        View root = activity.findViewById(android.R.id.content);
        if (root != null) Snackbar.make(root, msg, Snackbar.LENGTH_SHORT).show();
    }
    private String sevColor(String s) {
        if (s == null) return "#4CAF50";
        switch (s) { case "HIGH": return "#FF4444"; case "MEDIUM": return "#FF8800"; case "LOW": return "#FFD700"; default: return "#4CAF50"; }
    }
    private String sevEmoji(String s) {
        if (s == null) return "🟢";
        switch (s) { case "HIGH": return "🔴"; case "MEDIUM": return "🟠"; case "LOW": return "🟡"; default: return "🟢"; }
    }
}
