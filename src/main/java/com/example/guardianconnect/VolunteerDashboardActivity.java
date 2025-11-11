// VolunteerDashboardActivity.java
package com.example.guardianconnect;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.example.guardianconnect.SeniorStatusActivity;
public class VolunteerDashboardActivity extends AppCompatActivity {

    private Button btnStatus, btnViewAlerts, btnLogout, btnViewStatus;
    private DatabaseReference volunteerRef;
    private String currentStatus = "offline";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_volunteer_dashboard); // Create this XML layout

        btnStatus = findViewById(R.id.btn_volunteer_status);
        btnViewAlerts = findViewById(R.id.btn_view_alerts);
        btnLogout = findViewById(R.id.btn_logout);
        btnViewStatus = findViewById(R.id.btn_view_senior_status);

        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        volunteerRef = FirebaseDatabase.getInstance().getReference("Volunteers").child(userId);

        loadVolunteerStatus();

        btnStatus.setOnClickListener(v -> toggleVolunteerStatus());
        btnLogout.setOnClickListener(v -> logoutUser());

        btnViewAlerts.setOnClickListener(v -> {
            Intent intent = new Intent(VolunteerDashboardActivity.this, AlertsActivity.class);
            startActivity(intent);
        });

        btnViewStatus.setOnClickListener(v -> {
            Intent intent = new Intent(VolunteerDashboardActivity.this, SeniorStatusActivity.class);
            startActivity(intent);
        });
    }

    private void loadVolunteerStatus() {
        volunteerRef.child("status").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                String status = dataSnapshot.getValue(String.class);
                if (status != null) {
                    currentStatus = status;
                    updateStatusButton();
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Toast.makeText(VolunteerDashboardActivity.this, "Failed to load status.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void toggleVolunteerStatus() {
        String newStatus = currentStatus.equals("available") ? "offline" : "available";
        volunteerRef.child("status").setValue(newStatus)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        currentStatus = newStatus;
                        updateStatusButton();
                        Toast.makeText(VolunteerDashboardActivity.this, "Status updated to " + newStatus, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(VolunteerDashboardActivity.this, "Failed to update status.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateStatusButton() {
        if (currentStatus.equals("available")) {
            btnStatus.setText("Status: AVAILABLE (Click to Go Offline)");
        } else {
            btnStatus.setText("Status: OFFLINE (Click to Go Available)");
        }
    }

    private void logoutUser() {
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(VolunteerDashboardActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}