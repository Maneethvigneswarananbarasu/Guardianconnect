// WellnessCheckinsFragment.java
package com.example.guardianconnect;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class WellnessCheckinsFragment extends Fragment implements View.OnClickListener {

    private String seniorId;
    private TextView checkinMessage;
    private LinearLayout moodExcellent, moodGood, moodOkay, moodNotWell, moodEmergency;
    private RecyclerView checkinHistoryRecycler;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_wellness_checkins, container, false);

        // Safety check for current user
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(requireContext(), "User not logged in.", Toast.LENGTH_SHORT).show();
            return rootView;
        }
        seniorId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Link UI elements with safety checks
        checkinMessage = rootView.findViewById(R.id.text_checkin_message);

        // Linking all mood selectors
        moodExcellent = rootView.findViewById(R.id.mood_excellent);
        moodGood = rootView.findViewById(R.id.mood_good);
        moodOkay = rootView.findViewById(R.id.mood_okay);
        moodNotWell = rootView.findViewById(R.id.mood_not_well);
        moodEmergency = rootView.findViewById(R.id.mood_emergency);

        checkinHistoryRecycler = rootView.findViewById(R.id.checkin_history_recycler);

        // Set listeners for all mood buttons (with null checks)
        if (moodExcellent != null) moodExcellent.setOnClickListener(this);
        if (moodGood != null) moodGood.setOnClickListener(this);
        if (moodOkay != null) moodOkay.setOnClickListener(this);
        if (moodNotWell != null) moodNotWell.setOnClickListener(this);
        if (moodEmergency != null) moodEmergency.setOnClickListener(this);


        return rootView;
    }

    @Override
    public void onClick(View v) {
        String mood = "";

        int id = v.getId();
        if (id == R.id.mood_excellent) {
            mood = "Excellent";
        } else if (id == R.id.mood_good) {
            mood = "Good";
        } else if (id == R.id.mood_okay) {
            mood = "Okay";
        } else if (id == R.id.mood_not_well) {
            mood = "Not Well";
        } else if (id == R.id.mood_emergency) {
            mood = "EMERGENCY";
        }

        if (!mood.isEmpty()) {
            recordMoodCheckIn(mood);
        }
    }

    // FIX: Updates the Health Status in the Profiles node
    private void recordMoodCheckIn(String mood) {
        String seniorId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        Map<String, Object> checkinData = new HashMap<>();
        checkinData.put("timestamp", System.currentTimeMillis());
        checkinData.put("mood", mood);

        // 1. Record the full check-in history
        FirebaseDatabase.getInstance().getReference("CheckInHistory").child(seniorId)
                .push()
                .setValue(checkinData);

        // 2. Update the last check-in time (for daily check-in logic)
        FirebaseDatabase.getInstance().getReference("CheckIns").child(seniorId)
                .child("lastCheckInTime")
                .setValue(System.currentTimeMillis());

        // 3. FIX: Update the 'currentHealthStatus' in the Profiles node
        // This value is read by the SeniorDashboardFragment.java
        FirebaseDatabase.getInstance().getReference("Profiles").child(seniorId)
                .child("currentHealthStatus")
                .setValue(mood) // 👈 Sets the status to the selected mood!
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        if (checkinMessage != null) checkinMessage.setText("Status recorded: " + mood + "!");
                        Toast.makeText(requireContext(), "Wellness status updated to " + mood, Toast.LENGTH_SHORT).show();

                        // Navigate to SOS if emergency is selected
                        if (mood.equals("EMERGENCY") && requireActivity() instanceof MainActivity) {
                            ((MainActivity) requireActivity()).displayFragment(new EmergencySOSFragment());
                        }
                    } else {
                        Toast.makeText(requireContext(), "Failed to record status.", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}