package com.nourishnest.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GroceryFragment extends Fragment {
    private static final String TAG = "GroceryFragment";
    private static final String PREF_NAME = "GroceryPrefs";
    private static final String KEY_PANTRY_ITEMS = "pantry_items";
    private static final String KEY_PANTRY_TIMESTAMP = "pantry_timestamp";
    private static final String KEY_VEGGIES = "veggies";
    private static final String KEY_FRUITS = "fruits";
    private static final String KEY_GRAINS = "grains";
    private static final String KEY_DAIRY = "dairy";
    private static final String KEY_PANTRY = "pantry";
    private DatabaseReference recipesRef;
    private String allergies;
    private LinearLayout veggiesContainer;
    private LinearLayout fruitsContainer;
    private LinearLayout grainsContainer;
    private LinearLayout dairyContainer;
    private LinearLayout pantryContainer;
    private LinearLayout veggiesHeader;
    private LinearLayout fruitsHeader;
    private LinearLayout grainsHeader;
    private LinearLayout dairyHeader;
    private LinearLayout pantryHeader;
    private List<String> localPantryItems;
    private SharedPreferences prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_grocery, container, false);

        // Initialize SharedPreferences
        prefs = requireContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        // Initialize Firebase
        recipesRef = FirebaseDatabase.getInstance().getReference("recipes");

        // Initialize views
        Button generateButton = view.findViewById(R.id.generate_button);
        veggiesHeader = view.findViewById(R.id.veggies_header);
        fruitsHeader = view.findViewById(R.id.fruits_header);
        grainsHeader = view.findViewById(R.id.grains_header);
        dairyHeader = view.findViewById(R.id.dairy_header);
        pantryHeader = view.findViewById(R.id.pantry_header);
        veggiesContainer = view.findViewById(R.id.veggies_container);
        fruitsContainer = view.findViewById(R.id.fruits_container);
        grainsContainer = view.findViewById(R.id.grains_container);
        dairyContainer = view.findViewById(R.id.dairy_container);
        pantryContainer = view.findViewById(R.id.pantry_container);
        FloatingActionButton fabAdd = view.findViewById(R.id.fab_add);

        // Initialize local pantry items
        localPantryItems = new ArrayList<>();

        // Get allergies from arguments
        if (getArguments() != null) {
            allergies = getArguments().getString("allergies");
            Log.d(TAG, "Received allergies: " + allergies);
        } else {
            Log.w(TAG, "No allergies received in arguments");
        }

        // Load cached data
        loadCachedData();

        // Set up generate button click listener
        generateButton.setOnClickListener(v -> fetchFeaturedRecipeIngredients());

        // Set up FAB click listener
        fabAdd.setOnClickListener(v -> showAddItemDialog());

        return view;
    }

    private void loadCachedData() {
        // Clear all containers and hide headers
        veggiesContainer.removeAllViews();
        fruitsContainer.removeAllViews();
        grainsContainer.removeAllViews();
        dairyContainer.removeAllViews();
        pantryContainer.removeAllViews();
        veggiesHeader.setVisibility(View.GONE);
        fruitsHeader.setVisibility(View.GONE);
        grainsHeader.setVisibility(View.GONE);
        dairyHeader.setVisibility(View.GONE);
        pantryHeader.setVisibility(View.GONE);

        // Load pantry items with expiration check
        long currentTime = System.currentTimeMillis();
        long timestamp = prefs.getLong(KEY_PANTRY_TIMESTAMP, 0);
        long oneDayMillis = 24 * 60 * 60 * 1000; // 1 day in milliseconds

        if (currentTime - timestamp < oneDayMillis) {
            Set<String> pantrySet = prefs.getStringSet(KEY_PANTRY_ITEMS, new HashSet<>());
            localPantryItems.addAll(pantrySet);
            if (!localPantryItems.isEmpty()) {
                pantryHeader.setVisibility(View.VISIBLE);
                for (String item : localPantryItems) {
                    addIngredientRow(pantryContainer, item);
                }
            }
        } else {
            // Clear expired pantry items
            SharedPreferences.Editor editor = prefs.edit();
            editor.remove(KEY_PANTRY_ITEMS);
            editor.remove(KEY_PANTRY_TIMESTAMP);
            editor.apply();
            localPantryItems.clear();
        }

        // Load cached meal plan ingredients
        loadCachedIngredients(KEY_VEGGIES, veggiesContainer, veggiesHeader);
        loadCachedIngredients(KEY_FRUITS, fruitsContainer, fruitsHeader);
        loadCachedIngredients(KEY_GRAINS, grainsContainer, grainsHeader);
        loadCachedIngredients(KEY_DAIRY, dairyContainer, dairyHeader);
        loadCachedIngredients(KEY_PANTRY, pantryContainer, pantryHeader);
    }

    private void loadCachedIngredients(String key, LinearLayout container, LinearLayout header) {
        Set<String> items = prefs.getStringSet(key, new HashSet<>());
        if (!items.isEmpty()) {
            header.setVisibility(View.VISIBLE);
            for (String item : items) {
                addIngredientRow(container, item);
            }
        }
    }

    private void savePantryItems() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putStringSet(KEY_PANTRY_ITEMS, new HashSet<>(localPantryItems));
        editor.putLong(KEY_PANTRY_TIMESTAMP, System.currentTimeMillis());
        editor.apply();
    }

    private void saveMealPlanIngredients(String category, List<String> ingredients) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putStringSet(category, new HashSet<>(ingredients));
        editor.apply();
    }

    private void fetchFeaturedRecipeIngredients() {
        Button generateButton = requireView().findViewById(R.id.generate_button);
        generateButton.setEnabled(false);
        generateButton.setText("Loading...");

        Log.d(TAG, "Fetching featured recipe from Firebase");
        recipesRef.child("todaysFeatured").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String recipeId = snapshot.getValue(String.class);
                if (recipeId == null) {
                    Log.e(TAG, "No featured recipe found at recipes/todaysFeatured");
                    generateButton.setEnabled(true);
                    generateButton.setText("✨ Generate from Meal Plan");
                    return;
                }
                Log.d(TAG, "Featured recipe ID: " + recipeId);

                recipesRef.child(recipeId).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!snapshot.exists()) {
                            Log.e(TAG, "Recipe not found for ID: " + recipeId);
                            generateButton.setEnabled(true);
                            generateButton.setText("✨ Generate from Meal Plan");
                            return;
                        }

                        // Clear containers
                        veggiesContainer.removeAllViews();
                        fruitsContainer.removeAllViews();
                        grainsContainer.removeAllViews();
                        dairyContainer.removeAllViews();
                        pantryContainer.removeAllViews();

                        // Hide headers initially
                        veggiesHeader.setVisibility(View.GONE);
                        fruitsHeader.setVisibility(View.GONE);
                        grainsHeader.setVisibility(View.GONE);
                        dairyHeader.setVisibility(View.GONE);
                        pantryHeader.setVisibility(View.GONE);

                        // Clear previous meal plan cache
                        SharedPreferences.Editor editor = prefs.edit();
                        editor.remove(KEY_VEGGIES);
                        editor.remove(KEY_FRUITS);
                        editor.remove(KEY_GRAINS);
                        editor.remove(KEY_DAIRY);
                        editor.remove(KEY_PANTRY);
                        editor.apply();

                        // Fetch categorized ingredients
                        String[] categories = {"veggies", "fruits", "grains_and_cereals", "dairy_and_liquids", "pantry_basics"};
                        for (String category : categories) {
                            DataSnapshot categorySnapshot = snapshot.child(category);
                            LinearLayout targetContainer = getContainerForCategory(category);
                            LinearLayout targetHeader = getHeaderForCategory(category);
                            String cacheKey = getCacheKeyForCategory(category);
                            if (targetContainer != null && targetHeader != null && categorySnapshot.exists()) {
                                List<String> ingredients = new ArrayList<>();
                                for (DataSnapshot itemSnapshot : categorySnapshot.getChildren()) {
                                    String ingredient = itemSnapshot.getValue(String.class);
                                    if (ingredient != null && !ingredient.trim().isEmpty()) {
                                        ingredients.add(ingredient);
                                    }
                                }
                                // Filter and display ingredients
                                List<String> filteredIngredients = filterIngredients(ingredients);
                                if (!filteredIngredients.isEmpty()) {
                                    targetHeader.setVisibility(View.VISIBLE);
                                    for (String ingredient : filteredIngredients) {
                                        addIngredientRow(targetContainer, ingredient);
                                    }
                                    // Cache the filtered ingredients
                                    saveMealPlanIngredients(cacheKey, filteredIngredients);
                                }
                            }
                        }

                        // Restore local pantry items
                        if (!localPantryItems.isEmpty()) {
                            pantryHeader.setVisibility(View.VISIBLE);
                            for (String item : localPantryItems) {
                                addIngredientRow(pantryContainer, item);
                            }
                        }

                        generateButton.setEnabled(true);
                        generateButton.setText("✨ Generate from Meal Plan");
                        Log.d(TAG, "Ingredients loaded and cached successfully for recipe: " + recipeId);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e(TAG, "Failed to fetch ingredients for recipe " + recipeId + ": " + error.getMessage());
                        generateButton.setEnabled(true);
                        generateButton.setText("✨ Generate from Meal Plan");
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Failed to fetch featured recipe: " + error.getMessage());
                generateButton.setEnabled(true);
                generateButton.setText("✨ Generate from Meal Plan");
            }
        });
    }

    private String getCacheKeyForCategory(String category) {
        switch (category) {
            case "veggies": return KEY_VEGGIES;
            case "fruits": return KEY_FRUITS;
            case "grains_and_cereals": return KEY_GRAINS;
            case "dairy_and_liquids": return KEY_DAIRY;
            case "pantry_basics": return KEY_PANTRY;
            default: return "";
        }
    }

    private LinearLayout getContainerForCategory(String category) {
        switch (category) {
            case "veggies": return veggiesContainer;
            case "fruits": return fruitsContainer;
            case "grains_and_cereals": return grainsContainer;
            case "dairy_and_liquids": return dairyContainer;
            case "pantry_basics": return pantryContainer;
            default: return null;
        }
    }

    private LinearLayout getHeaderForCategory(String category) {
        switch (category) {
            case "veggies": return veggiesHeader;
            case "fruits": return fruitsHeader;
            case "grains_and_cereals": return grainsHeader;
            case "dairy_and_liquids": return dairyHeader;
            case "pantry_basics": return pantryHeader;
            default: return null;
        }
    }

    private void showAddItemDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Add Grocery Item");

        final EditText input = new EditText(requireContext());
        input.setHint("Enter item (e.g., 1 jar baby food)");
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(48, 24, 48, 24);
        input.setLayoutParams(params);
        builder.setView(input);

        builder.setPositiveButton("Add", (dialog, which) -> {
            String item = input.getText().toString().trim();
            if (!item.isEmpty()) {
                localPantryItems.add(item);
                pantryHeader.setVisibility(View.VISIBLE);
                addIngredientRow(pantryContainer, item);
                savePantryItems();
                Log.d(TAG, "Added and cached pantry item: " + item);
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void addIngredientRow(LinearLayout container, String ingredient) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(0, 12, 0, 12);

        CheckBox checkBox = new CheckBox(requireContext());
        checkBox.setLayoutParams(new LinearLayout.LayoutParams(24, 24));
        checkBox.setButtonDrawable(R.drawable.custom_checkbox);
        checkBox.setPadding(0, 0, 12, 0);

        TextView textView = new TextView(requireContext());
        textView.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        textView.setText(ingredient);
        textView.setTextSize(16);
        textView.setTextColor(getResources().getColor(R.color.nn_on_surface));
        textView.setTypeface(getResources().getFont(R.font.helvetica));

        row.addView(checkBox);
        row.addView(textView);
        container.addView(row);
    }

    private List<String> filterIngredients(List<String> ingredients) {
        if (TextUtils.isEmpty(allergies)) return ingredients;
        List<String> filtered = new ArrayList<>();
        String[] allergens = allergies.split(",");
        for (String ingredient : ingredients) {
            boolean hasAllergen = false;
            for (String allergen : allergens) {
                if (ingredient.toLowerCase().contains(allergen.trim().toLowerCase())) {
                    hasAllergen = true;
                    break;
                }
            }
            if (!hasAllergen) {
                filtered.add(ingredient);
            }
        }
        Log.d(TAG, "Filtered ingredients: " + filtered);
        return filtered;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // Clear meal plan cache when app is closed
        SharedPreferences.Editor editor = prefs.edit();
        editor.remove(KEY_VEGGIES);
        editor.remove(KEY_FRUITS);
        editor.remove(KEY_GRAINS);
        editor.remove(KEY_DAIRY);
        editor.remove(KEY_PANTRY);
        editor.apply();
        Log.d(TAG, "Meal plan cache cleared on app close");
    }
}
