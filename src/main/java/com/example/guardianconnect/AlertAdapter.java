// AlertAdapter.java
package com.example.guardianconnect;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AlertAdapter extends RecyclerView.Adapter<AlertAdapter.AlertViewHolder> {

    private Context context;
    private List<Alert> alertList;

    public AlertAdapter(Context context, List<Alert> alertList) {
        this.context = context;
        this.alertList = alertList;
    }

    @NonNull
    @Override
    public AlertViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflates the R.layout.alert_item layout
        View view = LayoutInflater.from(context).inflate(R.layout.alert_item, parent, false);
        return new AlertViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AlertViewHolder holder, int position) {
        Alert alert = alertList.get(position);

        // Format timestamp for display
        String time = new SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(new Date(alert.getTimestamp()));

        // Set Text Views
        holder.seniorIdTextView.setText("Senior ID: " + alert.getSeniorId().substring(0, 8) + "...");
        holder.timeTextView.setText("Time: " + time);
        holder.locationTextView.setText("Location: " + alert.getLocation());

        // 1. Resolve Button Click Listener
        holder.resolveButton.setOnClickListener(v -> resolveAlert(alert));

        // 2. View Map Button Click Listener
        holder.mapButton.setOnClickListener(v -> {
            // Launch MapActivity and pass the required location data
            Intent intent = new Intent(context, MapActivity.class);

            // Pass the location coordinates string
            intent.putExtra("LOCATION_COORDS", alert.getLocation());

            // Pass the senior ID for map marker title
            intent.putExtra("SENIOR_ID", alert.getSeniorId());

            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return alertList.size();
    }

    private void resolveAlert(Alert alert) {
        // Change alert status to "resolved" in Firebase
        FirebaseDatabase.getInstance().getReference("Alerts")
                .child(alert.getAlertId())
                .child("status")
                .setValue("resolved")
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(context, "Alert resolved successfully.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(context, "Failed to resolve alert.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    public static class AlertViewHolder extends RecyclerView.ViewHolder {
        TextView seniorIdTextView, timeTextView, locationTextView;
        Button resolveButton, mapButton;

        public AlertViewHolder(View itemView) {
            super(itemView);
            // Link UI elements from R.layout.alert_item
            seniorIdTextView = itemView.findViewById(R.id.text_senior_id);
            timeTextView = itemView.findViewById(R.id.text_time);
            locationTextView = itemView.findViewById(R.id.text_location);
            resolveButton = itemView.findViewById(R.id.btn_resolve);
            mapButton = itemView.findViewById(R.id.btn_map);
        }
    }
}