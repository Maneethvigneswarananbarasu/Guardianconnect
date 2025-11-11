// AlertsActivity.java
package com.example.guardianconnect;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.os.Bundle;
import android.widget.Toast;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AlertsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AlertAdapter adapter;
    private List<Alert> alertList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alerts); // Create this XML layout

        recyclerView = findViewById(R.id.alerts_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        alertList = new ArrayList<>();
        adapter = new AlertAdapter(this, alertList);
        recyclerView.setAdapter(adapter);

        loadPendingAlerts();
    }

    private void loadPendingAlerts() {
        Query pendingAlertsQuery = FirebaseDatabase.getInstance().getReference("Alerts").orderByChild("status").equalTo("pending");

        pendingAlertsQuery.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                alertList.clear();
                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    Alert alert = postSnapshot.getValue(Alert.class);
                    if (alert != null) {
                        alert.setAlertId(postSnapshot.getKey());
                        alertList.add(alert);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AlertsActivity.this, "Failed to load alerts: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}