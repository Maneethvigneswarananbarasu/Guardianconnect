// ProfileFragment.java
package com.example.guardianconnect;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private EditText editFullName, editAge, editPhoneNumber, editBloodGroup, editAddress,
            editPreferredLanguage, editMedicalConditions, editAllergies;
    private Button btnEditProfile;
    private DatabaseReference profileRef;
    private String seniorId;
    private boolean isEditing = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_profile, container, false);

        seniorId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        profileRef = FirebaseDatabase.getInstance().getReference("Profiles").child(seniorId);

        // Link UI elements
        editFullName = rootView.findViewById(R.id.edit_full_name);
        editAge = rootView.findViewById(R.id.edit_age);
        editPhoneNumber = rootView.findViewById(R.id.edit_phone_number);
        editBloodGroup = rootView.findViewById(R.id.edit_blood_group);
        editAddress = rootView.findViewById(R.id.edit_address);
        editPreferredLanguage = rootView.findViewById(R.id.edit_preferred_language);
        editMedicalConditions = rootView.findViewById(R.id.edit_medical_conditions);
        editAllergies = rootView.findViewById(R.id.edit_allergies);
        btnEditProfile = rootView.findViewById(R.id.btn_edit_profile);

        // Initial setup: Disable all fields
        setFieldsEnabled(false);

        // Load existing profile data
        loadProfileData();

        btnEditProfile.setOnClickListener(v -> toggleEditMode());

        return rootView;
    }

    private void setFieldsEnabled(boolean enabled) {
        editFullName.setEnabled(enabled);
        editAge.setEnabled(enabled);
        editPhoneNumber.setEnabled(enabled);
        editBloodGroup.setEnabled(enabled);
        editAddress.setEnabled(enabled);
        editPreferredLanguage.setEnabled(enabled);
        editMedicalConditions.setEnabled(enabled);
        editAllergies.setEnabled(enabled);
    }

    private void toggleEditMode() {
        if (!isEditing) {
            // Enter Edit Mode
            isEditing = true;
            setFieldsEnabled(true);
            btnEditProfile.setText("Save Profile");
            Toast.makeText(requireContext(), "Editing mode enabled.", Toast.LENGTH_SHORT).show();
        } else {
            // Save Profile Data
            saveProfileData();
            isEditing = false;
            setFieldsEnabled(false);
            btnEditProfile.setText("Edit Profile");
        }
    }

    private void loadProfileData() {
        profileRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Populate fields if data exists
                    editFullName.setText(snapshot.child("fullName").getValue(String.class));
                    editAge.setText(snapshot.child("age").getValue(String.class));
                    editPhoneNumber.setText(snapshot.child("phoneNumber").getValue(String.class));
                    editBloodGroup.setText(snapshot.child("bloodGroup").getValue(String.class));
                    editAddress.setText(snapshot.child("address").getValue(String.class));
                    editPreferredLanguage.setText(snapshot.child("preferredLanguage").getValue(String.class));
                    editMedicalConditions.setText(snapshot.child("medicalConditions").getValue(String.class));
                    editAllergies.setText(snapshot.child("allergies").getValue(String.class));
                } else {
                    Toast.makeText(requireContext(), "No profile found. Tap 'Edit Profile' to start.", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(requireContext(), "Failed to load profile.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveProfileData() {
        Map<String, Object> profile = new HashMap<>();
        profile.put("fullName", editFullName.getText().toString().trim());
        profile.put("age", editAge.getText().toString().trim());
        profile.put("phoneNumber", editPhoneNumber.getText().toString().trim());
        profile.put("bloodGroup", editBloodGroup.getText().toString().trim());
        profile.put("address", editAddress.getText().toString().trim());
        profile.put("preferredLanguage", editPreferredLanguage.getText().toString().trim());
        profile.put("medicalConditions", editMedicalConditions.getText().toString().trim());
        profile.put("allergies", editAllergies.getText().toString().trim());

        profileRef.setValue(profile)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(requireContext(), "Profile updated successfully!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Save failed.", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}