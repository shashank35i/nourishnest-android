package com.nourishnest.app;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SuccessfulActivity extends AppCompatActivity {

    private static final String TAG = "SuccessfulActivity";
    private FirebaseAuth mAuth;
    private boolean isCompassScreen = true;
    private String email, uid;
    private Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_successful);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Initialize Vibrator
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);

        // Retrieve data from intent
        Intent intent = getIntent();
        uid = intent.getStringExtra("uid");
        email = intent.getStringExtra("email");

        // Verify user login state
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null || !currentUser.getUid().equals(uid)) {
            Intent loginIntent = new Intent(this, LoginActivity.class);
            startActivity(loginIntent);
            finish();
            overridePendingTransition(R.anim.no_animation, R.anim.fade_out_fast);
            return;
        }

        // Initialize UI elements
        LinearLayout compassContent = findViewById(R.id.compass_content);
        FrameLayout allSetContent = findViewById(R.id.all_set_content);
        TextView tvCompassTitle = findViewById(R.id.tv_compass_title);
        AppCompatButton btnContinue = findViewById(R.id.btn_continue);
        ImageView btnBack = findViewById(R.id.btn_back);

        // Update title with user email
        tvCompassTitle.setText("Let us be your compass");

        // Restore state if available
        if (savedInstanceState != null) {
            isCompassScreen = savedInstanceState.getBoolean("isCompassScreen", true);
            compassContent.setVisibility(isCompassScreen ? View.VISIBLE : View.GONE);
            allSetContent.setVisibility(isCompassScreen ? View.GONE : View.VISIBLE);
            btnContinue.setText(isCompassScreen ? "Continue" : "Let's eat");
        }

        // Set up Back button
        btnBack.setOnClickListener(v -> {
            if (!isCompassScreen) {
                // Switch back to compass screen
                isCompassScreen = true;
                compassContent.setVisibility(View.VISIBLE);
                allSetContent.setVisibility(View.GONE);
                btnContinue.setText("Continue");
            } else {
                // Navigate back to PreSetupActivity
                Intent preSetupIntent = new Intent(SuccessfulActivity.this, PreSetupActivity.class);
                preSetupIntent.putExtra("EMAIL", email);
                preSetupIntent.putExtra("uid", uid);
                startActivity(preSetupIntent);
                finish();
                overridePendingTransition(R.anim.no_animation, R.anim.fade_out_fast);
            }
        });

        // Set up Continue button
        btnContinue.setOnClickListener(v -> {
            if (isCompassScreen) {
                // Vibrate when Continue button is clicked
                vibrateDevice();
                // Switch to all set screen
                isCompassScreen = false;
                compassContent.setVisibility(View.GONE);
                allSetContent.setVisibility(View.VISIBLE);
                // Vibrate when All Set screen is displayed
                vibrateDevice();
                btnContinue.setText("Let's eat");
            } else {
                // Navigate to MainActivity
                Intent mainIntent = new Intent(SuccessfulActivity.this, MainActivity.class);
                mainIntent.putExtra("email", email);
                mainIntent.putExtra("uid", uid);
                startActivity(mainIntent);
                finish();
                overridePendingTransition(R.anim.no_animation, R.anim.fade_out_fast);
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("isCompassScreen", isCompassScreen);
    }

    private void vibrateDevice() {
        if (vibrator != null && vibrator.hasVibrator()) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                VibrationEffect effect = VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE);
                vibrator.vibrate(effect);
            } else {
                vibrator.vibrate(50);
            }
        }
    }
}
