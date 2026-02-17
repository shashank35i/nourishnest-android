package com.nourishnest.app;

import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import android.util.Log;

public class TodaysPlanFragment extends Fragment {
    private DatabaseReference recipesRef;
    private String allergies;
    private List<String> recipeIds = new ArrayList<>();
    private List<String> recipeTitles = new ArrayList<>();
    private List<String> recipeImages = new ArrayList<>();
    private List<String> recipeAges = new ArrayList<>();
    private SharedPreferences prefs;
    private static final String PREFS_NAME = "TodaysPlanCache";
    private static final String KEY_CACHE_DAY = "cache_day";
    private static final String KEY_RECIPE_IDS = "recipe_ids";
    private static final String KEY_RECIPE_TITLES = "recipe_titles";
    private static final String KEY_RECIPE_IMAGES = "recipe_images";
    private static final String KEY_RECIPE_AGES = "recipe_ages";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_plan, container, false);

        int statusBarColor = ContextCompat.getColor(requireContext(), R.color.nn_background);
        requireActivity().getWindow().setStatusBarColor(statusBarColor);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int current = requireActivity().getWindow().getDecorView().getSystemUiVisibility();
            boolean isNight = (getResources().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration.UI_MODE_NIGHT_YES;
            if (isNight) {
                current &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            } else {
                current |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            requireActivity().getWindow().getDecorView().setSystemUiVisibility(current);
        }

        // Initialize SharedPreferences
        prefs = requireContext().getSharedPreferences(PREFS_NAME, requireActivity().MODE_PRIVATE);
        allergies = getArguments() != null ? getArguments().getString("allergies") : "";
        recipesRef = FirebaseDatabase.getInstance().getReference("recipes");

        // Initialize views
        LinearLayout breakfastContainer = view.findViewById(R.id.breakfast_container);
        LinearLayout lunchContainer = view.findViewById(R.id.lunch_container);
        LinearLayout snackContainer = view.findViewById(R.id.snack_container);
        LinearLayout dinnerContainer = view.findViewById(R.id.dinner_container);
        TextView breakfastName = view.findViewById(R.id.breakfast_name);
        TextView lunchName = view.findViewById(R.id.lunch_name);
        TextView snackName = view.findViewById(R.id.snack_name);
        TextView dinnerName = view.findViewById(R.id.dinner_name);
        TextView breakfastTime = view.findViewById(R.id.breakfast_time);
        TextView lunchTime = view.findViewById(R.id.lunch_time);
        TextView snackTime = view.findViewById(R.id.snack_time);
        TextView dinnerTime = view.findViewById(R.id.dinner_time);
        TextView breakfastDuration = view.findViewById(R.id.breakfast_duration);
        TextView lunchDuration = view.findViewById(R.id.lunch_duration);
        TextView snackDuration = view.findViewById(R.id.snack_duration);
        TextView dinnerDuration = view.findViewById(R.id.dinner_duration);
        ImageView breakfastImage = view.findViewById(R.id.breakfast_image);
        ImageView lunchImage = view.findViewById(R.id.lunch_image);
        ImageView snackImage = view.findViewById(R.id.snack_image);
        ImageView dinnerImage = view.findViewById(R.id.dinner_image);
        ImageView backButton = view.findViewById(R.id.back_button);

        // Apply fonts
        breakfastName.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));
        lunchName.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));
        snackName.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));
        dinnerName.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));
        breakfastTime.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        lunchTime.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        snackTime.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        dinnerTime.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        breakfastDuration.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        lunchDuration.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        snackDuration.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        dinnerDuration.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));

        // Back button click listener
        backButton.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        // Check cache before fetching from Firebase
        if (isCacheValid()) {
            loadFromCache();
            updateRecipeUI(view);
        } else {
            fetchDailyRecipes();
        }

        // Set click listeners for meal containers
        breakfastContainer.setOnClickListener(v -> {
            if (!recipeIds.isEmpty()) {
                startRecipeFragment(0);
            }
        });
        lunchContainer.setOnClickListener(v -> {
            if (recipeIds.size() > 1) {
                startRecipeFragment(1);
            }
        });
        snackContainer.setOnClickListener(v -> {
            if (recipeIds.size() > 2) {
                startRecipeFragment(2);
            }
        });
        dinnerContainer.setOnClickListener(v -> {
            if (recipeIds.size() > 3) {
                startRecipeFragment(3);
            }
        });

        return view;
    }

    private boolean isCacheValid() {
        int cachedDay = prefs.getInt(KEY_CACHE_DAY, -1);
        Calendar today = Calendar.getInstance();
        int currentDay = today.get(Calendar.DAY_OF_YEAR);
        return cachedDay == currentDay && prefs.contains(KEY_RECIPE_IDS);
    }

    private void loadFromCache() {
        recipeIds.clear();
        recipeTitles.clear();
        recipeImages.clear();
        recipeAges.clear();

        String ids = prefs.getString(KEY_RECIPE_IDS, "");
        String titles = prefs.getString(KEY_RECIPE_TITLES, "");
        String images = prefs.getString(KEY_RECIPE_IMAGES, "");
        String ages = prefs.getString(KEY_RECIPE_AGES, "");

        if (!ids.isEmpty()) {
            String[] idArray = ids.split(";");
            String[] titleArray = titles.split(";");
            String[] imageArray = images.split(";");
            String[] ageArray = ages.split(";");

            for (int i = 0; i < idArray.length; i++) {
                recipeIds.add(idArray[i]);
                recipeTitles.add(titleArray[i]);
                recipeImages.add(imageArray[i]);
                recipeAges.add(ageArray[i]);
            }
        }
    }

    private void saveToCache() {
        // Save today's recipes to SharedPreferences cache
        SharedPreferences.Editor editor = prefs.edit();
        Calendar today = Calendar.getInstance();
        editor.putInt(KEY_CACHE_DAY, today.get(Calendar.DAY_OF_YEAR));
        editor.putString(KEY_RECIPE_IDS, String.join(";", recipeIds));
        editor.putString(KEY_RECIPE_TITLES, String.join(";", recipeTitles));
        editor.putString(KEY_RECIPE_IMAGES, String.join(";", recipeImages));
        editor.putString(KEY_RECIPE_AGES, String.join(";", recipeAges));
        editor.apply();

        // Save to history in RecipeHistoryCache
        SharedPreferences historyPrefs = requireContext().getSharedPreferences("RecipeHistoryCache", requireActivity().MODE_PRIVATE);
        SharedPreferences.Editor historyEditor = historyPrefs.edit();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String currentDate = sdf.format(new Date());

        // Load existing history
        String historyJson = historyPrefs.getString("recipe_history", "");
        JSONArray historyArray;
        try {
            historyArray = historyJson.isEmpty() ? new JSONArray() : new JSONArray(historyJson);
        } catch (JSONException e) {
            historyArray = new JSONArray();
            Log.e("TodaysPlanFragment", "Error parsing history JSON: " + e.getMessage());
        }

        // Remove existing entry for today, if any
        JSONArray newHistoryArray = new JSONArray();
        for (int i = 0; i < historyArray.length(); i++) {
            try {
                JSONObject entry = historyArray.getJSONObject(i);
                if (!entry.getString("date").equals(currentDate)) {
                    newHistoryArray.put(entry);
                }
            } catch (JSONException e) {
                Log.e("TodaysPlanFragment", "Error processing history entry: " + e.getMessage());
            }
        }

        // Create new entry for today
        try {
            JSONObject entryObj = new JSONObject();
            entryObj.put("date", currentDate);
            JSONArray recipesArray = new JSONArray();
            for (int i = 0; i < recipeIds.size(); i++) {
                JSONObject recipeObj = new JSONObject();
                recipeObj.put("id", recipeIds.get(i));
                recipeObj.put("title", recipeTitles.get(i));
                recipeObj.put("image", recipeImages.get(i));
                recipeObj.put("age", recipeAges.get(i));
                recipesArray.put(recipeObj);
            }
            entryObj.put("recipes", recipesArray);
            newHistoryArray.put(entryObj);
        } catch (JSONException e) {
            Log.e("TodaysPlanFragment", "Error creating history entry: " + e.getMessage());
        }

        // Save updated history
        historyEditor.putString("recipe_history", newHistoryArray.toString());
        historyEditor.apply();
    }

    private void fetchDailyRecipes() {
        recipesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<DataSnapshot> validRecipes = new ArrayList<>();
                for (DataSnapshot recipeSnapshot : snapshot.getChildren()) {
                    String ingredients = recipeSnapshot.child("ingredients").getValue(String.class);
                    if (ingredients != null && !containsAllergen(ingredients)) {
                        validRecipes.add(recipeSnapshot);
                    }
                }

                Calendar today = Calendar.getInstance();
                int dayOfYear = today.get(Calendar.DAY_OF_YEAR);
                int recipeCount = validRecipes.size();
                if (recipeCount > 0) {
                    recipeIds.clear();
                    recipeTitles.clear();
                    recipeImages.clear();
                    recipeAges.clear();

                    // Select up to 4 recipes for the day
                    for (int i = 0; i < 4 && i < recipeCount; i++) {
                        int index = (dayOfYear + i) % recipeCount;
                        DataSnapshot recipe = validRecipes.get(index);
                        recipeIds.add(recipe.getKey());
                        recipeTitles.add(recipe.child("title").getValue(String.class));
                        recipeImages.add(recipe.child("image").getValue(String.class));
                        recipeAges.add(recipe.child("age").getValue(String.class));
                    }

                    saveToCache();
                    updateRecipeUI(getView());
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Handle error
            }
        });
    }

    private boolean containsAllergen(String ingredients) {
        if (allergies == null || allergies.isEmpty()) return false;
        String[] allergens = allergies.split(",");
        for (String allergen : allergens) {
            if (ingredients.toLowerCase().contains(allergen.trim().toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    private void updateRecipeUI(View view) {
        TextView breakfastName = view.findViewById(R.id.breakfast_name);
        TextView lunchName = view.findViewById(R.id.lunch_name);
        TextView snackName = view.findViewById(R.id.snack_name);
        TextView dinnerName = view.findViewById(R.id.dinner_name);
        ImageView breakfastImage = view.findViewById(R.id.breakfast_image);
        ImageView lunchImage = view.findViewById(R.id.lunch_image);
        ImageView snackImage = view.findViewById(R.id.snack_image);
        ImageView dinnerImage = view.findViewById(R.id.dinner_image);

        if (recipeTitles.size() > 0) {
            breakfastName.setText(recipeTitles.get(0));
            int imageResId = getResources().getIdentifier(recipeImages.get(0), "drawable", requireContext().getPackageName());
            breakfastImage.setImageResource(imageResId != 0 ? imageResId : R.drawable.default_recipe_image);
        }
        if (recipeTitles.size() > 1) {
            lunchName.setText(recipeTitles.get(1));
            int imageResId = getResources().getIdentifier(recipeImages.get(1), "drawable", requireContext().getPackageName());
            lunchImage.setImageResource(imageResId != 0 ? imageResId : R.drawable.default_recipe_image);
        }
        if (recipeTitles.size() > 2) {
            snackName.setText(recipeTitles.get(2));
            int imageResId = getResources().getIdentifier(recipeImages.get(2), "drawable", requireContext().getPackageName());
            snackImage.setImageResource(imageResId != 0 ? imageResId : R.drawable.default_recipe_image);
        }
        if (recipeTitles.size() > 3) {
            dinnerName.setText(recipeTitles.get(3));
            int imageResId = getResources().getIdentifier(recipeImages.get(3), "drawable", requireContext().getPackageName());
            dinnerImage.setImageResource(imageResId != 0 ? imageResId : R.drawable.default_recipe_image);
        }
    }

    private void startRecipeFragment(int index) {
        RecipesDetailsFragment recipesDetailsFragment = new RecipesDetailsFragment();
        Bundle bundle = new Bundle();
        bundle.putString("recipeId", recipeIds.get(index));
        bundle.putString("allergies", allergies);
        bundle.putString("image", recipeImages.get(index));
        recipesDetailsFragment.setArguments(bundle);

        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, recipesDetailsFragment)
                .addToBackStack(null)
                .setCustomAnimations(
                        R.anim.enter_from_right,
                        R.anim.exit_to_left,
                        R.anim.enter_from_left,
                        R.anim.exit_to_right)
                .commit();
    }
}
