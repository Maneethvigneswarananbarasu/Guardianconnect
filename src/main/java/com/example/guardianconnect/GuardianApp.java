// GuardianApp.java
package com.example.guardianconnect;

import android.app.Application;
import android.util.Log;

import com.google.firebase.FirebaseApp;

public class GuardianApp extends Application {
    private static final String TAG = "FirebaseInit";

    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseApp.initializeApp(this);
        // --- FIX: Initialize Firebase here ---
        try {
            FirebaseApp.initializeApp(this);
            Log.i(TAG, "SUCCESS: FirebaseApp initialized successfully!");
        } catch (IllegalStateException e) {
            Log.e(TAG, "ERROR: FirebaseApp failed to initialize. Check google-services.json and dependencies.", e);
        }
        // ------------------------------------
    }
}