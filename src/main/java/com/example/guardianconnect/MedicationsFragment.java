// MedicationsFragment.java
package com.example.guardianconnect;

import android.app.TimePickerDialog;
import android.os.Bundle;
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
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MedicationsFragment extends Fragment {

    private RecyclerView medicationsRecyclerView;
    private MedicationAdapter medicationAdapter;
    private List<Medication> medicationList;
    private Button btnAddMedicationList;
    private TextView textNoMedsStatus;
    private String seniorId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_medications, container, false);

        seniorId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Link UI elements
        medicationsRecyclerView = rootView.findViewById(R.id.medications_recycler_view_full);
        btnAddMedicationList = rootView.findViewById(R.id.btn_add_medication_list);
        textNoMedsStatus = rootView.findViewById(R.id.text_no_meds_status);

        // Setup RecyclerView
        medicationsRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        medicationList = new ArrayList<>();
        medicationAdapter = new MedicationAdapter(requireContext(), medicationList);
        medicationsRecyclerView.setAdapter(medicationAdapter);

        // Load data and set listeners
        loadMedications();
        btnAddMedicationList.setOnClickListener(v -> showAddMedicationDialog());

        return rootView;
    }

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

                        // Toggle visibility of the "No meds" message
                        if (medicationList.isEmpty()) {
                            textNoMedsStatus.setVisibility(View.VISIBLE);
                            medicationsRecyclerView.setVisibility(View.GONE);
                        } else {
                            textNoMedsStatus.setVisibility(View.GONE);
                            medicationsRecyclerView.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(requireContext(), "Failed to load medications.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- FIX: UPDATED THIS METHOD WITH TIME PICKER LOGIC ---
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
                                // Format time for 12-hour AM/PM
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
                        }, mHour, mMinute, false); // false = 12-hour format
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