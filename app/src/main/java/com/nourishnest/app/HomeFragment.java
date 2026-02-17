package com.nourishnest.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityOptionsCompat;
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

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private DatabaseReference recipesRef;
    private String allergies;
    private List<String> recipeIds = new ArrayList<>();
    private List<String> recipeTitles = new ArrayList<>();
    private List<String> recipeDescriptions = new ArrayList<>();
    private List<String> recipeImages = new ArrayList<>();
    private List<String> recipeAges = new ArrayList<>();
    private SharedPreferences sharedPreferences;
    private static final String PREF_NAME = "RecipeCache";
    private static final String PREF_DAY_OF_YEAR = "dayOfYear";
    private static final String PREF_RECIPE_IDS = "recipeIds";
    private static final String PREF_RECIPE_TITLES = "recipeTitles";
    private static final String PREF_RECIPE_DESCRIPTIONS = "recipeDescriptions";
    private static final String PREF_RECIPE_IMAGES = "recipeImages";
    private static final String PREF_RECIPE_AGES = "recipeAges";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        TextView tvGreeting = view.findViewById(R.id.tv_greeting);
        TextView tvAge = view.findViewById(R.id.tv_age);
        LinearLayout recipe1Container = view.findViewById(R.id.recipe_1_container);
        LinearLayout recipe2Container = view.findViewById(R.id.recipe_2_container);
        TextView recipe1Title = view.findViewById(R.id.recipe_1_title);
        TextView recipe1Description = view.findViewById(R.id.recipe_1_description);
        TextView recipe1Age = view.findViewById(R.id.recipe_1_age);
        TextView recipe2Title = view.findViewById(R.id.recipe_2_title);
        TextView recipe2Description = view.findViewById(R.id.recipe_2_description);
        TextView recipe2Age = view.findViewById(R.id.recipe_2_age);
        ImageView recipe1Image = view.findViewById(R.id.recipe_1_image);
        ImageView recipe2Image = view.findViewById(R.id.recipe_2_image);

        // Action button containers
        LinearLayout todaysPlanButton = view.findViewById(R.id.todays_plan_container);
        LinearLayout historyButton = view.findViewById(R.id.history_container);
        LinearLayout learnButton = view.findViewById(R.id.learn_container);

        // Apply fonts to TextViews
        tvGreeting.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));
        tvAge.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        recipe1Title.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));
        recipe1Description.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        recipe1Age.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));
        recipe2Title.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));
        recipe2Description.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        recipe2Age.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));

        recipesRef = FirebaseDatabase.getInstance().getReference("recipes");
        sharedPreferences = requireContext().getSharedPreferences(PREF_NAME, requireContext().MODE_PRIVATE);

        Bundle args = getArguments();
        String childName = args != null ? args.getString("childName", "there") : "there";
        String dateOfBirth = args != null ? args.getString("dateOfBirth", null) : null;
        allergies = args != null ? args.getString("allergies", "") : "";

        tvGreeting.setText("Hi " + childName + "!");
        if (dateOfBirth != null) {
            String ageText = calculateAge(dateOfBirth);
            tvAge.setText("(Age: " + ageText + ")");
        } else {
            tvAge.setText("(Age: Not available)");
        }

        // Navigate to TodaysPlanFragment
        todaysPlanButton.setOnClickListener(v -> {
            TodaysPlanFragment todaysPlanFragment = new TodaysPlanFragment();
            Bundle bundle = new Bundle();
            bundle.putString("allergies", allergies);
            todaysPlanFragment.setArguments(bundle);

            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, todaysPlanFragment)
                    .addToBackStack(null)
                    .setCustomAnimations(
                            R.anim.enter_from_right,
                            R.anim.exit_to_left,
                            R.anim.enter_from_left,
                            R.anim.exit_to_right)
                    .commit();
        });

        // Navigate to RecipeHistoryFragment
        historyButton.setOnClickListener(v -> {
            RecipeHistoryFragment historyFragment = new RecipeHistoryFragment();
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, historyFragment)
                    .addToBackStack(null)
                    .setCustomAnimations(
                            R.anim.enter_from_right,
                            R.anim.exit_to_left,
                            R.anim.enter_from_left,
                            R.anim.exit_to_right)
                    .commit();
        });

        // Navigate to LearnFragment
        learnButton.setOnClickListener(v -> {
            LearnFragment learnFragment = new LearnFragment();
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, learnFragment)
                    .addToBackStack(null)
                    .setCustomAnimations(
                            R.anim.enter_from_right,
                            R.anim.exit_to_left,
                            R.anim.enter_from_left,
                            R.anim.exit_to_right)
                    .commit();
        });

        // Navigate to RecipesFragment for recipe 1
        recipe1Container.setOnClickListener(v -> {
            if (!recipeIds.isEmpty()) {
                RecipesDetailsFragment recipesFragment = new RecipesDetailsFragment();
                Bundle bundle = new Bundle();
                bundle.putString("recipeId", recipeIds.get(0));
                bundle.putString("allergies", allergies);
                bundle.putString("image", recipeImages.get(0));
                recipesFragment.setArguments(bundle);

                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, recipesFragment)
                        .addToBackStack(null)
                        .setCustomAnimations(
                                R.anim.enter_from_right,
                                R.anim.exit_to_left,
                                R.anim.enter_from_left,
                                R.anim.exit_to_right)
                        .commit();
            }
        });

        // Navigate to RecipesFragment for recipe 2
        recipe2Container.setOnClickListener(v -> {
            if (recipeIds.size() > 1) {
                RecipesDetailsFragment recipesFragment = new RecipesDetailsFragment();
                Bundle bundle = new Bundle();
                bundle.putString("recipeId", recipeIds.get(1));
                bundle.putString("allergies", allergies);
                bundle.putString("image", recipeImages.get(1));
                recipesFragment.setArguments(bundle);

                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, recipesFragment)
                        .addToBackStack(null)
                        .setCustomAnimations(
                                R.anim.enter_from_right,
                                R.anim.exit_to_left,
                                R.anim.enter_from_left,
                                R.anim.exit_to_right)
                        .commit();
            }
        });

        // Load cached recipes or fetch from Firebase
        loadRecipes();

        return view;
    }

    private boolean loadCachedRecipes() {
        String cachedIds = sharedPreferences.getString(PREF_RECIPE_IDS, "");
        String cachedTitles = sharedPreferences.getString(PREF_RECIPE_TITLES, "");
        String cachedDescriptions = sharedPreferences.getString(PREF_RECIPE_DESCRIPTIONS, "");
        String cachedImages = sharedPreferences.getString(PREF_RECIPE_IMAGES, "");
        String cachedAges = sharedPreferences.getString(PREF_RECIPE_AGES, "");

        if (cachedIds.isEmpty()) return false;

        recipeIds.clear();
        recipeTitles.clear();
        recipeDescriptions.clear();
        recipeImages.clear();
        recipeAges.clear();

        String[] ids = cachedIds.split(";");
        String[] titles = cachedTitles.split(";");
        String[] descriptions = cachedDescriptions.split(";");
        String[] images = cachedImages.split(";");
        String[] ages = cachedAges.split(";");

        if (ids.length == 0) return false;

        for (int i = 0; i < ids.length; i++) {
            recipeIds.add(ids[i]);
            recipeTitles.add(i < titles.length ? titles[i] : "");
            recipeDescriptions.add(i < descriptions.length ? descriptions[i] : "");
            recipeImages.add(i < images.length ? images[i] : "");
            recipeAges.add(i < ages.length ? ages[i] : "");
        }
        return true;
    }

    private void saveCachedRecipes() {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Calendar today = Calendar.getInstance();
        editor.putInt(PREF_DAY_OF_YEAR, today.get(Calendar.DAY_OF_YEAR));
        editor.putString(PREF_RECIPE_IDS, String.join(";", recipeIds));
        editor.putString(PREF_RECIPE_TITLES, String.join(";", recipeTitles));
        editor.putString(PREF_RECIPE_DESCRIPTIONS, String.join(";", recipeDescriptions));
        editor.putString(PREF_RECIPE_IMAGES, String.join(";", recipeImages));
        editor.putString(PREF_RECIPE_AGES, String.join(";", recipeAges));
        editor.apply();

        // Save to history
        SharedPreferences historyPrefs = requireContext().getSharedPreferences("RecipeHistoryCache", requireActivity().MODE_PRIVATE);
        SharedPreferences.Editor historyEditor = historyPrefs.edit();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String currentDate = sdf.format(new Date()); // Renamed 'today' to 'currentDate'

        // Load existing history
        String historyJson = historyPrefs.getString("recipe_history", "");
        JSONArray historyArray;
        try {
            historyArray = historyJson.isEmpty() ? new JSONArray() : new JSONArray(historyJson);
        } catch (JSONException e) {
            historyArray = new JSONArray();
        }

        // Remove existing entry for today
        JSONArray newHistoryArray = new JSONArray();
        for (int i = 0; i < historyArray.length(); i++) {
            try {
                JSONObject entry = historyArray.getJSONObject(i);
                if (!entry.getString("date").equals(currentDate)) {
                    newHistoryArray.put(entry);
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        // Add new entry for today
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
            e.printStackTrace();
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
                    int index1 = dayOfYear % recipeCount;
                    int index2 = (dayOfYear + 1) % recipeCount;

                    recipeIds.clear();
                    recipeTitles.clear();
                    recipeDescriptions.clear();
                    recipeImages.clear();
                    recipeAges.clear();

                    DataSnapshot recipe1 = validRecipes.get(index1);
                    recipeIds.add(recipe1.getKey());
                    recipeTitles.add(recipe1.child("title").getValue(String.class));
                    recipeDescriptions.add(recipe1.child("description").getValue(String.class));
                    recipeImages.add(recipe1.child("image").getValue(String.class));
                    recipeAges.add(recipe1.child("age").getValue(String.class));

                    if (recipeCount > 1) {
                        DataSnapshot recipe2 = validRecipes.get(index2);
                        recipeIds.add(recipe2.getKey());
                        recipeTitles.add(recipe2.child("title").getValue(String.class));
                        recipeDescriptions.add(recipe2.child("description").getValue(String.class));
                        recipeImages.add(recipe2.child("image").getValue(String.class));
                        recipeAges.add(recipe2.child("age").getValue(String.class));
                    }

                    saveCachedRecipes();
                    updateRecipeUI();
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

    private void updateRecipeUI() {
        View view = getView();
        if (view != null) {
            TextView recipe1Title = view.findViewById(R.id.recipe_1_title);
            TextView recipe1Description = view.findViewById(R.id.recipe_1_description);
            TextView recipe1Age = view.findViewById(R.id.recipe_1_age);
            ImageView recipe1Image = view.findViewById(R.id.recipe_1_image);
            TextView recipe2Title = view.findViewById(R.id.recipe_2_title);
            TextView recipe2Description = view.findViewById(R.id.recipe_2_description);
            TextView recipe2Age = view.findViewById(R.id.recipe_2_age);
            ImageView recipe2Image = view.findViewById(R.id.recipe_2_image);

            if (recipeTitles.size() > 0) {
                recipe1Title.setText(recipeTitles.get(0));
                recipe1Description.setText(recipeDescriptions.get(0));
                recipe1Age.setText(recipeAges.get(0));
                int imageResId1 = getResources().getIdentifier(recipeImages.get(0), "drawable", requireActivity().getPackageName());
                recipe1Image.setImageResource(imageResId1 != 0 ? imageResId1 : R.drawable.default_recipe_image);
            }
            if (recipeTitles.size() > 1) {
                recipe2Title.setText(recipeTitles.get(1));
                recipe2Description.setText(recipeDescriptions.get(1));
                recipe2Age.setText(recipeAges.get(1));
                int imageResId2 = getResources().getIdentifier(recipeImages.get(1), "drawable", requireActivity().getPackageName());
                recipe2Image.setImageResource(imageResId2 != 0 ? imageResId2 : R.drawable.default_recipe_image);
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        loadRecipes();
    }

    private void loadRecipes() {
        Calendar today = Calendar.getInstance();
        int currentDayOfYear = today.get(Calendar.DAY_OF_YEAR);
        int cachedDayOfYear = sharedPreferences.getInt(PREF_DAY_OF_YEAR, -1);

        if (currentDayOfYear == cachedDayOfYear && loadCachedRecipes()) {
            updateRecipeUI();
        } else {
            fetchDailyRecipes();
        }
    }

    private String calculateAge(String dateOfBirth) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
            Date dob = sdf.parse(dateOfBirth);
            Calendar dobCal = Calendar.getInstance();
            dobCal.setTime(dob);
            Calendar today = Calendar.getInstance();

            int years = today.get(Calendar.YEAR) - dobCal.get(Calendar.YEAR);
            int months = today.get(Calendar.MONTH) - dobCal.get(Calendar.MONTH);
            int days = today.get(Calendar.DAY_OF_MONTH) - dobCal.get(Calendar.DAY_OF_MONTH);

            if (days < 0) {
                months--;
                days += today.getActualMaximum(Calendar.DAY_OF_MONTH);
            }
            if (months < 0) {
                years--;
                months += 12;
            }

            if (years > 0) {
                return years + (years == 1 ? " year" : " years");
            } else if (months > 0) {
                return months + (months == 1 ? " month" : " months");
            } else {
                return days + (days == 1 ? " day" : " days");
            }
        } catch (ParseException e) {
            return "Not available";
        }
    }
}
