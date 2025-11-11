// MedicationAdapter.java
package com.example.guardianconnect;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast; // ADDED TO RESOLVE TOAST ISSUE

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

import java.util.List;

public class MedicationAdapter extends RecyclerView.Adapter<MedicationAdapter.MedicationViewHolder> {

    private Context context;
    private List<Medication> medicationList;
    private String seniorId;

    public MedicationAdapter(Context context, List<Medication> medicationList) {
        this.context = context;
        this.medicationList = medicationList;
        this.seniorId = FirebaseAuth.getInstance().getCurrentUser().getUid();
    }

    @NonNull
    @Override
    public MedicationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.medication_item, parent, false); // Create this XML layout
        return new MedicationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MedicationViewHolder holder, int position) {
        Medication med = medicationList.get(position);

        holder.nameTextView.setText("Med: " + med.getName());
        holder.scheduleTextView.setText("Schedule: " + med.getSchedule());
        holder.dosageTextView.setText("Dose: " + med.getDosage());

        // Delete/remove action on long press
        holder.itemView.setOnLongClickListener(v -> {
            deleteMedication(med, med.getMedicationId(), position);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return medicationList.size();
    }

    private void deleteMedication(Medication med, String medicationId, int position) { // NEW
        FirebaseDatabase.getInstance().getReference("Medications")
                .child(seniorId)
                .child(medicationId)
                .removeValue()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Use med.getName() which is now available
                        Toast.makeText(context, med.getName() + " removed.", Toast.LENGTH_SHORT).show();
                        medicationList.remove(position);
                        notifyItemRemoved(position);
                    } else {
                        Toast.makeText(context, "Failed to remove medication.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    public static class MedicationViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView, scheduleTextView, dosageTextView;

        public MedicationViewHolder(View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.text_medication_name);
            scheduleTextView = itemView.findViewById(R.id.text_medication_schedule);
            dosageTextView = itemView.findViewById(R.id.text_medication_dosage);
        }
    }
}