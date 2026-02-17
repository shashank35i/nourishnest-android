package com.nourishnest.app;

import android.app.ProgressDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.util.Log;
import android.util.Patterns;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.LinearInterpolator;
import android.view.animation.ScaleAnimation;
import android.view.animation.TranslateAnimation;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.airbnb.lottie.LottieAnimationView;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

import java.util.HashSet;
import java.util.Set;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";
    private static final String PREFS_NAME = "NourishNestPrefs";
    private static final String KEY_USERS_SET = "usersSet";
    private static final String KEY_CURRENT_USER = "currentUser";
    private static final String KEY_EMAIL = "email";
    private FirebaseAuth mAuth;
    private EditText etEmail, etPassword;
    private Button btnVerify;
    private Handler handler;
    private Runnable verificationCheckRunnable;
    private ActivityResultLauncher<Intent> googleSignInLauncher;
    private GoogleSignInClient googleSignInClient;
    private BottomSheetDialog verificationDialog;
    private ProgressDialog progressDialog;
    private LayoutInflater inflater;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        // Initialize Firebase
        FirebaseApp.initializeApp(this);
        mAuth = FirebaseAuth.getInstance();
        handler = new Handler(Looper.getMainLooper());
        inflater = getLayoutInflater();

        // Initialize preloader
        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Loading...");
        progressDialog.setCancelable(false);

        initializeViews();

        // Handle account switching
        if (getIntent().getBooleanExtra("switchAccount", false)) {
            String userId = getIntent().getStringExtra("userId");
            String email = getIntent().getStringExtra("email");
            if (userId != null && email != null) {
                etEmail.setText(email);
                etEmail.setEnabled(false);
                btnVerify.setText("Switch Account");
                btnVerify.setEnabled(true);
            }
        }
    }

    private void saveUserCredentials(String userId, String email, String password) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> userIdSet = new HashSet<>(prefs.getStringSet(KEY_USERS_SET, new HashSet<>()));
        userIdSet.add(userId);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putStringSet(KEY_USERS_SET, userIdSet);
        editor.putString(KEY_EMAIL + "_" + userId, email);
        editor.putString(KEY_CURRENT_USER, userId);
        if (password != null) {
            editor.putString("password_" + userId, password);
            Log.d(TAG, "Saved password for userId: " + userId + ", email: " + email);
        } else {
            Log.w(TAG, "No password provided for userId: " + userId + ", email: " + email);
        }
        editor.apply();
    }

    private void initializeViews() {
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnVerify = findViewById(R.id.btn_verify);

        TextView tvTermsPrivacy = findViewById(R.id.tv_terms_privacy);

        etEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                etEmail.setError(null);
            }
        });
        etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                etPassword.setError(null);
            }
        });

        btnVerify.setEnabled(true);
        setupTermsAndPrivacy(tvTermsPrivacy);

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);

        googleSignInLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        showProgressDialog();
                        Intent data = result.getData();
                        try {
                            GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException.class);
                            if (account != null) {
                                Log.d(TAG, "Google Sign-In successful, ID token: " + account.getIdToken());
                                firebaseAuthWithGoogle(account.getIdToken());
                            } else {
                                hideProgressDialog();
                                showCustomToast("Google Sign-In failed: No account found");
                                Log.e(TAG, "Google Sign-In failed: No account found");
                            }
                        } catch (ApiException e) {
                            hideProgressDialog();
                            showCustomToast("Google Sign-In failed: StatusCode=" + e.getStatusCode());
                            Log.e(TAG, "Google Sign-In ApiException: StatusCode=" + e.getStatusCode() + ", Message=" + e.getMessage(), e);
                        }
                    } else {
                        hideProgressDialog();
                        showCustomToast("Google Sign-In cancelled");
                        Log.w(TAG, "Google Sign-In cancelled, resultCode: " + result.getResultCode());
                    }
                });

        // Handle account switching
        boolean isSwitchAccount = getIntent().getBooleanExtra("switchAccount", false);
        if (isSwitchAccount) {
            String userId = getIntent().getStringExtra("userId");
            String email = getIntent().getStringExtra("email");
            String password = getIntent().getStringExtra("password");
            Log.d(TAG, "Switch account intent received - userId: " + userId + ", email: " + email + ", password: " + (password != null ? "Present" : "Null"));
            if (userId != null && email != null) {
                etEmail.setText(email);
                etEmail.setEnabled(false);
                btnVerify.setText("Switch Account");
                if (password != null) {
                    etPassword.setVisibility(View.GONE);
                    showProgressDialog();
                    switchAccount(email, password);
                } else {
                    etPassword.setVisibility(View.VISIBLE);
                    btnVerify.setEnabled(true);
                    Log.w(TAG, "No password provided for switch, prompting user for password");
                    showCustomToast("Please enter password for " + email);
                }
            } else {
                Log.e(TAG, "Invalid switch account intent: userId or email missing");
                showCustomToast("Error switching account");
            }
        } else {
            btnVerify.setEnabled(true);
        }

        btnVerify.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            etEmail.setError(null);
            etPassword.setError(null);

            boolean hasError = false;
            if (email.isEmpty()) {
                etEmail.setError("Please enter email");
                hasError = true;
            }
            if (password.isEmpty() && !isSwitchAccount) {
                etPassword.setError("Please enter password");
                hasError = true;
            }
            if (hasError) {
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                showCustomToast("Please enter a valid email address");
                return;
            }
            if (password.length() < 6 && !isSwitchAccount) {
                showCustomToast("Password must be at least 6 characters long");
                return;
            }

            showProgressDialog();
            if (isSwitchAccount) {
                switchAccount(email, password);
            } else {
                mAuth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener(signInTask -> {
                            if (signInTask.isSuccessful()) {
                                FirebaseUser currentUser = mAuth.getCurrentUser();
                                if (currentUser != null) {
                                    if (currentUser.isEmailVerified()) {
                                        Log.d(TAG, "signInWithEmailAndPassword successful, email verified");
                                        saveUserCredentials(currentUser.getUid(), email, password);
                                        navigateToMain(currentUser.getEmail(), currentUser.getUid());
                                    } else {
                                        Log.d(TAG, "signInWithEmailAndPassword successful, email not verified");
                                        sendVerificationEmail();
                                    }
                                } else {
                                    hideProgressDialog();
                                    showCustomToast("Authentication failed: No user found");
                                    Log.e(TAG, "Authentication failed: No user found");
                                }
                            } else {
                                mAuth.createUserWithEmailAndPassword(email, password)
                                        .addOnCompleteListener(createTask -> {
                                            hideProgressDialog();
                                            if (createTask.isSuccessful()) {
                                                Log.d(TAG, "createUserWithEmailAndPassword successful");
                                                FirebaseUser currentUser = mAuth.getCurrentUser();
                                                if (currentUser != null) {
                                                    saveUserCredentials(currentUser.getUid(), email, password);
                                                    sendVerificationEmail();
                                                }
                                            } else {
                                                Exception e = createTask.getException();
                                                if (e instanceof FirebaseAuthInvalidCredentialsException) {
                                                    showCustomToast("Invalid email or password");
                                                    Log.e(TAG, "Invalid credentials", e);
                                                } else if (e instanceof FirebaseAuthInvalidUserException) {
                                                    showCustomToast("Email not registered");
                                                    Log.e(TAG, "Email not registered", e);
                                                } else {
                                                    showCustomToast("Authentication failed: " + e.getMessage());
                                                    Log.e(TAG, "Authentication failed", e);
                                                }
                                            }
                                        });
                            }
                        });
            }
        });
    }



    private void switchAccount(String email, String password) {
        mAuth.signOut();
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    hideProgressDialog();
                    if (task.isSuccessful()) {
                        FirebaseUser currentUser = mAuth.getCurrentUser();
                        if (currentUser != null && currentUser.isEmailVerified()) {
                            Log.d(TAG, "Switched to user: " + currentUser.getUid());
                            saveUserCredentials(currentUser.getUid(), email, password);
                            navigateToMain(currentUser.getEmail(), currentUser.getUid());
                        } else {
                            showCustomToast("Email not verified");
                            Log.e(TAG, "Email not verified for user: " + email);
                            navigateToLogin();
                        }
                    } else {
                        showCustomToast("Failed to switch account: " + task.getException().getMessage());
                        Log.e(TAG, "Failed to sign in with user " + email + ": " + task.getException());
                        navigateToLogin();
                    }
                });
    }

    private void showProgressDialog() {
        if (!progressDialog.isShowing()) {
            progressDialog.show();
        }
    }

    private void hideProgressDialog() {
        if (progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }

    private void setupTermsAndPrivacy(TextView textView) {
        String text = "By continuing, you agree to our Terms and Conditions and Privacy Policy";
        SpannableString spannable = new SpannableString(text);

        ClickableSpan termsSpan = new ClickableSpan() {
            @Override
            public void onClick(View widget) {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/terms"));
                startActivity(intent);
            }
        };

        ClickableSpan privacySpan = new ClickableSpan() {
            @Override
            public void onClick(View widget) {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/privacy"));
                startActivity(intent);
            }
        };

        int termsStart = text.indexOf("Terms and Conditions");
        int termsEnd = termsStart + "Terms and Conditions".length();
        int privacyStart = text.indexOf("Privacy Policy");
        int privacyEnd = privacyStart + "Privacy Policy".length();

        spannable.setSpan(termsSpan, termsStart, termsEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        spannable.setSpan(privacySpan, privacyStart, privacyEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        textView.setText(spannable);
        textView.setMovementMethod(LinkMovementMethod.getInstance());
        textView.setHighlightColor(android.R.color.transparent);
    }

    private void sendVerificationEmail() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            currentUser.sendEmailVerification()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Log.d(TAG, "Verification email sent to: " + currentUser.getEmail());
                            runOnUiThread(this::showVerificationDialog);
                            startVerificationCheck();
                        } else {
                            showCustomToast("Failed to send verification email: " + task.getException().getMessage());
                            Log.e(TAG, "Failed to send verification email", task.getException());
                            btnVerify.setEnabled(true);
                            hideProgressDialog();
                        }
                    });
        } else {
            showCustomToast("No user signed in");
            Log.e(TAG, "No user signed in for email verification");
            btnVerify.setEnabled(true);
            hideProgressDialog();
        }
    }

    private void showVerificationDialog() {
        if (verificationDialog != null && verificationDialog.isShowing()) {
            verificationDialog.dismiss();
        }
        verificationDialog = new BottomSheetDialog(this, R.style.DialogAnimation);
        View dialogView = inflater.inflate(R.layout.custom_verification_dialog, null);
        verificationDialog.setContentView(dialogView);

        verificationDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContinue = dialogView.findViewById(R.id.btn_continue);
        btnContinue.setEnabled(false);
        LottieAnimationView lottieAnimation = dialogView.findViewById(R.id.lottie_mail_sent);
        lottieAnimation.playAnimation();

        BottomSheetBehavior<View> behavior = BottomSheetBehavior.from((View) dialogView.getParent());
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        behavior.setDraggable(true);

        verificationDialog.setOnDismissListener(dialog -> {
            etEmail.setText("");
            etPassword.setText("");
            etEmail.setError(null);
            etPassword.setError(null);
            etEmail.setHint("Enter email address");
            etEmail.setHintTextColor(getResources().getColor(android.R.color.darker_gray));
            etPassword.setHint("Enter password");
            etPassword.setHintTextColor(getResources().getColor(android.R.color.darker_gray));
            btnVerify.setText("Verify Email");
            btnVerify.setEnabled(true);
            if (handler != null && verificationCheckRunnable != null) {
                handler.removeCallbacks(verificationCheckRunnable);
                verificationCheckRunnable = null;
            }
            Log.d(TAG, "Verification dialog dismissed, fields and button reset");
        });

        btnContinue.setOnClickListener(v -> {
            verificationDialog.dismiss();
            FirebaseUser currentUser = mAuth.getCurrentUser();
            if (currentUser != null) {
                navigateToPreSetup(currentUser.getEmail(), currentUser.getUid());
            } else {
                showCustomToast("No user signed in");
                Log.e(TAG, "No user signed in after verification");
            }
        });

        verificationDialog.show();
        btnVerify.setText("Continue");
        btnVerify.setEnabled(false);
    }

    private void navigateToMain(String email, String uid) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> userIdSet = new HashSet<>(prefs.getStringSet(KEY_USERS_SET, new HashSet<>()));
        userIdSet.add(uid);
        prefs.edit().putStringSet(KEY_USERS_SET, userIdSet).apply();
        prefs.edit().putString(KEY_CURRENT_USER, uid).apply();

        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.putExtra("email", email);
        intent.putExtra("uid", uid);
        if (getIntent().getBooleanExtra("addAccount", false)) {
            intent.putExtra("newUserId", uid);
            intent.putExtra("email", email);
            setResult(RESULT_OK, intent);
        }
        startActivity(intent);
        Log.d(TAG, "Navigating to MainActivity with email: " + email + ", UID: " + uid);
        finish();
        overridePendingTransition(R.anim.no_animation, R.anim.fade_out_fast);
    }

    private void navigateToPreSetup(String email, String uid) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> userIdSet = new HashSet<>(prefs.getStringSet(KEY_USERS_SET, new HashSet<>()));
        userIdSet.add(uid);
        prefs.edit().putStringSet(KEY_USERS_SET, userIdSet).apply();
        prefs.edit().putString(KEY_CURRENT_USER, uid).apply();

        Intent intent = new Intent(LoginActivity.this, PreSetupActivity.class);
        intent.putExtra("EMAIL", email);
        intent.putExtra("uid", uid);
        if (getIntent().getBooleanExtra("addAccount", false)) {
            intent.putExtra("newUserId", uid);
            intent.putExtra("email", email);
            setResult(RESULT_OK, intent);
        }
        startActivity(intent);
        Log.d(TAG, "Navigating to PreSetupActivity with email: " + email + ", UID: " + uid);
        finish();
        overridePendingTransition(R.anim.no_animation, R.anim.fade_out_fast);
    }

    private void navigateToLogin() {
        Intent intent = new Intent(LoginActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
        overridePendingTransition(R.anim.no_animation, R.anim.fade_out_fast);
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    hideProgressDialog();
                    if (task.isSuccessful()) {
                        FirebaseUser currentUser = mAuth.getCurrentUser();
                        if (currentUser != null) {
                            Log.d(TAG, "Firebase auth with Google successful");
                            saveUserCredentials(currentUser.getUid(), currentUser.getEmail(), null);
                            navigateToPreSetup(currentUser.getEmail(), currentUser.getUid());
                        } else {
                            showCustomToast("Google Sign-In failed: No user found");
                            Log.e(TAG, "Google Sign-In failed: No user found");
                        }
                    } else {
                        showCustomToast("Google Sign-In failed: " + task.getException().getMessage());
                        Log.e(TAG, "Firebase auth with Google failed", task.getException());
                    }
                });
    }

    private void startVerificationCheck() {
        if (verificationCheckRunnable != null) {
            handler.removeCallbacks(verificationCheckRunnable);
            verificationCheckRunnable = null;
        }
        verificationCheckRunnable = new Runnable() {
            @Override
            public void run() {
                FirebaseUser currentUser = mAuth.getCurrentUser();
                if (currentUser != null && verificationDialog != null && verificationDialog.isShowing()) {
                    currentUser.reload().addOnCompleteListener(task -> {
                        if (task.isSuccessful() && currentUser.isEmailVerified()) {
                            runOnUiThread(() -> {
                                View dialogView = verificationDialog.findViewById(android.R.id.content);
                                if (dialogView != null) {
                                    LottieAnimationView lottieAnimation = dialogView.findViewById(R.id.lottie_mail_sent);
                                    if (lottieAnimation != null) {
                                        lottieAnimation.setAnimation(R.raw.success);
                                        lottieAnimation.playAnimation();
                                    }
                                    Button btnContinue = dialogView.findViewById(R.id.btn_continue);
                                    if (btnContinue != null) {
                                        btnContinue.setEnabled(true);
                                    }
                                    btnVerify.setEnabled(true);
                                    Log.d(TAG, "Email verified for: " + currentUser.getEmail());
                                }
                            });
                        } else {
                            handler.postDelayed(this, 500);
                            Log.d(TAG, "Email not yet verified for: " + (currentUser != null ? currentUser.getEmail() : "null"));
                        }
                    }).addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to reload user: " + e.getMessage());
                        handler.postDelayed(this, 500);
                    });
                } else {
                    handler.postDelayed(this, 500);
                    Log.w(TAG, "No user or dialog not showing for verification check");
                }
            }
        };
        handler.post(verificationCheckRunnable);
    }

    private void showCustomToast(String message) {
        View toastView = inflater.inflate(R.layout.custom_toast, null);
        TextView textView = toastView.findViewById(R.id.toast_text);
        textView.setText(message);
        View progressLine = toastView.findViewById(R.id.progress_line);
        progressLine.setScaleX(1f);
        progressLine.setVisibility(View.VISIBLE);

        Toast toast = new Toast(this);
        toast.setGravity(Gravity.BOTTOM | Gravity.END, 16, 50);
        toast.setDuration(Toast.LENGTH_LONG);
        toast.setView(toastView);

        toastView.clearAnimation();
        progressLine.clearAnimation();

        AnimationSet animationSet = new AnimationSet(true);
        animationSet.setInterpolator(new LinearInterpolator());

        TranslateAnimation openAnim = new TranslateAnimation(
                Animation.RELATIVE_TO_PARENT, 1f,
                Animation.RELATIVE_TO_PARENT, 0f,
                Animation.RELATIVE_TO_PARENT, 0f,
                Animation.RELATIVE_TO_PARENT, 0f);
        openAnim.setDuration(100);
        animationSet.addAnimation(openAnim);

        ScaleAnimation progressAnim = new ScaleAnimation(
                1f, 0f, 1f, 1f,
                Animation.RELATIVE_TO_SELF, 0f,
                Animation.RELATIVE_TO_SELF, 0.5f);
        progressAnim.setDuration(1500);
        progressAnim.setInterpolator(new LinearInterpolator());
        progressAnim.setAnimationListener(new Animation.AnimationListener() {
            @Override
            public void onAnimationStart(Animation animation) {}
            @Override
            public void onAnimationEnd(Animation animation) {
                progressLine.setVisibility(View.GONE);
                toastView.setVisibility(View.GONE);
            }
            @Override
            public void onAnimationRepeat(Animation animation) {}
        });
        progressLine.startAnimation(progressAnim);

        toastView.startAnimation(animationSet);

        handler.postDelayed(() -> {
            toast.cancel();
            progressLine.clearAnimation();
            toastView.clearAnimation();
        }, 1600);

        toast.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handler != null && verificationCheckRunnable != null) {
            handler.removeCallbacks(verificationCheckRunnable);
            verificationCheckRunnable = null;
        }
        if (verificationDialog != null && verificationDialog.isShowing()) {
            verificationDialog.dismiss();
            verificationDialog = null;
        }
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
        overridePendingTransition(R.anim.no_animation, R.anim.fade_out_fast);
    }
}
