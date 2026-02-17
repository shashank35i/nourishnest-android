package com.nourishnest.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class RecipesDetailsFragment extends Fragment {

    private DatabaseReference recipeRef;
    private String allergies;
    private ProgressBar progressBar;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_recipes, container, false);

        ImageView backArrow = view.findViewById(R.id.back_arrow);
        ImageView moreButton = view.findViewById(R.id.more_button);
        ImageView recipeImage = view.findViewById(R.id.recipe_image);
        TextView recipeTitle = view.findViewById(R.id.recipe_title);
        TextView recipeDescription = view.findViewById(R.id.recipe_description);
        TextView prepTime = view.findViewById(R.id.prep_time);
        TextView cookTime = view.findViewById(R.id.cook_time);
        TextView servings = view.findViewById(R.id.servings);
        TextView age = view.findViewById(R.id.age);
        LinearLayout ingredientsContainer = view.findViewById(R.id.ingredients_container);
        LinearLayout methodContainer = view.findViewById(R.id.method_container);
        LinearLayout nutritionContainer = view.findViewById(R.id.nutrition_container);
        TextView storageInfo = view.findViewById(R.id.storage_info);
        progressBar = view.findViewById(R.id.progress_bar);

        String recipeId = getArguments() != null ? getArguments().getString("recipeId") : "";
        allergies = getArguments() != null ? getArguments().getString("allergies") : "";
        String imageName = getArguments() != null ? getArguments().getString("image") : null;

        // Set image immediately if passed
        if (imageName != null) {
            int imageResId = getResources().getIdentifier(imageName, "drawable", requireContext().getPackageName());
            recipeImage.setImageResource(imageResId != 0 ? imageResId : R.drawable.default_recipe_image);
        } else {
            recipeImage.setImageResource(R.drawable.default_recipe_image);
        }

        recipeRef = FirebaseDatabase.getInstance().getReference("recipes").child(recipeId);

        // Back button navigation
        backArrow.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        // More button navigation
        moreButton.setOnClickListener(v -> {

            RecipesFragment recipesFragment = new RecipesFragment();
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, recipesFragment)
                    .setCustomAnimations(
                            R.anim.enter_from_right,
                            R.anim.exit_to_left,
                            R.anim.enter_from_left,
                            R.anim.exit_to_right)
                    .addToBackStack(null)
                    .commit();

        });

        // Show preloader
        progressBar.setVisibility(View.VISIBLE);

        recipeRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String title = snapshot.child("title").getValue(String.class);
                    String description = snapshot.child("description").getValue(String.class);
                    String image = snapshot.child("image").getValue(String.class);
                    String prepTimeValue = snapshot.child("prepTime").getValue(String.class);
                    String cookTimeValue = snapshot.child("cookTime").getValue(String.class);
                    String servingsValue = snapshot.child("servings").getValue(String.class);
                    String ageValue = snapshot.child("age").getValue(String.class);
                    String ingredientsValue = snapshot.child("ingredients").getValue(String.class);
                    String methodValue = snapshot.child("method").getValue(String.class);
                    String nutritionValue = snapshot.child("nutrition").getValue(String.class);
                    String storageValue = snapshot.child("storage").getValue(String.class);

                    recipeTitle.setText(title);
                    recipeDescription.setText(description);
                    prepTime.setText(prepTimeValue);
                    cookTime.setText(cookTimeValue);
                    servings.setText(servingsValue);
                    age.setText(ageValue);
                    storageInfo.setText(storageValue);

                    // Set image if not already set
                    if (imageName == null && image != null) {
                        int imageResId = getResources().getIdentifier(image, "drawable", requireContext().getPackageName());
                        recipeImage.setImageResource(imageResId != 0 ? imageResId : R.drawable.default_recipe_image);
                    }

                    // Populate ingredients
                    if (ingredientsValue != null) {
                        String[] ingredients = filterIngredients(ingredientsValue).split("\n");
                        for (String ingredient : ingredients) {
                            if (!ingredient.trim().isEmpty()) {
                                LinearLayout ingredientRow = new LinearLayout(requireContext());
                                ingredientRow.setLayoutParams(new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT));
                                ingredientRow.setOrientation(LinearLayout.HORIZONTAL);
                                ingredientRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
                                ingredientRow.setPadding(0, 8, 0, 8);

                                View bullet = new View(requireContext());
                                LinearLayout.LayoutParams bulletParams = new LinearLayout.LayoutParams(6, 6);
                                bulletParams.setMarginEnd(12);
                                bullet.setLayoutParams(bulletParams);
                                bullet.setBackgroundResource(R.drawable.bullet_pink);

                                TextView ingredientText = new TextView(requireContext());
                                ingredientText.setLayoutParams(new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.WRAP_CONTENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT));
                                ingredientText.setText(ingredient);
                                ingredientText.setTextSize(16);
                                ingredientText.setTextColor(getResources().getColor(R.color.nn_on_surface));

                                ingredientRow.addView(bullet);
                                ingredientRow.addView(ingredientText);
                                ingredientsContainer.addView(ingredientRow);
                            }
                        }
                    }

                    // Populate method steps
                    if (methodValue != null) {
                        String[] steps = methodValue.split("\n");
                        for (int i = 0; i < steps.length; i++) {
                            String step = steps[i];
                            if (!step.trim().isEmpty()) {
                                LinearLayout stepRow = new LinearLayout(requireContext());
                                stepRow.setLayoutParams(new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT));
                                stepRow.setOrientation(LinearLayout.HORIZONTAL);
                                stepRow.setPadding(0, 0, 0, 16);

                                TextView stepNumber = new TextView(requireContext());
                                LinearLayout.LayoutParams numberParams = new LinearLayout.LayoutParams(24, 24);
                                numberParams.setMarginEnd(12);
                                stepNumber.setLayoutParams(numberParams);
                                stepNumber.setText(String.valueOf(i + 1));
                                stepNumber.setTextSize(14);
                                stepNumber.setTextColor(getResources().getColor(R.color.pink_600));
                                stepNumber.setGravity(android.view.Gravity.CENTER);
                                stepNumber.setBackgroundResource(R.drawable.step_number_bg);

                                TextView stepText = new TextView(requireContext());
                                stepText.setLayoutParams(new LinearLayout.LayoutParams(
                                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                                stepText.setText(step);
                                stepText.setTextSize(16);
                                stepText.setTextColor(getResources().getColor(R.color.nn_on_surface));
                                stepText.setLineSpacing(0, 1.2f);

                                stepRow.addView(stepNumber);
                                stepRow.addView(stepText);
                                methodContainer.addView(stepRow);
                            }
                        }
                    }

                    // Populate nutrition
                    if (nutritionValue != null) {
                        String[] nutritionItems = nutritionValue.split("\n");
                        for (String item : nutritionItems) {
                            if (!item.trim().isEmpty()) {
                                LinearLayout nutritionRow = new LinearLayout(requireContext());
                                nutritionRow.setLayoutParams(new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT));
                                nutritionRow.setOrientation(LinearLayout.HORIZONTAL);
                                nutritionRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
                                nutritionRow.setPadding(0, 8, 0, 8);

                                View bullet = new View(requireContext());
                                LinearLayout.LayoutParams bulletParams = new LinearLayout.LayoutParams(6, 6);
                                bulletParams.setMarginEnd(12);
                                bullet.setLayoutParams(bulletParams);
                                bullet.setBackgroundResource(R.drawable.bullet_pink);

                                TextView nutritionText = new TextView(requireContext());
                                nutritionText.setLayoutParams(new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.WRAP_CONTENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT));
                                nutritionText.setText(item);
                                nutritionText.setTextSize(16);
                                nutritionText.setTextColor(getResources().getColor(R.color.nn_on_surface));

                                nutritionRow.addView(bullet);
                                nutritionRow.addView(nutritionText);
                                nutritionContainer.addView(nutritionRow);
                            }
                        }
                    }
                }
                // Hide preloader
                progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Hide preloader on error
                progressBar.setVisibility(View.GONE);
                // Handle error (e.g., show a Toast)
            }
        });

        return view;
    }

    private String filterIngredients(String ingredients) {
        if (allergies == null || allergies.isEmpty()) return ingredients;
        String[] allergens = allergies.split(",");
        String[] ingredientLines = ingredients.split("\n");
        StringBuilder filteredIngredients = new StringBuilder();
        for (String line : ingredientLines) {
            boolean hasAllergen = false;
            for (String allergen : allergens) {
                if (line.toLowerCase().contains(allergen.trim().toLowerCase())) {
                    hasAllergen = true;
                    break;
                }
            }
            if (!hasAllergen && !line.trim().isEmpty()) {
                filteredIngredients.append(line).append("\n");
            }
        }
        return filteredIngredients.toString().trim();
    }
}
