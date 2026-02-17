package com.nourishnest.app;

import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private FirebaseAuth mAuth;
    private DatabaseReference kidsDataRef;
    private RelativeLayout preloaderView;
    private LinearLayout bottomNavigationView;
    private String currentFragmentTag = "home";
    private String childName;
    private String dateOfBirth;
    private String uid;
    private String email;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.fade_in_fast, R.anim.no_animation);
        setContentView(R.layout.activity_main);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        // Set status bar to match theme
        int statusBarColor = ContextCompat.getColor(this, R.color.nn_background);
        getWindow().setStatusBarColor(statusBarColor);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int current = getWindow().getDecorView().getSystemUiVisibility();
            boolean isNight = (getResources().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration.UI_MODE_NIGHT_YES;
            if (isNight) {
                current &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            } else {
                current |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            getWindow().getDecorView().setSystemUiVisibility(current);
        }

        // Initialize Firebase
        FirebaseApp.initializeApp(this);
        mAuth = FirebaseAuth.getInstance();
        kidsDataRef = FirebaseDatabase.getInstance().getReference("kids_data");

        // Initialize views
        preloaderView = findViewById(R.id.preloader_view);
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        // Retrieve intent extras
        Intent intent = getIntent();
        uid = intent.getStringExtra("uid");
        email = intent.getStringExtra("email");

        // Check authentication state immediately
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null && currentUser.isEmailVerified() && (uid == null || currentUser.getUid().equals(uid))) {
            Log.d(TAG, "User is authenticated and email verified: " + currentUser.getUid());
            uid = currentUser.getUid();
            email = currentUser.getEmail();
            preloaderView.setVisibility(View.VISIBLE);
            fetchKidsDataAndLoadFragment();
        } else {
            Log.d(TAG, "No user is signed in or email not verified or UID mismatch: " +
                    "currentUser=" + (currentUser != null ? currentUser.getUid() : "null") +
                    ", isEmailVerified=" + (currentUser != null ? currentUser.isEmailVerified() : false) +
                    ", intentUid=" + uid);
            navigateToLogin();
            return;
        }

        // Set up navigation click listeners
        setupNavigationListeners();
    }

    public void reloadForUser(String userId) {
        uid = userId;
        preloaderView.setVisibility(View.VISIBLE);
        fetchKidsDataAndLoadFragment();
    }

    private void fetchKidsDataAndLoadFragment() {
        kidsDataRef.child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    childName = dataSnapshot.child("childName").getValue(String.class);
                    dateOfBirth = dataSnapshot.child("dateOfBirth").getValue(String.class);
                    Log.d(TAG, "Fetched child data: name=" + childName + ", dob=" + dateOfBirth);
                } else {
                    Log.w(TAG, "No child data found for UID: " + uid);
                    childName = "there";
                    dateOfBirth = null;
                }
                loadHomeFragment();
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e(TAG, "Failed to fetch kids data: " + databaseError.getMessage());
                childName = "there";
                dateOfBirth = null;
                loadHomeFragment();
            }
        });
    }

    private void loadHomeFragment() {
        preloaderView.setVisibility(View.GONE);
        bottomNavigationView.setVisibility(View.VISIBLE);
        findViewById(R.id.fragment_container).setVisibility(View.VISIBLE);
        Fragment fragment = new HomeFragment();
        Bundle bundle = new Bundle();
        bundle.putString("childName", childName != null ? childName : "there");
        bundle.putString("dateOfBirth", dateOfBirth);
        fragment.setArguments(bundle);
        loadFragment(fragment, "home");
        currentFragmentTag = "home";
        overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast);
    }

    private void setupNavigationListeners() {
        LinearLayout navHome = findViewById(R.id.nav_home);
        LinearLayout navRecipes = findViewById(R.id.nav_recipes);
        LinearLayout navChatbot = findViewById(R.id.nav_chatbot);
        LinearLayout navGrocery = findViewById(R.id.nav_grocery);
        LinearLayout navProfile = findViewById(R.id.nav_profile);

        navHome.setOnClickListener(v -> selectFragment("home"));
        navRecipes.setOnClickListener(v -> selectFragment("recipes"));
        navChatbot.setOnClickListener(v -> selectFragment("chatbot"));
        navGrocery.setOnClickListener(v -> selectFragment("grocery"));
        navProfile.setOnClickListener(v -> selectFragment("profile"));
    }

    private void selectFragment(String tag) {
        if (tag.equals(currentFragmentTag)) return;

        resetNavigationState();

        int activeColor = ContextCompat.getColor(this, R.color.nav_active);
        if (tag.equals("chatbot")) {
            activeColor = ContextCompat.getColor(this, R.color.nn_secondary);
        }

        int inactiveColor = ContextCompat.getColor(this, R.color.nav_inactive);

        LinearLayout selectedNav;
        ImageView selectedIcon;
        TextView selectedText;
        Fragment fragment;

        switch (tag) {
            case "home":
                selectedNav = findViewById(R.id.nav_home);
                selectedIcon = findViewById(R.id.nav_home_icon);
                selectedText = findViewById(R.id.nav_home_text);
                fragment = new HomeFragment();
                Bundle homeBundle = new Bundle();
                homeBundle.putString("childName", childName != null ? childName : "there");
                homeBundle.putString("dateOfBirth", dateOfBirth);
                fragment.setArguments(homeBundle);
                break;
            case "recipes":
                selectedNav = findViewById(R.id.nav_recipes);
                selectedIcon = findViewById(R.id.nav_recipes_icon);
                selectedText = findViewById(R.id.nav_recipes_text);
                fragment = new RecipesFragment();
                break;
            case "chatbot":
                selectedNav = findViewById(R.id.nav_chatbot);
                selectedIcon = findViewById(R.id.nav_chatbot_icon);
                selectedText = findViewById(R.id.nav_chatbot_text);
                fragment = new ChatbotFragment();
                Bundle chatbotBundle = new Bundle();
                chatbotBundle.putString("childName", childName != null ? childName : "there");
                chatbotBundle.putString("dateOfBirth", dateOfBirth);
                fragment.setArguments(chatbotBundle);
                break;
            case "grocery":
                selectedNav = findViewById(R.id.nav_grocery);
                selectedIcon = findViewById(R.id.nav_grocery_icon);
                selectedText = findViewById(R.id.nav_grocery_text);
                fragment = new GroceryFragment();
                break;
            case "profile":
                selectedNav = findViewById(R.id.nav_profile);
                selectedIcon = findViewById(R.id.nav_profile_icon);
                selectedText = findViewById(R.id.nav_profile_text);
                fragment = new ProfileFragment();
                break;
            default:
                return;
        }

        selectedIcon.setColorFilter(activeColor);
        selectedText.setTextColor(activeColor);

        loadFragment(fragment, tag);
        currentFragmentTag = tag;
    }

    private void resetNavigationState() {
        int inactiveColor = ContextCompat.getColor(this, R.color.nav_inactive);
        int[] navIds = {R.id.nav_home, R.id.nav_recipes, R.id.nav_chatbot, R.id.nav_grocery, R.id.nav_profile};
        int[] iconIds = {R.id.nav_home_icon, R.id.nav_recipes_icon, R.id.nav_chatbot_icon, R.id.nav_grocery_icon, R.id.nav_profile_icon};
        int[] textIds = {R.id.nav_home_text, R.id.nav_recipes_text, R.id.nav_chatbot_text, R.id.nav_grocery_text, R.id.nav_profile_text};

        for (int i = 0; i < navIds.length; i++) {
            ImageView icon = findViewById(iconIds[i]);
            TextView text = findViewById(textIds[i]);
            if (icon != null && text != null) {
                icon.setColorFilter(inactiveColor);
                text.setTextColor(inactiveColor);
            }
        }
    }

    private void navigateToLogin() {
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        startActivity(intent);
        Log.d(TAG, "Navigating to LoginActivity");
        finish();
        overridePendingTransition(R.anim.no_animation, R.anim.fade_out_fast);
    }

    private void loadFragment(Fragment fragment, String tag) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.setCustomAnimations(R.anim.fade_in_fast, R.anim.fade_out_fast);
        transaction.replace(R.id.fragment_container, fragment, tag);
        transaction.commitNow();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        overridePendingTransition(R.anim.no_animation, R.anim.fade_out_fast);
    }
}
