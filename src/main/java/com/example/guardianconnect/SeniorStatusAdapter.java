// SeniorStatusAdapter.java

package com.example.guardianconnect;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

// --- FIXES ARE BELOW ---
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
// -----------------------

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SeniorStatusAdapter extends RecyclerView.Adapter<SeniorStatusAdapter.StatusViewHolder> {
// ... rest of the code

    private Context context; // Need Context for dialogs
    private List<SeniorStatus> statusList;

    public SeniorStatusAdapter(Context context, List<SeniorStatus> statusList) {
        this.context = context;
        this.statusList = statusList;
    }

    @NonNull
    @Override
    public StatusViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Create this XML layout: R.layout.status_item
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.status_item, parent, false);
        return new StatusViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StatusViewHolder holder, int position) {
        SeniorStatus status = statusList.get(position);

        holder.seniorIdTextView.setText("Senior ID: " + status.getSeniorId().substring(0, 8) + "...");

        // --- Existing Check-in Status Logic ---
        if (status.getLastCheckInTime() == 0) {
            holder.statusTextView.setText("Status: N/A");
            holder.statusTextView.setTextColor(Color.GRAY);
            holder.timeTextView.setText("Last Check-in: Never");
        } else {
            String timeStr = new SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(new Date(status.getLastCheckInTime()));
            holder.timeTextView.setText("Last Check-in: " + timeStr);

            if (status.isOverdue()) {
                holder.statusTextView.setText("OVERDUE");
                holder.statusTextView.setTextColor(Color.parseColor("#FF6F00")); // Orange
            } else {
                holder.statusTextView.setText("OKAY");
                holder.statusTextView.setTextColor(Color.parseColor("#388E3C")); // Dark Green
            }
        }

        // --- NEW Button Listener ---
        holder.viewMedsButton.setOnClickListener(v -> showMedicationDialog(status.getSeniorId()));
    }

    @Override
    public int getItemCount() {
        return statusList.size();
    }

    // --- NEW METHOD: Show Medication Dialog ---
    private void showMedicationDialog(String seniorId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Medications for Senior ID: " + seniorId.substring(0, 8) + "...");

        final TextView medicationDetails = new TextView(context);
        medicationDetails.setPadding(30, 30, 30, 30);
        medicationDetails.setText("Loading medications...");
        builder.setView(medicationDetails);

        builder.setPositiveButton("Close", (dialog, which) -> dialog.dismiss());
        final AlertDialog dialog = builder.create();
        dialog.show();

        // Fetch Medications from Firebase
        FirebaseDatabase.getInstance().getReference("Medications").child(seniorId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        StringBuilder sb = new StringBuilder();
                        if (snapshot.exists() && snapshot.getChildrenCount() > 0) {
                            for (DataSnapshot medSnap : snapshot.getChildren()) {
                                Medication med = medSnap.getValue(Medication.class);
                                if (med != null) {
                                    sb.append("• ").append(med.getName()).append(":\n")
                                            .append("  - Dose: ").append(med.getDosage()).append("\n")
                                            .append("  - Schedule: ").append(med.getSchedule()).append("\n\n");
                                }
                            }
                            medicationDetails.setText(sb.toString().trim());
                        } else {
                            medicationDetails.setText("No medications have been listed for this senior.");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        medicationDetails.setText("Failed to load medications: " + error.getMessage());
                    }
                });
    }


    public static class StatusViewHolder extends RecyclerView.ViewHolder {
        TextView seniorIdTextView, timeTextView, statusTextView;
        Button viewMedsButton; // NEW UI Element

        public StatusViewHolder(View itemView) {
            super(itemView);
            seniorIdTextView = itemView.findViewById(R.id.text_senior_profile_id);
            timeTextView = itemView.findViewById(R.id.text_checkin_time);
            statusTextView = itemView.findViewById(R.id.text_checkin_status);
            viewMedsButton = itemView.findViewById(R.id.btn_view_meds); // Link new button ID
        }
    }
}