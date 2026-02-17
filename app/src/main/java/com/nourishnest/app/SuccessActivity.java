package com.nourishnest.app;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class SuccessActivity extends AppCompatActivity {

    private static final String TAG = "SuccessActivity";
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private String email, childName, gender, dateOfBirth, partnerCode, weight, preAllergies, eatingPattern, allergies, solids, dietaryRestrictions;
    private boolean isPremature;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_success);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        try {
            mDatabase = FirebaseDatabase.getInstance().getReference();
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Firebase Database: " + e.getMessage());
            Toast.makeText(this, "Database initialization failed", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Retrieve data from intent
        Intent intent = getIntent();
        email = intent.getStringExtra("email");
        childName = intent.getStringExtra("childName");
        gender = intent.getStringExtra("gender");
        dateOfBirth = intent.getStringExtra("dateOfBirth");
        isPremature = intent.getBooleanExtra("isPremature", false);
        partnerCode = intent.getStringExtra("partnerCode");
        weight = intent.getStringExtra("weight");
        preAllergies = intent.getStringExtra("preAllergies");
        eatingPattern = intent.getStringExtra("eatingPattern");
        allergies = intent.getStringExtra("allergies");
        solids = intent.getStringExtra("solids");
        dietaryRestrictions = intent.getStringExtra("dietaryRestrictions");

        // Get current user
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Log.e(TAG, "No user is signed in");
            Toast.makeText(this, "Error: No user signed in", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String uid = currentUser.getUid();
        // Use FirebaseUser email as fallback if intent email is null
        if (email == null || email.isEmpty()) {
            email = currentUser.getEmail();
            Log.w(TAG, "Intent email was null or empty, using FirebaseUser email: " + email);
        }

        if (email == null || email.isEmpty()) {
            Log.e(TAG, "Email is still null after fallback, cannot save user data");
            Toast.makeText(this, "Error: No valid email found", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Save user data to Firebase Realtime Database
        saveUserData(uid, email);
        saveKidsData(uid, childName, gender, dateOfBirth, isPremature, partnerCode, weight, preAllergies, eatingPattern, allergies, solids, dietaryRestrictions);

        // Set up Back button
        ImageButton backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(v -> {
            Intent setupIntent = new Intent(SuccessActivity.this, SetupActivity.class);
            setupIntent.putExtra("email", email);
            setupIntent.putExtra("childName", childName);
            setupIntent.putExtra("gender", gender);
            setupIntent.putExtra("dateOfBirth", dateOfBirth);
            setupIntent.putExtra("isPremature", isPremature);
            setupIntent.putExtra("partnerCode", partnerCode);
            setupIntent.putExtra("weight", weight);
            setupIntent.putExtra("preAllergies", preAllergies);
            setupIntent.putExtra("eatingPattern", eatingPattern);
            setupIntent.putExtra("allergies", allergies);
            setupIntent.putExtra("solids", solids);
            setupIntent.putExtra("dietaryRestrictions", dietaryRestrictions);
            startActivity(setupIntent);
            overridePendingTransition(R.anim.no_animation, R.anim.fade_out);
        });

        // Set up Continue button
        AppCompatButton continueButton = findViewById(R.id.continueButton);
        continueButton.setOnClickListener(v -> {
            Intent successfulIntent = new Intent(SuccessActivity.this, SuccessfulActivity.class);
            successfulIntent.putExtra("uid", uid);
            successfulIntent.putExtra("email", email);
            startActivity(successfulIntent);
            overridePendingTransition(R.anim.no_animation, R.anim.fade_out);
        });
    }

    private void saveUserData(String uid, String email) {
        Map<String, Object> userData = new HashMap<>();
        userData.put("email", email);
        Log.d(TAG, "Attempting to save user data for UID: " + uid + ", email: " + email);

        mDatabase.child("users").child(uid).setValue(userData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User data saved successfully for UID: " + uid);
                    Toast.makeText(this, "User data saved successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save user data for UID: " + uid + ", error: " + e.getMessage());
                    Toast.makeText(this, "Failed to save user data: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void saveKidsData(String uid, String childName, String gender, String dateOfBirth,
                              boolean isPremature, String partnerCode, String weight, String preAllergies,
                              String eatingPattern, String allergies, String solids, String dietaryRestrictions) {
        Map<String, Object> kidsData = new HashMap<>();
        kidsData.put("childName", childName);
        kidsData.put("gender", gender);
        kidsData.put("dateOfBirth", dateOfBirth);
        kidsData.put("isPremature", isPremature);
        kidsData.put("partnerCode", partnerCode);
        kidsData.put("weight", weight);
        kidsData.put("preAllergies", preAllergies);
        kidsData.put("eatingPattern", eatingPattern);
        kidsData.put("allergies", allergies);
        kidsData.put("solids", solids);
        kidsData.put("dietaryRestrictions", dietaryRestrictions);

        mDatabase.child("kids_data").child(uid).setValue(kidsData)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Kids data saved successfully for UID: " + uid))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save kids data: " + e.getMessage());
                    Toast.makeText(this, "Failed to save kids data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
