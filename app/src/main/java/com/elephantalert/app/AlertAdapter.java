// FILE: app/src/main/java/com/elephantalert/app/AlertAdapter.java
// Smart Elephant Intrusion Alert and Prediction System
// AlertAdapter — RecyclerView adapter for displaying intrusion alert items.
// Used by both DashboardActivity (active alerts) and AlertListActivity (history).

package com.elephantalert.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.List;

/**
 * AlertAdapter is a RecyclerView.Adapter that binds IntrusionEvent data
 * to the item_alert.xml layout for display in scrollable lists.
 *
 * This adapter is reused across two screens:
 * 1. DashboardActivity — displays currently active alerts
 * 2. AlertListActivity — displays the full event history
 *
 * Each alert card shows:
 * - Zone name (Zone-A to Zone-F)
 * - Severity level with color-coded badge (HIGH=red, MEDIUM=orange, LOW=green)
 * - Geophone amplitude reading in millivolts
 * - Timestamp of detection
 * - Event outcome (e.g., "Chased away", "Under observation")
 * - "FALSE ALARM" badge if flagged by the backend's filtering system
 *
 * OOP: Polymorphism — getSeverityColor() and getSeverityLabel() on IntrusionEvent
 * return different values based on the severity level, and the adapter uses these
 * polymorphic methods to dynamically style each card.
 */
public class AlertAdapter extends RecyclerView.Adapter<AlertAdapter.AlertViewHolder> {

    // The list of IntrusionEvent objects to display
    private List<IntrusionEvent> alertList;

    // Context reference for inflating layouts and accessing resources
    private Context context;

    /**
     * Constructor for AlertAdapter.
     *
     * @param alertList The list of IntrusionEvent objects to display
     * @param context   The Activity context for layout inflation
     */
    public AlertAdapter(List<IntrusionEvent> alertList, Context context) {
        this.alertList = alertList;
        this.context = context;
    }

    /**
     * Creates a new ViewHolder by inflating the item_alert.xml layout.
     * Called by RecyclerView when it needs a new ViewHolder to represent an item.
     *
     * @param parent   The parent ViewGroup (the RecyclerView itself)
     * @param viewType The type of the new View (unused — single view type)
     * @return A new AlertViewHolder containing the inflated item layout
     */
    @NonNull
    @Override
    public AlertViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_alert, parent, false);
        return new AlertViewHolder(view);
    }

    /**
     * Binds IntrusionEvent data to the ViewHolder's views.
     * This method is called by RecyclerView to display the data at the specified position.
     *
     * It uses the IntrusionEvent's polymorphic methods (getSeverityColor, getSeverityLabel)
     * to dynamically style each card based on its severity level.
     *
     * OOP: Polymorphism - behaviour varies based on severity value
     *
     * @param holder   The ViewHolder to bind data to
     * @param position The position of the item in the data list
     */
    // OOP: Polymorphism - behaviour varies based on severity value
    @Override
    public void onBindViewHolder(@NonNull AlertViewHolder holder, int position) {
        IntrusionEvent event = alertList.get(position);

        // ====================================================================
        // Set zone name — the monitoring zone where elephant was detected
        // ====================================================================
        holder.tvZone.setText(event.getZone());

        // ====================================================================
        // Set severity badge with polymorphic color and label
        // OOP: Polymorphism - getSeverityColor() and getSeverityLabel() return
        // different values based on the severity level (HIGH/MEDIUM/LOW)
        // ====================================================================
        // OOP: Polymorphism - behaviour varies based on severity value
        String severityColor = event.getSeverityColor();
        holder.tvSeverity.setText(event.getSeverityLabel());
        holder.tvSeverity.setTextColor(Color.parseColor(severityColor));

        // Set the severity badge background with the severity color (semi-transparent)
        GradientDrawable severityBg = new GradientDrawable();
        severityBg.setShape(GradientDrawable.RECTANGLE);
        severityBg.setCornerRadius(20f);
        severityBg.setColor(Color.parseColor(severityColor) & 0x33FFFFFF); // 20% opacity
        severityBg.setStroke(2, Color.parseColor(severityColor)); // Border with full color
        holder.tvSeverity.setBackground(severityBg);

        // ====================================================================
        // Set the severity color stripe on the left side of the card
        // This provides a quick visual indicator of alert urgency
        // ====================================================================
        holder.viewSeverityStripe.setBackgroundColor(Color.parseColor(severityColor));

        // ====================================================================
        // Set geophone amplitude reading — the raw sensor value in millivolts
        // ====================================================================
        holder.tvAmplitude.setText("Amplitude: " + event.getFormattedAmplitude());

        // ====================================================================
        // Set timestamp — when the intrusion was detected
        // ====================================================================
        holder.tvTimestamp.setText(event.getFormattedTimestamp());

        // ====================================================================
        // Set outcome — what happened after the detection
        // (e.g., "Chased away", "False alarm", "Under observation")
        // ====================================================================
        if (event.getOutcome() != null && !event.getOutcome().isEmpty()) {
            holder.tvOutcome.setText("Outcome: " + event.getOutcome());
            holder.tvOutcome.setVisibility(View.VISIBLE);
        } else {
            holder.tvOutcome.setVisibility(View.GONE);
        }

        // ====================================================================
        // Show/hide the "FALSE ALARM" badge
        // Events flagged as false alarms by the backend's filtering system
        // (amplitude threshold, burst filtering, or pattern mismatch)
        // are marked with a visible red badge
        // ====================================================================
        if (event.isFalseAlarm()) {
            holder.tvFalseAlarmBadge.setVisibility(View.VISIBLE);
        } else {
            holder.tvFalseAlarmBadge.setVisibility(View.GONE);
        }

        // ====================================================================
        // Set card stroke color to match severity for visual consistency
        // ====================================================================
        holder.cardAlert.setStrokeColor(Color.parseColor(severityColor) & 0x40FFFFFF);
    }

    /**
     * Returns the total number of items in the data list.
     *
     * @return The size of the alertList
     */
    @Override
    public int getItemCount() {
        return alertList != null ? alertList.size() : 0;
    }

    /**
     * Updates the adapter's data list with new data and refreshes the display.
     * Used when applying severity filters in AlertListActivity.
     *
     * @param newList The new list of IntrusionEvent objects to display
     */
    public void updateList(List<IntrusionEvent> newList) {
        this.alertList = newList;
        notifyDataSetChanged();
    }

    // ========================================================================
    // VIEW HOLDER — holds references to all views in a single alert item
    // ========================================================================

    /**
     * AlertViewHolder holds references to all the views within a single
     * item_alert.xml layout. This pattern avoids repeated findViewById()
     * calls, improving RecyclerView scrolling performance.
     *
     * Each ViewHolder represents one intrusion alert card in the list.
     */
    public static class AlertViewHolder extends RecyclerView.ViewHolder {

        // The card container for the entire alert item
        MaterialCardView cardAlert;

        // Colored stripe on the left edge indicating severity level
        View viewSeverityStripe;

        // Zone name where elephant was detected (e.g., "Zone-A")
        TextView tvZone;

        // Severity level badge with color coding (e.g., "⚠ HIGH DANGER")
        TextView tvSeverity;

        // Geophone amplitude reading (e.g., "Amplitude: 7.50 mV")
        TextView tvAmplitude;

        // Detection timestamp (e.g., "2024-01-15  14:30:25")
        TextView tvTimestamp;

        // Event outcome (e.g., "Outcome: Chased away")
        TextView tvOutcome;

        // "FALSE ALARM" badge — visible only on false alarm events
        TextView tvFalseAlarmBadge;

        /**
         * Constructor — finds all views within the alert item layout.
         *
         * @param itemView The inflated item_alert.xml root view
         */
        public AlertViewHolder(@NonNull View itemView) {
            super(itemView);
            cardAlert = itemView.findViewById(R.id.card_alert);
            viewSeverityStripe = itemView.findViewById(R.id.view_severity_stripe);
            tvZone = itemView.findViewById(R.id.tv_zone);
            tvSeverity = itemView.findViewById(R.id.tv_severity);
            tvAmplitude = itemView.findViewById(R.id.tv_amplitude);
            tvTimestamp = itemView.findViewById(R.id.tv_timestamp);
            tvOutcome = itemView.findViewById(R.id.tv_outcome);
            tvFalseAlarmBadge = itemView.findViewById(R.id.tv_false_alarm_badge);
        }
    }
}
