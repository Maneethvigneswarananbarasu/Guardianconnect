// MainActivity.java
package com.example.guardianconnect;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.Menu;
import android.view.SubMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;


public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawer;
    private NavigationView navigationView;
    private FirebaseAuth mAuth;

    private String userRole = "senior";
    // Group ID for dynamically added volunteer list
    private static final int GROUP_ID_VOLUNTEERS = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_drawer);

        mAuth = FirebaseAuth.getInstance();

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawer = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawer, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawer.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(this);

        if (getIntent().getExtras() != null) {
            userRole = getIntent().getStringExtra("USER_ROLE");
        }

        setupNavigation(userRole);
    }

    // Method for fragments to request navigation
    public void displayFragment(Fragment fragment) {
        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        ft.replace(R.id.fragment_container, fragment);
        ft.commit();
    }

    private void setupNavigation(String role) {
        // Volunteer/Admin Logic
        if ("volunteer".equalsIgnoreCase(role) || "admin".equalsIgnoreCase(role)) {
            navigationView.getMenu().clear();
            navigationView.inflateMenu(R.menu.menu_volunteer_drawer);

            getSupportActionBar().setTitle("Volunteer Monitor");
            // Load dynamic list of available volunteers
            loadAvailableVolunteers();

            displayFragment(new VolunteerDashboardFragment());

        } else { // Senior Logic (Default)
            navigationView.getMenu().clear();
            navigationView.inflateMenu(R.menu.menu_senior_drawer);

            getSupportActionBar().setTitle("Senior Dashboard");
            // FIX: Launch the correct Senior Dashboard Fragment immediately on load
            displayFragment(new SeniorDashboardFragment());
        }
    }

    // FIX: Fetch and display available volunteers in the drawer
    private void loadAvailableVolunteers() {
        Menu menu = navigationView.getMenu();
        // Add a static header item for the dynamic section
        final SubMenu subMenu = menu.addSubMenu(GROUP_ID_VOLUNTEERS, Menu.NONE, Menu.NONE, "Available Volunteers");
        subMenu.add(GROUP_ID_VOLUNTEERS, Menu.NONE, Menu.NONE, "Loading...");

        FirebaseDatabase.getInstance().getReference("Volunteers").orderByChild("status").equalTo("available")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        // Clear previous items (keeps the parent group)
                        subMenu.clear();

                        if (snapshot.getChildrenCount() == 0) {
                            subMenu.add(GROUP_ID_VOLUNTEERS, Menu.NONE, Menu.NONE, "No Volunteers Available");
                            return;
                        }

                        for (DataSnapshot volunteerSnap : snapshot.getChildren()) {
                            String volunteerId = volunteerSnap.getKey();
                            // Display a short ID
                            String displayId = volunteerId.substring(0, 4);

                            // We use a generated unique ID for the MenuItem ID
                            subMenu.add(GROUP_ID_VOLUNTEERS, Menu.FIRST + volunteerId.hashCode(), Menu.NONE, "Volunteer ID: " + displayId + "...");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(MainActivity.this, "Failed to load volunteers.", Toast.LENGTH_SHORT).show();
                        subMenu.clear();
                        subMenu.add(GROUP_ID_VOLUNTEERS, Menu.NONE, Menu.NONE, "Error Loading Volunteers");
                    }
                });
    }


    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        Fragment fragment = null;

        // --- SENIOR NAVIGATION ---
        if (id == R.id.nav_senior_dashboard) {
            fragment = new SeniorDashboardFragment();
        } else if (id == R.id.nav_senior_profile) {
            fragment = new ProfileFragment();
        } else if (id == R.id.nav_senior_checkins) {
            fragment = new WellnessCheckinsFragment();
        } else if (id == R.id.nav_senior_medications) {
            fragment = new MedicationsFragment();
        } else if (id == R.id.nav_senior_sos) {
            fragment = new EmergencySOSFragment();
        }

        // --- VOLUNTEER/ADMIN NAVIGATION ---
        else if (id == R.id.nav_volunteer_dashboard) {
            fragment = new VolunteerDashboardFragment();
        } else if (id == R.id.nav_admin_monitor) {
            fragment = new AdminMonitorFragment();
        }

        // --- DYNAMIC VOLUNTEER LIST HANDLING ---
        else if (item.getGroupId() == GROUP_ID_VOLUNTEERS) {
            // This is a dynamic volunteer click. You can add specific handling here.
            Toast.makeText(this, "Attempting to contact: " + item.getTitle(), Toast.LENGTH_SHORT).show();
        }


        if (fragment != null) {
            displayFragment(fragment);
        }

        drawer.closeDrawer(GravityCompat.START);
        return true;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_top_right, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_logout) {
            mAuth.signOut();
            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onBackPressed() {
        if (drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
}