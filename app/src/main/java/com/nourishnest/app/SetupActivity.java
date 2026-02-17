package com.nourishnest.app;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

public class SetupActivity extends AppCompatActivity {
    private LinearLayout stage1Content, stage2Content, stage3Content;
    private AppCompatButton continueButton;
    private View progressCompleted, progressRemaining;
    private int progressStage = 1;
    private String allergies, solids, dietaryRestrictions;
    private String email, childName, gender, dateOfBirth, partnerCode, weight, preAllergies, eatingPattern;
    private boolean isPremature;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_allergies);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        // Retrieve data from PreSetupActivity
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

        stage1Content = findViewById(R.id.stage1_content);
        stage2Content = findViewById(R.id.stage2_content);
        stage3Content = findViewById(R.id.stage3_content);
        continueButton = findViewById(R.id.btn_continue);
        progressCompleted = findViewById(R.id.progress_completed);
        progressRemaining = findViewById(R.id.progress_remaining);

        // Restore saved state if any
        if (savedInstanceState != null) {
            progressStage = savedInstanceState.getInt("progressStage", 1);
            allergies = savedInstanceState.getString("allergies");
            solids = savedInstanceState.getString("solids");
            dietaryRestrictions = savedInstanceState.getString("dietaryRestrictions");

            if (progressStage == 1) {
                stage1Content.setVisibility(View.VISIBLE);
                stage2Content.setVisibility(View.GONE);
                stage3Content.setVisibility(View.GONE);
                updateProgressBar(0);
                restoreButtons(stage1Content);
            } else if (progressStage == 2) {
                stage1Content.setVisibility(View.GONE);
                stage2Content.setVisibility(View.VISIBLE);
                stage3Content.setVisibility(View.GONE);
                updateProgressBar(33);
                restoreButtons(stage2Content);
            } else if (progressStage == 3) {
                stage1Content.setVisibility(View.GONE);
                stage2Content.setVisibility(View.GONE);
                stage3Content.setVisibility(View.VISIBLE);
                updateProgressBar(66);
                restoreButtons(stage3Content);
            }
        } else {
            stage1Content.setVisibility(View.VISIBLE);
            stage2Content.setVisibility(View.GONE);
            stage3Content.setVisibility(View.GONE);
            updateProgressBar(0);
        }

        // Back Button
        findViewById(R.id.btn_back).setOnClickListener(v -> handleBackPress());

        // Stage 1: Allergies Buttons
        setupAllergyButtons();

        // Stage 2: Solids Buttons
        setupSolidsButtons();

        // Stage 3: Dietary Restrictions Buttons
        setupDietaryButtons();

        continueButton.setOnClickListener(v -> {
            if (progressStage == 1 && allergies == null) {
                continueButton.setEnabled(false);
                return;
            }
            if (progressStage == 2 && solids == null) {
                continueButton.setEnabled(false);
                return;
            }
            if (progressStage == 3 && dietaryRestrictions == null) {
                continueButton.setEnabled(false);
                return;
            }

            if (progressStage == 1) {
                stage1Content.setVisibility(View.GONE);
                stage2Content.setVisibility(View.VISIBLE);
                updateProgressBar(33);
                progressStage = 2;
                continueButton.setEnabled(true);
            } else if (progressStage == 2) {
                stage2Content.setVisibility(View.GONE);
                stage3Content.setVisibility(View.VISIBLE);
                updateProgressBar(66);
                progressStage = 3;
                continueButton.setEnabled(true);
            } else if (progressStage == 3) {
                Intent successIntent = new Intent(SetupActivity.this, SuccessActivity.class);
                successIntent.putExtra("email", email);
                successIntent.putExtra("childName", childName);
                successIntent.putExtra("gender", gender);
                successIntent.putExtra("dateOfBirth", dateOfBirth);
                successIntent.putExtra("isPremature", isPremature);
                successIntent.putExtra("partnerCode", partnerCode);
                successIntent.putExtra("weight", weight);
                successIntent.putExtra("preAllergies", preAllergies);
                successIntent.putExtra("eatingPattern", eatingPattern);
                successIntent.putExtra("allergies", allergies);
                successIntent.putExtra("solids", solids);
                successIntent.putExtra("dietaryRestrictions", dietaryRestrictions);
                startActivity(successIntent);
                overridePendingTransition(R.anim.no_animation, R.anim.fade_out);
                // Removed finish() to keep SetupActivity in the back stack
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("progressStage", progressStage);
        outState.putString("allergies", allergies);
        outState.putString("solids", solids);
        outState.putString("dietaryRestrictions", dietaryRestrictions);
        outState.putString("email", email);
        outState.putString("childName", childName);
        outState.putString("gender", gender);
        outState.putString("dateOfBirth", dateOfBirth);
        outState.putBoolean("isPremature", isPremature);
        outState.putString("partnerCode", partnerCode);
        outState.putString("weight", weight);
        outState.putString("preAllergies", preAllergies);
        outState.putString("eatingPattern", eatingPattern);
    }

    private void handleBackPress() {
        if (progressStage == 2) {
            stage2Content.setVisibility(View.GONE);
            stage1Content.setVisibility(View.VISIBLE);
            updateProgressBar(0);
            progressStage = 1;
            restoreButtons(stage1Content);
        } else if (progressStage == 3) {
            stage3Content.setVisibility(View.GONE);
            stage2Content.setVisibility(View.VISIBLE);
            updateProgressBar(33);
            progressStage = 2;
            restoreButtons(stage2Content);
        } else {
            // Navigate back to PreSetupActivity
            Intent preSetupIntent = new Intent(SetupActivity.this, PreSetupActivity.class);
            preSetupIntent.putExtra("EMAIL", email);
            preSetupIntent.putExtra("childName", childName);
            preSetupIntent.putExtra("gender", gender);
            preSetupIntent.putExtra("dateOfBirth", dateOfBirth);
            preSetupIntent.putExtra("isPremature", isPremature);
            preSetupIntent.putExtra("partnerCode", partnerCode);
            preSetupIntent.putExtra("weight", weight);
            preSetupIntent.putExtra("allergies", preAllergies);
            preSetupIntent.putExtra("eatingPattern", eatingPattern);
            startActivity(preSetupIntent);
            overridePendingTransition(R.anim.no_animation, R.anim.fade_out);
        }
    }

    private void setupAllergyButtons() {
        AppCompatButton[] buttons = {
                findViewById(R.id.btn_none1),
                findViewById(R.id.btn_egg),
                findViewById(R.id.btn_dairy),
                findViewById(R.id.btn_fish),
                findViewById(R.id.btn_peanut),
                findViewById(R.id.btn_sesame),
                findViewById(R.id.btn_soy),
                findViewById(R.id.btn_almond),
                findViewById(R.id.btn_cashew),
                findViewById(R.id.btn_pecan),
                findViewById(R.id.btn_hazelnut),
                findViewById(R.id.btn_walnut),
                findViewById(R.id.btn_wheat)
        };
        for (AppCompatButton button : buttons) {
            button.setOnClickListener(v -> {
                allergies = button.getText().toString();
                for (AppCompatButton b : buttons) {
                    b.setEnabled(true);
                    b.setBackgroundResource(R.drawable.allergy_button_background);
                }
                button.setBackgroundResource(R.drawable.allergy_button_selected_background);
                continueButton.setEnabled(true);
            });
        }
    }

    private void setupSolidsButtons() {
        AppCompatButton[] buttons = {
                findViewById(R.id.btn_none2),
                findViewById(R.id.btn_purees),
                findViewById(R.id.btn_several_foods)
        };
        for (AppCompatButton button : buttons) {
            button.setOnClickListener(v -> {
                solids = button.getText().toString();
                for (AppCompatButton b : buttons) {
                    b.setEnabled(true);
                    b.setBackgroundResource(R.drawable.allergy_button_background);
                }
                button.setBackgroundResource(R.drawable.allergy_button_selected_background);
                continueButton.setEnabled(true);
            });
        }
    }

    private void setupDietaryButtons() {
        AppCompatButton[] buttons = {
                findViewById(R.id.btn_none_restrictions),
                findViewById(R.id.btn_gluten_free),
                findViewById(R.id.btn_grain_free),
                findViewById(R.id.btn_vegetarian),
                findViewById(R.id.btn_pescatarian),
                findViewById(R.id.btn_kosher),
                findViewById(R.id.btn_halal)
        };
        for (AppCompatButton button : buttons) {
            button.setOnClickListener(v -> {
                dietaryRestrictions = button.getText().toString();
                for (AppCompatButton b : buttons) {
                    b.setEnabled(true);
                    b.setBackgroundResource(R.drawable.allergy_button_background);
                }
                button.setBackgroundResource(R.drawable.allergy_button_selected_background);
                continueButton.setEnabled(true);
            });
        }
    }

    private void updateProgressBar(int percentage) {
        LinearLayout.LayoutParams completedParams = (LinearLayout.LayoutParams) progressCompleted.getLayoutParams();
        LinearLayout.LayoutParams remainingParams = (LinearLayout.LayoutParams) progressRemaining.getLayoutParams();

        float startWeightCompleted = completedParams.weight;
        float endWeightCompleted;
        float endWeightRemaining;

        if (percentage == 0) {
            endWeightCompleted = 0;
            endWeightRemaining = 100;
        } else if (percentage == 33) {
            endWeightCompleted = 33;
            endWeightRemaining = 67;
        } else if (percentage == 66) {
            endWeightCompleted = 66;
            endWeightRemaining = 34;
        } else {
            endWeightCompleted = 100;
            endWeightRemaining = 0;
        }

        ValueAnimator animator = ValueAnimator.ofFloat(startWeightCompleted, endWeightCompleted);
        animator.setDuration(500);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            float animatedValue = (float) animation.getAnimatedValue();
            completedParams.weight = animatedValue;
            remainingParams.weight = 100 - animatedValue;
            progressCompleted.setLayoutParams(completedParams);
            progressRemaining.setLayoutParams(remainingParams);
        });
        animator.start();
    }

    private void restoreButtons(LinearLayout contentLayout) {
        if (contentLayout.getId() == R.id.stage1_content && allergies != null) {
            AppCompatButton[] buttons = {
                    findViewById(R.id.btn_none1),
                    findViewById(R.id.btn_egg),
                    findViewById(R.id.btn_dairy),
                    findViewById(R.id.btn_fish),
                    findViewById(R.id.btn_peanut),
                    findViewById(R.id.btn_sesame),
                    findViewById(R.id.btn_soy),
                    findViewById(R.id.btn_almond),
                    findViewById(R.id.btn_cashew),
                    findViewById(R.id.btn_pecan),
                    findViewById(R.id.btn_hazelnut),
                    findViewById(R.id.btn_walnut),
                    findViewById(R.id.btn_wheat)
            };
            for (AppCompatButton button : buttons) {
                button.setEnabled(true);
                button.setBackgroundResource(R.drawable.allergy_button_background);
                if (button.getText().toString().equals(allergies)) {
                    button.setBackgroundResource(R.drawable.allergy_button_selected_background);
                }
            }
        } else if (contentLayout.getId() == R.id.stage2_content && solids != null) {
            AppCompatButton[] buttons = {
                    findViewById(R.id.btn_none2),
                    findViewById(R.id.btn_purees),
                    findViewById(R.id.btn_several_foods)
            };
            for (AppCompatButton button : buttons) {
                button.setEnabled(true);
                button.setBackgroundResource(R.drawable.allergy_button_background);
                if (button.getText().toString().equals(solids)) {
                    button.setBackgroundResource(R.drawable.allergy_button_selected_background);
                }
            }
        } else if (contentLayout.getId() == R.id.stage3_content && dietaryRestrictions != null) {
            AppCompatButton[] buttons = {
                    findViewById(R.id.btn_none_restrictions),
                    findViewById(R.id.btn_gluten_free),
                    findViewById(R.id.btn_grain_free),
                    findViewById(R.id.btn_vegetarian),
                    findViewById(R.id.btn_pescatarian),
                    findViewById(R.id.btn_kosher),
                    findViewById(R.id.btn_halal)
            };
            for (AppCompatButton button : buttons) {
                button.setEnabled(true);
                button.setBackgroundResource(R.drawable.allergy_button_background);
                if (button.getText().toString().equals(dietaryRestrictions)) {
                    button.setBackgroundResource(R.drawable.allergy_button_selected_background);
                }
            }
        }
    }
}
