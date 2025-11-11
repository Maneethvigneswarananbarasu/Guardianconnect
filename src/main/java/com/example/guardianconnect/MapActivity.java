// MapActivity.java
package com.example.guardianconnect;

import androidx.fragment.app.FragmentActivity;
import android.os.Bundle;
import android.widget.Toast;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

public class MapActivity extends FragmentActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private String locationString;
    private String seniorId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        // 1. Get location and Senior ID passed via Intent
        if (getIntent().getExtras() != null) {
            locationString = getIntent().getStringExtra("LOCATION_COORDS");
            seniorId = getIntent().getStringExtra("SENIOR_ID");
        } else {
            // Should not happen if launched from AlertsActivity correctly
            Toast.makeText(this, "Location data is missing.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // 2. Set up the map fragment
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);

        // FIX: Ensure mapFragment is not null before calling getMapAsync
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        } else {
            Toast.makeText(this, "Map initialization failed. Check layout XML.", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    /**
     * Manipulates the map once available.
     */
    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        // FIX: Check for invalid location strings first
        if (locationString == null || locationString.isEmpty() || locationString.contains("Unavailable")) {
            Toast.makeText(this, "Precise location unavailable or data corrupted.", Toast.LENGTH_LONG).show();

            // Default view to a general area (e.g., Center of India based on your project context)
            LatLng defaultLoc = new LatLng(20.5937, 78.9629);
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLoc, 5));
            return;
        }

        try {
            // Parse the "latitude,longitude" string
            String[] coords = locationString.split(",");

            // Robust check to ensure we have exactly two parts and they are valid numbers
            if (coords.length != 2) throw new NumberFormatException("Invalid coordinate count.");

            double lat = Double.parseDouble(coords[0].trim());
            double lon = Double.parseDouble(coords[1].trim());

            LatLng seniorLocation = new LatLng(lat, lon);

            // Add a marker at the senior's location
            mMap.addMarker(new MarkerOptions()
                    .position(seniorLocation)
                    .title("SOS Location: Senior " + (seniorId != null ? seniorId.substring(0, 8) : "")));

            // Move the camera and zoom in
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(seniorLocation, 16));

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Error parsing location coordinates. Format: " + locationString, Toast.LENGTH_LONG).show();
            e.printStackTrace();
        } catch (ArrayIndexOutOfBoundsException e) {
            Toast.makeText(this, "Error: Location coordinates split failed.", Toast.LENGTH_LONG).show();
        }
    }
}