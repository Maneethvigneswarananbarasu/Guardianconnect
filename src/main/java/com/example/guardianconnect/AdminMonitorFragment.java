// AdminMonitorFragment.java
package com.example.guardianconnect;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager; // NEEDED
import androidx.recyclerview.widget.RecyclerView; // NEEDED

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminMonitorFragment extends Fragment {

    private TextView textRegisteredSeniors, textPendingAlerts, textTodaysCheckins;
    private RecyclerView recyclerPendingAlerts, recyclerRecentCheckins; // NEW

    // Adapters and Lists
    private AlertAdapter alertAdapter;
    private List<Alert> alertList;
    private SeniorStatusAdapter checkinAdapter; // Reusing SeniorStatusAdapter
    private List<SeniorStatus> checkinList; // Using SeniorStatus to represent recent checkins

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_admin_monitor, container, false);

        // Link UI
        textRegisteredSeniors = rootView.findViewById(R.id.text_admin_registered_seniors);
        textPendingAlerts = rootView.findViewById(R.id.text_admin_pending_alerts);
        textTodaysCheckins = rootView.findViewById(R.id.text_admin_todays_checkins);

        recyclerPendingAlerts = rootView.findViewById(R.id.recycler_pending_alerts_admin); // NEW
        recyclerRecentCheckins = rootView.findViewById(R.id.recycler_recent_checkins_admin); // NEW

        // 1. Setup Pending Alerts RecyclerView
        recyclerPendingAlerts.setLayoutManager(new LinearLayoutManager(requireContext()));
        alertList = new ArrayList<>();
        alertAdapter = new AlertAdapter(requireContext(), alertList);
        recyclerPendingAlerts.setAdapter(alertAdapter);

        // 2. Setup Recent Check-ins RecyclerView
        recyclerRecentCheckins.setLayoutManager(new LinearLayoutManager(requireContext()));
        checkinList = new ArrayList<>();
        // NOTE: If SeniorStatusAdapter is not designed for check-in history, a new CheckinAdapter might be needed.
        // For now, we assume it can display senior ID and time.
        checkinAdapter = new SeniorStatusAdapter(requireContext(), checkinList);
        recyclerRecentCheckins.setAdapter(checkinAdapter);

        loadAdminMetrics();
        loadPendingAlertsList();
        loadRecentCheckinsList();

        return rootView;
    }

    private void loadAdminMetrics() {
        // 1. Registered Seniors Count
        FirebaseDatabase.getInstance().getReference("Users").orderByChild("role").equalTo("senior")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        textRegisteredSeniors.setText(String.valueOf(snapshot.getChildrenCount()));
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        textRegisteredSeniors.setText("Err");
                    }
                });

        // 2. Pending Alerts Count (Real-time update)
        FirebaseDatabase.getInstance().getReference("Alerts").orderByChild("status").equalTo("pending")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        textPendingAlerts.setText(String.valueOf(snapshot.getChildrenCount()));
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        textPendingAlerts.setText("Err");
                    }
                });

        // 3. Today's Check-ins Count
        FirebaseDatabase.getInstance().getReference("CheckIns")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        long todayCount = 0;
                        for (DataSnapshot checkinSnap : snapshot.getChildren()) {
                            Long timestamp = checkinSnap.child("lastCheckInTime").getValue(Long.class);
                            if (timestamp != null && isSameDay(timestamp)) {
                                todayCount++;
                            }
                        }
                        textTodaysCheckins.setText(String.valueOf(todayCount));
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        textTodaysCheckins.setText("Err");
                    }
                });
    }

    // FIX: Load actual pending alerts into the RecyclerView
    private void loadPendingAlertsList() {
        FirebaseDatabase.getInstance().getReference("Alerts").orderByChild("status").equalTo("pending")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        alertList.clear();
                        for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                            Alert alert = postSnapshot.getValue(Alert.class);
                            if (alert != null) {
                                alert.setAlertId(postSnapshot.getKey());
                                alertList.add(0, alert); // Add to beginning for latest first
                            }
                        }
                        alertAdapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(requireContext(), "Failed to load alerts: " + error.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    // FIX: Load recent check-ins into the RecyclerView
    private void loadRecentCheckinsList() {
        FirebaseDatabase.getInstance().getReference("CheckIns")
                .limitToLast(10) // Only fetch the last 10 entries for performance
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        checkinList.clear();
                        List<SeniorStatus> tempCheckins = new ArrayList<>();

                        for (DataSnapshot checkinSnap : snapshot.getChildren()) {
                            String seniorId = checkinSnap.getKey();
                            Long timestamp = checkinSnap.child("lastCheckInTime").getValue(Long.class);

                            if (timestamp != null && timestamp > 0) {
                                tempCheckins.add(new SeniorStatus(seniorId, timestamp));
                            }
                        }

                        // Sort by timestamp (newest first)
                        Collections.sort(tempCheckins, (s1, s2) -> Long.compare(s2.getLastCheckInTime(), s1.getLastCheckInTime()));

                        checkinList.addAll(tempCheckins);
                        checkinAdapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(requireContext(), "Failed to load check-ins.", Toast.LENGTH_SHORT).show();
                    }
                });
    }


    private boolean isSameDay(long timestamp) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        return fmt.format(new Date()).equals(fmt.format(new Date(timestamp)));
    }
}