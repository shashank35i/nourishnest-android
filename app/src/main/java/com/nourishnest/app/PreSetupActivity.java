package com.nourishnest.app;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.appcompat.widget.SwitchCompat;
import androidx.cardview.widget.CardView;
import androidx.constraintlayout.widget.ConstraintLayout;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class PreSetupActivity extends AppCompatActivity {

    private static final String TAG = "PreSetupActivity";
    private ConstraintLayout cookingLayout, personalizeLayout;
    private AppCompatButton btnContinueCooking, btnContinuePersonalize;
    private int progressStage = 1;
    private String email, childName, gender, dateOfBirth, partnerCode, weight, allergies, eatingPattern;
    private boolean isPremature;
    private EditText etChildName, etWeight, etAllergies;
    private TextView tvSelectDate;
    private SwitchCompat switchPremature;
    private RadioGroup rgEatingPattern;
    private AppCompatButton btnBoy, btnGirl, btnLinkNow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pre_setup);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        // Initialize views
        cookingLayout = findViewById(R.id.cooking_layout);
        personalizeLayout = findViewById(R.id.personalize_layout);
        btnContinueCooking = findViewById(R.id.btn_continue_cooking);
        btnContinuePersonalize = findViewById(R.id.btn_continue_personalize);
        etChildName = findViewById(R.id.et_child_name);
        tvSelectDate = findViewById(R.id.tv_select_date);
        switchPremature = findViewById(R.id.switch_premature);
        btnBoy = findViewById(R.id.btn_boy);
        btnGirl = findViewById(R.id.btn_girl);
        btnLinkNow = findViewById(R.id.btn_link_now);
        etWeight = findViewById(R.id.et_weight);
        etAllergies = findViewById(R.id.et_allergies);
        rgEatingPattern = findViewById(R.id.rg_eating_pattern);

        // Get email from intent
        email = getIntent().getStringExtra("EMAIL");

        // Restore saved state if any
        if (savedInstanceState != null) {
            progressStage = savedInstanceState.getInt("progressStage", 1);
            childName = savedInstanceState.getString("childName");
            gender = savedInstanceState.getString("gender");
            dateOfBirth = savedInstanceState.getString("dateOfBirth");
            partnerCode = savedInstanceState.getString("partnerCode");
            weight = savedInstanceState.getString("weight");
            allergies = savedInstanceState.getString("allergies");
            eatingPattern = savedInstanceState.getString("eatingPattern");
            isPremature = savedInstanceState.getBoolean("isPremature", false);

            if (progressStage == 1) {
                cookingLayout.setVisibility(View.VISIBLE);
                personalizeLayout.setVisibility(View.GONE);
                restoreCookingLayout();
            } else if (progressStage == 2) {
                cookingLayout.setVisibility(View.GONE);
                personalizeLayout.setVisibility(View.VISIBLE);
                restorePersonalizeLayout();
            }
        } else {
            cookingLayout.setVisibility(View.VISIBLE);
            personalizeLayout.setVisibility(View.GONE);
        }

        // Set up button listeners
        setupButtonListeners();

        // Set up date picker
        setupDatePicker();

        // Enable/disable continue button based on input
        setupInputValidation();
    }

    private void setupButtonListeners() {
        // Gender buttons
        btnBoy.setOnClickListener(v -> {
            gender = "Boy";
            btnBoy.setSelected(true); // Set Boy button as selected
            btnGirl.setSelected(false); // Deselect Girl button
            validateCookingInputs();
        });

        btnGirl.setOnClickListener(v -> {
            gender = "Girl";
            btnGirl.setSelected(true); // Set Girl button as selected
            btnBoy.setSelected(false); // Deselect Boy button
            validateCookingInputs();
        });

        // Link Now button (placeholder for partner code logic)
        btnLinkNow.setOnClickListener(v -> {
            partnerCode = "SAMPLE_CODE"; // Replace with actual partner code logic
            Toast.makeText(this, "Partner code linked", Toast.LENGTH_SHORT).show();
            validateCookingInputs();
        });

        // Continue button for cooking layout
        btnContinueCooking.setOnClickListener(v -> {
            if (validateCookingInputs()) {
                cookingLayout.setVisibility(View.GONE);
                personalizeLayout.setVisibility(View.VISIBLE);
                progressStage = 2;
                validatePersonalizeInputs();
            }
        });

        // Continue button for personalize layout
        btnContinuePersonalize.setOnClickListener(v -> {
            if (validatePersonalizeInputs()) {
                Intent intent = new Intent(PreSetupActivity.this, SetupActivity.class);
                intent.putExtra("EMAIL", email);
                intent.putExtra("childName", childName);
                intent.putExtra("gender", gender);
                intent.putExtra("dateOfBirth", dateOfBirth);
                intent.putExtra("isPremature", isPremature);
                intent.putExtra("partnerCode", partnerCode);
                intent.putExtra("weight", weight);
                intent.putExtra("allergies", allergies);
                intent.putExtra("eatingPattern", eatingPattern);
                startActivity(intent);
                finish();
                overridePendingTransition(R.anim.no_animation, R.anim.fade_out);
            }
        });

        // Back button
        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> {
            if (progressStage == 2) {
                personalizeLayout.setVisibility(View.GONE);
                cookingLayout.setVisibility(View.VISIBLE);
                progressStage = 1;
                validateCookingInputs();
            } else {
                finish();
                overridePendingTransition(R.anim.no_animation, R.anim.fade_out);
            }
        });
    }

    private void setupDatePicker() {
        tvSelectDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    this,
                    (view, year, month, dayOfMonth) -> {
                        Calendar selectedDate = Calendar.getInstance();
                        selectedDate.set(year, month, dayOfMonth);
                        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                        dateOfBirth = sdf.format(selectedDate.getTime());
                        tvSelectDate.setText(dateOfBirth);
                        validateCookingInputs();
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.show();
        });
    }

    private void setupInputValidation() {
        etChildName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                childName = s.toString().trim();
                validateCookingInputs();
            }
        });

        switchPremature.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isPremature = isChecked;
            validateCookingInputs();
        });

        etWeight.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                weight = s.toString().trim();
                validatePersonalizeInputs();
            }
        });

        etAllergies.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                allergies = s.toString().trim();
                validatePersonalizeInputs();
            }
        });

        rgEatingPattern.setOnCheckedChangeListener((group, checkedId) -> {
            RadioButton selectedRadio = findViewById(checkedId);
            eatingPattern = selectedRadio != null ? selectedRadio.getText().toString() : null;
            validatePersonalizeInputs();
        });
    }

    private boolean validateCookingInputs() {
        boolean isValid = childName != null && !childName.isEmpty() && gender != null && dateOfBirth != null;
        btnContinueCooking.setEnabled(isValid);
        return isValid;
    }

    private boolean validatePersonalizeInputs() {
        boolean isValid = weight != null && !weight.isEmpty() && allergies != null && !allergies.isEmpty() && eatingPattern != null;
        btnContinuePersonalize.setEnabled(isValid);
        return isValid;
    }

    private void restoreCookingLayout() {
        if (childName != null) {
            etChildName.setText(childName);
        }
        if (gender != null) {
            if (gender.equals("Boy")) {
                btnBoy.setSelected(true);
                btnGirl.setSelected(false);
            } else if (gender.equals("Girl")) {
                btnGirl.setSelected(true);
                btnBoy.setSelected(false);
            }
        }
        if (dateOfBirth != null) {
            tvSelectDate.setText(dateOfBirth);
        }
        switchPremature.setChecked(isPremature);
        validateCookingInputs();
    }

    private void restorePersonalizeLayout() {
        if (weight != null) {
            etWeight.setText(weight);
        }
        if (allergies != null) {
            etAllergies.setText(allergies);
        }
        if (eatingPattern != null) {
            int[] radioButtonIds = {R.id.rb_eats_everything, R.id.rb_picky_eater, R.id.rb_needs_weight_gain, R.id.rb_transitioning_to_solids};
            for (int id : radioButtonIds) {
                RadioButton rb = findViewById(id);
                if (rb != null && rb.getText().toString().equals(eatingPattern)) {
                    rb.setChecked(true);
                    break;
                }
            }
        }
        validatePersonalizeInputs();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("progressStage", progressStage);
        outState.putString("childName", childName);
        outState.putString("gender", gender);
        outState.putString("dateOfBirth", dateOfBirth);
        outState.putString("partnerCode", partnerCode);
        outState.putString("weight", weight);
        outState.putString("allergies", allergies);
        outState.putString("eatingPattern", eatingPattern);
        outState.putBoolean("isPremature", isPremature);
    }
}
