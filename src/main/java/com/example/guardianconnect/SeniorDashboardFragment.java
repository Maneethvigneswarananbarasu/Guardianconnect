// SeniorDashboardFragment.java
package com.example.guardianconnect;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent; // <-- NEEDED FOR CALL/SMS
import android.content.pm.PackageManager;
import android.location.Location; // <-- NEEDED FOR GPS
import android.net.Uri; // <-- NEEDED FOR CALL/SMS
import android.os.Bundle;
import android.telephony.SmsManager; // <-- NEEDED FOR SMS
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.location.FusedLocationProviderClient; // <-- NEEDED FOR GPS
import com.google.android.gms.location.LocationServices; // <-- NEEDED FOR GPS
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SeniorDashboardFragment extends Fragment {

    private Button btnSOS, btnCheckIn, btnAddMedicationMain;
    private TextView textLastCheckIn, textCheckinsToday, textMedicationsCount,
            textHealthStatus, textStreakDays, textWelcome, textCurrentTime;

    private FusedLocationProviderClient fusedLocationClient; // <-- GPS Client

    private static final int PERMISSION_REQUEST_CODE = 100; // Combined request code

    private String seniorId;
    private DatabaseReference seniorRef;

    // Variables to store emergency contacts (loaded on fragment start)
    private String emergencyContact1 = "N/A";
    private String emergencyContact2 = "N/A";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_senior_dashboard, container, false);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return rootView;
        }
        seniorId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        seniorRef = FirebaseDatabase.getInstance().getReference("Seniors").child(seniorId);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity()); // <-- Initialize GPS Client

        btnSOS = rootView.findViewById(R.id.btn_sos_alert);
        btnCheckIn = rootView.findViewById(R.id.btn_complete_checkin);
        btnAddMedicationMain = rootView.findViewById(R.id.btn_add_medication_main);

        textCheckinsToday = rootView.findViewById(R.id.text_checkins_today);
        textMedicationsCount = rootView.findViewById(R.id.text_medications_count);
        textLastCheckIn = rootView.findViewById(R.id.text_checkin_status_main);
        textHealthStatus = rootView.findViewById(R.id.text_health_status);
        textStreakDays = rootView.findViewById(R.id.text_streak_days);
        textWelcome = rootView.findViewById(R.id.text_welcome_time);
        textCurrentTime = rootView.findViewById(R.id.text_current_time);

        if (textWelcome != null) {
            textWelcome.setText("வணக்கம், Welcome!\nHow are you feeling today?");
        }

        loadEmergencyContacts(); // Load contacts on startup

        // FIX: The SOS button now triggers the instant alert sequence
        if (btnSOS != null) btnSOS.setOnClickListener(v -> checkPermissionsAndStartSOS());

        if (btnCheckIn != null) btnCheckIn.setOnClickListener(v -> recordDailyCheckIn());
        if (btnAddMedicationMain != null) btnAddMedicationMain.setOnClickListener(v -> showAddMedicationDialog());

        loadLastCheckInStatus();
        loadMedicationCount();
        loadHealthStatusAndStreak();
        updateCurrentTime();

        return rootView;
    }

    // --- EMERGENCY SOS CORE LOGIC ---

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

    private void checkPermissionsAndStartSOS() {
        // Check for ALL necessary permissions: Location, SMS, Call
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.SEND_SMS)
                        != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CALL_PHONE)
                        != PackageManager.PERMISSION_GRANTED) {

            // Request missing permissions
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.SEND_SMS,
                    Manifest.permission.CALL_PHONE
            }, PERMISSION_REQUEST_CODE);
        } else {
            startInstantSOS();
        }
    }

    private void startInstantSOS() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(requireContext(), "Location permission is required for SOS.", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(requireContext(), "Emergency Sequence Initiated...", Toast.LENGTH_LONG).show();

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(requireActivity(), location -> {
                    String locationString = "Unavailable/Last Known";
                    if (location != null) {
                        locationString = location.getLatitude() + "," + location.getLongitude();
                    }

                    // Immediately log to Firebase AND send SMS/Call
                    logAlertAndExecuteActions(locationString);
                });
    }

    private void logAlertAndExecuteActions(String locationString) {
        // 1. Log Alert to Firebase (for Volunteers/Admins)
        Map<String, Object> alert = new HashMap<>();
        alert.put("seniorId", seniorId);
        alert.put("timestamp", System.currentTimeMillis());
        alert.put("status", "pending");
        alert.put("location", locationString);
        alert.put("contact1", emergencyContact1);
        alert.put("contact2", emergencyContact2);

        FirebaseDatabase.getInstance().getReference("Alerts").push().setValue(alert)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // 2. Execute local actions
                        Toast.makeText(requireContext(), "Alert Logged! Notifying contacts...", Toast.LENGTH_SHORT).show();

                        if (!emergencyContact1.equals("N/A")) {
                            sendEmergencySMS(emergencyContact1, locationString);
                            makeEmergencyCall(emergencyContact1);
                        }
                        if (!emergencyContact2.equals("N/A")) {
                            sendEmergencySMS(emergencyContact2, locationString);
                        }
                    } else {
                        Toast.makeText(requireContext(), "Failed to log alert to server.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // New Helper: Sends SMS
    private void sendEmergencySMS(String phoneNumber, String location) {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            return; // Should be handled by main check
        }

        String message = "🚨 URGENT SOS 🚨\nLocation: " + location + "\nPlease check immediately!";

        try {
            SmsManager smsManager = SmsManager.getDefault();
            smsManager.sendTextMessage(phoneNumber, null, message, null, null);
            Toast.makeText(requireContext(), "SMS sent to " + phoneNumber, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(requireContext(), "SMS failed.", Toast.LENGTH_LONG).show();
        }
    }

    // New Helper: Initiates Emergency Call
    private void makeEmergencyCall(String phoneNumber) {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            return; // Should be handled by main check
        }

        // Use ACTION_CALL for direct call (Requires CALL_PHONE permission)
        Intent intent = new Intent(Intent.ACTION_CALL);
        intent.setData(Uri.parse("tel:" + phoneNumber));

        try {
            startActivity(intent);
        } catch (SecurityException e) {
            Toast.makeText(requireContext(), "Call failed. Grant CALL_PHONE permission.", Toast.LENGTH_LONG).show();
        }
    }

    // Handle Permission Results (Crucial for instant action)
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }

            if (allGranted) {
                startInstantSOS(); // If permissions are granted, start the sequence immediately
            } else {
                Toast.makeText(requireContext(), "Crucial permissions denied. SOS feature is limited.", Toast.LENGTH_LONG).show();
            }
        }
    }

    // --- END EMERGENCY SOS CORE LOGIC ---

    // --- TIME and DATA LOADING LOGIC (Kept for completeness) ---

    private void updateCurrentTime() {
        if (textCurrentTime != null) {
            String timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date());
            String dateFormat = new SimpleDateFormat("EEEE, MMM dd", Locale.getDefault()).format(new Date());
            textCurrentTime.setText(timeFormat + "\n" + dateFormat);
        }
    }

    private void loadHealthStatusAndStreak() {
        FirebaseDatabase.getInstance().getReference("Profiles").child(seniorId).child("currentHealthStatus")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String status = snapshot.getValue(String.class);
                        if (status != null && textHealthStatus != null) {
                            textHealthStatus.setText(status);
                        } else if (textHealthStatus != null) {
                            textHealthStatus.setText("Good");
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        if (textHealthStatus != null) textHealthStatus.setText("Error");
                    }
                });

        seniorRef.child("checkinStreak")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Long streak = snapshot.getValue(Long.class);
                        if (streak != null && textStreakDays != null) {
                            textStreakDays.setText(streak + " days");
                        } else if (textStreakDays != null) {
                            textStreakDays.setText("0 days");
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        if (textStreakDays != null) textStreakDays.setText("Err");
                    }
                });
    }

    private void loadLastCheckInStatus() {
        FirebaseDatabase.getInstance().getReference("CheckIns").child(seniorId)
                .child("lastCheckInTime")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Long timestamp = snapshot.getValue(Long.class);
                        boolean checkinExists = (timestamp != null && timestamp != 0L);

                        if (checkinExists) {
                            String timeStr = new SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(new Date(timestamp));
                            if (textLastCheckIn != null) textLastCheckIn.setText("Last check-in: " + timeStr);

                            if (isCheckInToday(timestamp)) {
                                if (textCheckinsToday != null) textCheckinsToday.setText("1");
                                if (textLastCheckIn != null) textLastCheckIn.setText("Check-in complete!");
                                if (btnCheckIn != null) btnCheckIn.setVisibility(View.GONE);
                            } else {
                                if (textCheckinsToday != null) textCheckinsToday.setText("0");
                                if (btnCheckIn != null) btnCheckIn.setVisibility(View.VISIBLE);
                            }

                        } else {
                            if (textLastCheckIn != null) textLastCheckIn.setText("No check-ins recorded yet.");
                            if (textCheckinsToday != null) textCheckinsToday.setText("0");
                            if (btnCheckIn != null) btnCheckIn.setVisibility(View.VISIBLE);
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(requireContext(), "Error loading check-in status.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private boolean isCheckInToday(long timestamp) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        return fmt.format(new Date()).equals(fmt.format(new Date(timestamp)));
    }


    private void recordDailyCheckIn() {
        long currentTime = System.currentTimeMillis();

        FirebaseDatabase.getInstance().getReference("CheckIns").child(seniorId)
                .child("lastCheckInTime")
                .setValue(currentTime)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(requireContext(), "Daily Check-in Recorded!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Check-in failed.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void loadMedicationCount() {
        FirebaseDatabase.getInstance().getReference("Medications").child(seniorId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        long count = snapshot.getChildrenCount();
                        if (textMedicationsCount != null) textMedicationsCount.setText(String.valueOf(count));
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        if (textMedicationsCount != null) textMedicationsCount.setText("Error");
                    }
                });
    }

    private void showAddMedicationDialog() {
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(requireContext());
        LayoutInflater inflater = getLayoutInflater();
        final View dialogView = inflater.inflate(R.layout.dialog_add_medication, null);
        dialogBuilder.setView(dialogView);

        final EditText editName = dialogView.findViewById(R.id.edit_med_name);
        final EditText editSchedule = dialogView.findViewById(R.id.edit_med_schedule);
        final EditText editDosage = dialogView.findViewById(R.id.edit_med_dosage);
        final Button btnSave = dialogView.findViewById(R.id.btn_save_med);

        editSchedule.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final Calendar c = Calendar.getInstance();
                int mHour = c.get(Calendar.HOUR_OF_DAY);
                int mMinute = c.get(Calendar.MINUTE);

                TimePickerDialog timePickerDialog = new TimePickerDialog(requireContext(),
                        new TimePickerDialog.OnTimeSetListener() {
                            @Override
                            public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                                String amPm;
                                if (hourOfDay >= 12) {
                                    amPm = "PM";
                                    if (hourOfDay > 12) hourOfDay -= 12;
                                } else {
                                    amPm = "AM";
                                    if (hourOfDay == 0) hourOfDay = 12;
                                }
                                String minuteStr = String.format(Locale.getDefault(), "%02d", minute);
                                String time = hourOfDay + ":" + minuteStr + " " + amPm;
                                editSchedule.setText(time);
                            }
                        }, mHour, mMinute, false);
                timePickerDialog.show();
            }
        });

        final AlertDialog alertDialog = dialogBuilder.create();
        alertDialog.show();

        btnSave.setOnClickListener(v -> {
            String name = editName.getText().toString().trim();
            String schedule = editSchedule.getText().toString().trim();
            String dosage = editDosage.getText().toString().trim();

            if (TextUtils.isEmpty(name) || TextUtils.isEmpty(schedule) || TextUtils.isEmpty(dosage)) {
                Toast.makeText(requireContext(), "Please fill all fields.", Toast.LENGTH_SHORT).show();
                return;
            }

            Medication newMed = new Medication(name, schedule, dosage);

            FirebaseDatabase.getInstance().getReference("Medications")
                    .child(seniorId)
                    .push()
                    .setValue(newMed)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(requireContext(), "Medication added!", Toast.LENGTH_SHORT).show();
                            alertDialog.dismiss();
                        } else {
                            Toast.makeText(requireContext(), "Failed to add medication.", Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }
}