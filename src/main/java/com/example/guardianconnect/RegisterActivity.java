// RegisterActivity.java
package com.example.guardianconnect;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText inputEmail, inputPassword, inputContact1, inputContact2;
    private LinearLayout layoutRoleButtons, layoutEmergencyContacts;
    private Button btnSenior, btnVolunteer, btnSignUp;
    private FirebaseAuth mAuth;
    private FirebaseDatabase mDatabase;
    private String selectedRole = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance();

        inputEmail = findViewById(R.id.email);
        inputPassword = findViewById(R.id.password);
        btnSignUp = findViewById(R.id.sign_up_button);

        // UI for New Features
        layoutRoleButtons = findViewById(R.id.layout_role_buttons); // NEW ID
        layoutEmergencyContacts = findViewById(R.id.layout_emergency_contacts); // NEW ID
        btnSenior = findViewById(R.id.btn_role_senior); // NEW ID
        btnVolunteer = findViewById(R.id.btn_role_volunteer); // NEW ID
        inputContact1 = findViewById(R.id.edit_emergency_contact_1); // NEW ID
        inputContact2 = findViewById(R.id.edit_emergency_contact_2); // NEW ID

        // Role Selection Listeners
        btnSenior.setOnClickListener(v -> selectRole("senior"));
        btnVolunteer.setOnClickListener(v -> selectRole("volunteer"));

        btnSignUp.setOnClickListener(v -> registerUser());
        findViewById(R.id.sign_in_button).setOnClickListener(v -> finish());
    }

    private void selectRole(String role) {
        selectedRole = role;

        // Visual feedback
        if (role.equals("senior")) {
            btnSenior.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.colorPrimary));
            btnVolunteer.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.darker_gray));
            // Show emergency contacts layout for seniors
            layoutEmergencyContacts.setVisibility(View.VISIBLE);
        } else {
            btnSenior.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.darker_gray));
            btnVolunteer.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.colorPrimary));
            // Hide for volunteers
            layoutEmergencyContacts.setVisibility(View.GONE);
        }
    }

    private void registerUser() {
        String email = inputEmail.getText().toString().trim();
        String password = inputPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password) || selectedRole.isEmpty()) {
            Toast.makeText(getApplicationContext(), "Enter all credentials and select a role!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Senior specific check
        if (selectedRole.equals("senior")) {
            String contact1 = inputContact1.getText().toString().trim();
            if (TextUtils.isEmpty(contact1)) {
                Toast.makeText(getApplicationContext(), "Senior must provide Emergency Contact 1!", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            String userId = mAuth.getCurrentUser().getUid();

                            mDatabase.getReference("Users").child(userId).child("role").setValue(selectedRole);

                            if (selectedRole.equals("volunteer")) {
                                mDatabase.getReference("Volunteers").child(userId).child("status").setValue("offline");
                            } else if (selectedRole.equals("senior")) {
                                // Save emergency contacts to the Profiles node
                                saveSeniorProfile(userId);
                            }

                            Toast.makeText(RegisterActivity.this, "Registration Success! Please Log in.", Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
                            finish();
                        } else {
                            Toast.makeText(RegisterActivity.this, "Authentication failed: " + task.getException().getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    private void saveSeniorProfile(String userId) {
        String contact1 = inputContact1.getText().toString().trim();
        String contact2 = inputContact2.getText().toString().trim();

        Map<String, Object> contacts = new HashMap<>();
        contacts.put("contact1", contact1);
        contacts.put("contact2", contact2.isEmpty() ? "N/A" : contact2);

        // Save contacts under the Profiles node
        mDatabase.getReference("Profiles").child(userId).child("EmergencyContacts").setValue(contacts);

        // Initialize health status so it doesn't show default "Good" on first load
        mDatabase.getReference("Profiles").child(userId).child("currentHealthStatus").setValue("Check-in Pending");
    }
}