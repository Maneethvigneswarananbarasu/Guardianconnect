// VolunteerDashboardFragment.java
package com.example.guardianconnect;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class VolunteerDashboardFragment extends Fragment {

    private Button btnStatusToggle;
    private TextView textStatusMessage, textActiveVolunteers, textTotalCheckins, textActiveEmergencies;
    // Added TextView for Response Rate as requested
    private TextView textResponseRate;
    private DatabaseReference volunteerRef;
    private String currentUserId;
    private String currentStatus = "offline";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_volunteer_dashboard, container, false);

        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        volunteerRef = FirebaseDatabase.getInstance().getReference("Volunteers").child(currentUserId);

        // Link UI
        btnStatusToggle = rootView.findViewById(R.id.btn_volunteer_status_toggle);
        textStatusMessage = rootView.findViewById(R.id.text_volunteer_status_message);
        textActiveVolunteers = rootView.findViewById(R.id.text_active_volunteers);
        textTotalCheckins = rootView.findViewById(R.id.text_total_checkins);
        textActiveEmergencies = rootView.findViewById(R.id.text_active_emergencies);
        // Link new TextView
        textResponseRate = rootView.findViewById(R.id.text_response_rate);

        loadVolunteerStatus();
        // Changed to real-time listener for constant monitoring
        loadMetricsRealtime();

        btnStatusToggle.setOnClickListener(v -> toggleVolunteerStatus());

        return rootView;
    }

    // --- STATUS TOGGLE LOGIC (Unchanged) ---

    private void loadVolunteerStatus() {
        volunteerRef.child("status").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                String status = dataSnapshot.getValue(String.class);
                if (status != null) {
                    currentStatus = status;
                    updateStatusUI();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(requireContext(), "Failed to load status.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void toggleVolunteerStatus() {
        String newStatus = currentStatus.equals("available") ? "offline" : "available";
        volunteerRef.child("status").setValue(newStatus)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(requireContext(), "Status updated to " + newStatus, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Failed to update status.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateStatusUI() {
        if ("available".equals(currentStatus)) {
            textStatusMessage.setText("Active & Safe");
            // NOTE: R.color.color_checkin_green must exist
            textStatusMessage.setTextColor(ContextCompat.getColor(requireContext(), R.color.color_checkin_green));
            btnStatusToggle.setText("Go Offline");
            // NOTE: R.color.color_checkin_green must exist
            btnStatusToggle.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.color_checkin_green));
        } else {
            textStatusMessage.setText("Offline");
            // NOTE: R.color.color_text_dark must exist
            textStatusMessage.setTextColor(ContextCompat.getColor(requireContext(), R.color.color_text_dark));
            btnStatusToggle.setText("Go Available");
            // NOTE: R.color.colorPrimary must exist
            btnStatusToggle.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.colorPrimary));
        }
    }

    // --- METRICS LOADING LOGIC (Updated to Real-time) ---

    private void loadMetricsRealtime() {
        DatabaseReference rootRef = FirebaseDatabase.getInstance().getReference();

        // 1. Count Active Volunteers (Real-time)
        rootRef.child("Volunteers").orderByChild("status").equalTo("available")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        // FIX: Checks for 'available' status. If the query returns 0,
                        // verify that volunteers have 'status: available' in Firebase.
                        textActiveVolunteers.setText(String.valueOf(snapshot.getChildrenCount()));
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });

        // 2. Count Total Check-ins (Real-time)
        rootRef.child("CheckIns").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                // This counts the number of senior UIDs in the CheckIns node.
                textTotalCheckins.setText(String.valueOf(snapshot.getChildrenCount()));
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        // 3. Count Active Emergencies (Real-time)
        rootRef.child("Alerts").orderByChild("status").equalTo("pending")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        textActiveEmergencies.setText(String.valueOf(snapshot.getChildrenCount()));

                        // NOTE: Response rate is a placeholder unless you implement complex logic.
                        // We will set it statically here since you requested 98.
                        textResponseRate.setText("98%");
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }
}