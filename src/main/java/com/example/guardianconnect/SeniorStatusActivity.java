// SeniorStatusActivity.java (NEW FILE)
package com.example.guardianconnect;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.widget.Toast;

// Firebase Imports
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class SeniorStatusActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private SeniorStatusAdapter adapter; // To be created next
    private List<SeniorStatus> statusList; // To be created next

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_senior_status); // Create this XML layout

        recyclerView = findViewById(R.id.senior_status_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        statusList = new ArrayList<>();
        adapter = new SeniorStatusAdapter(this, statusList);
        recyclerView.setAdapter(adapter);

        loadSeniorCheckInStatus();
    }

    private void loadSeniorCheckInStatus() {
        // Query the 'Users' node to get all seniors
        FirebaseDatabase.getInstance().getReference("Users").orderByChild("role").equalTo("senior")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot usersSnapshot) {
                        statusList.clear();

                        // Iterate through all senior users found
                        for (DataSnapshot userSnap : usersSnapshot.getChildren()) {
                            String seniorId = userSnap.getKey();

                            // Now fetch the check-in time for this senior
                            FirebaseDatabase.getInstance().getReference("CheckIns").child(seniorId)
                                    .child("lastCheckInTime")
                                    .addListenerForSingleValueEvent(new ValueEventListener() {
                                        @Override
                                        public void onDataChange(@NonNull DataSnapshot checkinSnapshot) {
                                            Long timestamp = checkinSnapshot.getValue(Long.class);

                                            // Create and add the status object
                                            SeniorStatus status = new SeniorStatus(seniorId, timestamp != null ? timestamp : 0L);
                                            statusList.add(status);
                                            adapter.notifyDataSetChanged();
                                        }

                                        @Override
                                        public void onCancelled(@NonNull DatabaseError error) { /* Handle error */ }
                                    });
                        }
                        if (statusList.isEmpty()) {
                            Toast.makeText(SeniorStatusActivity.this, "No senior profiles found.", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(SeniorStatusActivity.this, "Failed to load seniors.", Toast.LENGTH_LONG).show();
                    }
                });
    }
}