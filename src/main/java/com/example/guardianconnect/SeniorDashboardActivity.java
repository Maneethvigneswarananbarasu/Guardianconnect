
package com.example.guardianconnect;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SeniorDashboardActivity extends AppCompatActivity {

    private Button btnSOS, btnLogout, btnCheckIn, btnAddMedication;
    private TextView textLastCheckIn;
    private RecyclerView medicationRecyclerView;
    private MedicationAdapter medicationAdapter;
    private List<Medication> medicationList;

    private FusedLocationProviderClient fusedLocationClient;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;
    private String seniorId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_senior_dashboard); // Create this XML layout

        seniorId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        btnSOS = findViewById(R.id.btn_sos_alert);
        btnLogout = findViewById(R.id.btn_logout);
        btnCheckIn = findViewById(R.id.btn_daily_checkin);
        textLastCheckIn = findViewById(R.id.text_last_checkin);
        btnAddMedication = findViewById(R.id.btn_add_medication);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Medication RecyclerView Setup
        medicationRecyclerView = findViewById(R.id.medication_recycler_view);
        medicationRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        medicationList = new ArrayList<>();
        medicationAdapter = new MedicationAdapter(this, medicationList);
        medicationRecyclerView.setAdapter(medicationAdapter);


        // Listeners
        btnSOS.setOnClickListener(v -> checkLocationPermissionAndSendSOS());
        btnLogout.setOnClickListener(v -> logoutUser());
        btnCheckIn.setOnClickListener(v -> recordDailyCheckIn());
        btnAddMedication.setOnClickListener(v -> showAddMedicationDialog());

        // Load data on startup
        loadLastCheckInStatus();
        loadMedications();
    }

    // --- LOCATION AND SOS ---

    private void checkLocationPermissionAndSendSOS() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            getLastKnownLocation();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getLastKnownLocation();
            } else {
                Toast.makeText(this, "Location permission is required to send an SOS alert.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void getLastKnownLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Location access denied.", Toast.LENGTH_SHORT).show();
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, new OnSuccessListener<Location>() {
                    @Override
                    public void onSuccess(Location location) {
                        String locationString = "Unavailable/Last Known";
                        if (location != null) {
                            locationString = location.getLatitude() + "," + location.getLongitude();
                        }
                        sendSOSAlert(locationString);
                    }
                });
    }

    private void sendSOSAlert(String locationString) {
        Map<String, Object> alert = new HashMap<>();
        alert.put("seniorId", seniorId);
        alert.put("timestamp", System.currentTimeMillis());
        alert.put("status", "pending");
        alert.put("location", locationString);

        FirebaseDatabase.getInstance().getReference("Alerts").push().setValue(alert)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Emergency SOS Alert Sent from " + locationString + "!", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "Failed to send alert: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- DAILY CHECK-IN ---

    private void loadLastCheckInStatus() {
        FirebaseDatabase.getInstance().getReference("CheckIns").child(seniorId)
                .child("lastCheckInTime")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Long timestamp = snapshot.getValue(Long.class);
                        if (timestamp != null) {
                            String timeStr = new SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(new Date(timestamp));
                            textLastCheckIn.setText("Last Check-in: " + timeStr);
                        } else {
                            textLastCheckIn.setText("Last Check-in: Never");
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) { /* Handle error */ }
                });
    }

    private void recordDailyCheckIn() {
        long currentTime = System.currentTimeMillis();

        FirebaseDatabase.getInstance().getReference("CheckIns").child(seniorId)
                .child("lastCheckInTime")
                .setValue(currentTime)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Daily Check-in Recorded!", Toast.LENGTH_SHORT).show();
                        loadLastCheckInStatus();
                    } else {
                        Toast.makeText(this, "Check-in failed.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- MEDICATION REMINDERS ---

    private void loadMedications() {
        FirebaseDatabase.getInstance().getReference("Medications").child(seniorId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        medicationList.clear();
                        for (DataSnapshot medSnap : snapshot.getChildren()) {
                            Medication med = medSnap.getValue(Medication.class);
                            if (med != null) {
                                med.setMedicationId(medSnap.getKey());
                                medicationList.add(med);
                            }
                        }
                        medicationAdapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(SeniorDashboardActivity.this, "Failed to load medications.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showAddMedicationDialog() {
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(this);
        LayoutInflater inflater = this.getLayoutInflater();
        final View dialogView = inflater.inflate(R.layout.dialog_add_medication, null); // Create this XML layout
        dialogBuilder.setView(dialogView);

        final EditText editName = dialogView.findViewById(R.id.edit_med_name);
        final EditText editSchedule = dialogView.findViewById(R.id.edit_med_schedule);
        final EditText editDosage = dialogView.findViewById(R.id.edit_med_dosage);
        final Button btnSave = dialogView.findViewById(R.id.btn_save_med);

        final AlertDialog alertDialog = dialogBuilder.create();
        alertDialog.show();

        btnSave.setOnClickListener(v -> {
            String name = editName.getText().toString().trim();
            String schedule = editSchedule.getText().toString().trim();
            String dosage = editDosage.getText().toString().trim();

            if (TextUtils.isEmpty(name) || TextUtils.isEmpty(schedule) || TextUtils.isEmpty(dosage)) {
                Toast.makeText(this, "Please fill all fields.", Toast.LENGTH_SHORT).show();
                return;
            }

            Medication newMed = new Medication(name, schedule, dosage);

            FirebaseDatabase.getInstance().getReference("Medications")
                    .child(seniorId)
                    .push()
                    .setValue(newMed)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this, "Medication added!", Toast.LENGTH_SHORT).show();
                            alertDialog.dismiss();
                        } else {
                            Toast.makeText(this, "Failed to add medication.", Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    // --- LOGOUT ---

    private void logoutUser() {
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(SeniorDashboardActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}