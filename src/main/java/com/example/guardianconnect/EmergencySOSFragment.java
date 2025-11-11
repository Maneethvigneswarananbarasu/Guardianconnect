// EmergencySOSFragment.java
package com.example.guardianconnect;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri; // Make sure this is imported
import android.os.Bundle;
import android.telephony.SmsManager; // <-- NEW: Required for SMS
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class EmergencySOSFragment extends Fragment {

    private Button btnSOSAlert;
    private CardView cardCallAmbulance, cardCallPolice;
    private FusedLocationProviderClient fusedLocationClient;

    // Permission Request Codes
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;
    private static final int SMS_PERMISSION_REQUEST_CODE = 200; // New code for SMS
    private static final int CALL_PERMISSION_REQUEST_CODE = 201; // New code for Call

    private String seniorId;

    // Variables to store emergency contacts (using the path from your registration code)
    private String emergencyContact1 = "N/A";
    private String emergencyContact2 = "N/A";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_emergency_sos, container, false);

        seniorId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        btnSOSAlert = rootView.findViewById(R.id.btn_sos_alert_full);
        cardCallAmbulance = rootView.findViewById(R.id.card_call_ambulance);
        cardCallPolice = rootView.findViewById(R.id.card_call_police);

        loadEmergencyContacts();

        // Listeners
        btnSOSAlert.setOnClickListener(v -> checkLocationPermissionAndSendSOS());
        cardCallAmbulance.setOnClickListener(v -> checkAndMakeCall("108"));
        cardCallPolice.setOnClickListener(v -> checkAndMakeCall("100"));

        return rootView;
    }

    // Load emergency contacts from Firebase (using the structure from RegisterActivity)
    private void loadEmergencyContacts() {
        DatabaseReference contactsRef = FirebaseDatabase.getInstance().getReference("Profiles")
                .child(seniorId).child("EmergencyContacts");

        contactsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    emergencyContact1 = snapshot.child("contact1").getValue(String.class);
                    emergencyContact2 = snapshot.child("contact2").getValue(String.class);
                    if (emergencyContact1 == null) emergencyContact1 = "N/A";
                    if (emergencyContact2 == null) emergencyContact2 = "N/A";
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(requireContext(), "Failed to load emergency contacts.", Toast.LENGTH_SHORT).show();
            }
        });
    }


    // --- SOS/GPS LOGIC (Modified to combine checks) ---

    private void checkLocationPermissionAndSendSOS() {
        // We now check for ALL permissions needed for the SOS function
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.SEND_SMS)
                        != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CALL_PHONE)
                        != PackageManager.PERMISSION_GRANTED) {

            // Request necessary permissions if any are missing
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.SEND_SMS,
                    Manifest.permission.CALL_PHONE
            }, LOCATION_PERMISSION_REQUEST_CODE); // Reusing the main request code
        } else {
            getLastKnownLocation();
        }
    }


    private void getLastKnownLocation() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(requireContext(), "Location access denied.", Toast.LENGTH_SHORT).show();
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(requireActivity(), location -> {
                    String locationString = "Unavailable/Last Known";
                    if (location != null) {
                        locationString = location.getLatitude() + "," + location.getLongitude();
                    }
                    sendSOSAlert(locationString); // Proceed to send alert
                });
    }

    // --- MAIN SOS EXECUTION METHOD ---
    private void sendSOSAlert(String locationString) {
        // 1. Prepare Alert data for Firebase
        Map<String, Object> alert = new HashMap<>();
        alert.put("seniorId", seniorId);
        alert.put("timestamp", System.currentTimeMillis());
        alert.put("status", "pending");
        alert.put("location", locationString);
        alert.put("contact1", emergencyContact1);
        alert.put("contact2", emergencyContact2);

        DatabaseReference alertsRef = FirebaseDatabase.getInstance().getReference("Alerts");

        // 2. Upload alert to Firebase (for Volunteers/Admins)
        alertsRef.push().setValue(alert)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(requireContext(), "Emergency SOS Alert Logged!", Toast.LENGTH_SHORT).show();

                        // 3. FIX: Send SMS and make Call locally

                        // We target the primary contact for SMS and call
                        if (!emergencyContact1.equals("N/A")) {
                            sendEmergencySMS(emergencyContact1, locationString);
                            makeEmergencyCall(emergencyContact1);
                        } else {
                            Toast.makeText(requireContext(), "No primary emergency contact found!", Toast.LENGTH_SHORT).show();
                        }

                    } else {
                        Toast.makeText(requireContext(), "Failed to log alert.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- NEW HELPER METHOD: Sends programmatic SMS ---
    private void sendEmergencySMS(String phoneNumber, String location) {
        // Permission check is handled in checkLocationPermissionAndSendSOS()
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(requireContext(), "SMS permission denied. Cannot send text.", Toast.LENGTH_LONG).show();
            return;
        }

        String message = "🚨 SOS ALERT 🚨\nLocation: " + location + "\nNeeds immediate help! Please call. (Sent via GuardianConnect)";

        try {
            // Note: This method may be silently blocked on newer Android versions (11+)
            // if the app is not the default SMS app.
            SmsManager smsManager = SmsManager.getDefault();
            smsManager.sendTextMessage(phoneNumber, null, message, null, null);
            Toast.makeText(requireContext(), "SMS sent to " + phoneNumber, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(requireContext(), "SMS failed. Please check the number format.", Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    // --- NEW HELPER METHOD: Initiates Emergency Call ---
    private void makeEmergencyCall(String phoneNumber) {
        // Permission check is handled in checkLocationPermissionAndSendSOS()
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(requireContext(), "Call permission denied. Cannot auto-call.", Toast.LENGTH_LONG).show();
            return;
        }

        // Use ACTION_CALL for direct call (Requires CALL_PHONE permission)
        Intent intent = new Intent(Intent.ACTION_CALL);
        intent.setData(Uri.parse("tel:" + phoneNumber));

        try {
            startActivity(intent);
        } catch (SecurityException e) {
            // This catches the case where permission was denied but not caught above
            Toast.makeText(requireContext(), "Security Error: Call failed. Grant CALL_PHONE permission.", Toast.LENGTH_LONG).show();
        }
    }

    // --- HELPLINE CALLING LOGIC (For 108/100 Cards - Unchanged) ---

    private void checkAndMakeCall(String number) {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(new String[]{Manifest.permission.CALL_PHONE}, CALL_PERMISSION_REQUEST_CODE);
        } else {
            makeCall(number);
        }
    }

    private void makeCall(String number) {
        Intent intent = new Intent(Intent.ACTION_CALL);
        intent.setData(Uri.parse("tel:" + number));
        startActivity(intent);
    }

    // --- PERMISSIONS RESULT HANDLING ---

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            // Check if ALL permissions were granted
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }

            if (allGranted) {
                getLastKnownLocation(); // If granted, re-try the SOS
            } else {
                Toast.makeText(requireContext(), "Crucial permissions (Location, SMS, Call) denied. SOS feature is limited.", Toast.LENGTH_LONG).show();
            }
        }
        // Note: Individual SMS/CALL codes (200, 201) are no longer strictly needed
        // as they are combined into the main request code (100).
    }
}