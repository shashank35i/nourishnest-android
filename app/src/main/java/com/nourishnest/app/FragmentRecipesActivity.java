package com.nourishnest.app;

import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class FragmentRecipesActivity extends AppCompatActivity {

    private DatabaseReference recipeRef;
    private SharedPreferences prefs;
    private String recipeId;
    private ProgressBar progressBar;
    private ImageView favoriteIcon;
    private static final String PREFS_NAME = "FavoritesPrefs";
    private static final String KEY_FAVORITES = "favorite_recipe_ids";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fragment_recipes);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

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

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        ImageView backArrow = findViewById(R.id.back_arrow);
        favoriteIcon = findViewById(R.id.favorite_icon);
        ImageView recipeImage = findViewById(R.id.recipe_image);
        TextView recipeTitle = findViewById(R.id.recipe_title);
        TextView recipeDescription = findViewById(R.id.recipe_description);
        TextView prepTime = findViewById(R.id.prep_time);
        TextView cookTime = findViewById(R.id.cook_time);
        TextView servings = findViewById(R.id.servings);
        TextView age = findViewById(R.id.age);
        LinearLayout ingredientsContainer = findViewById(R.id.ingredients_container);
        LinearLayout methodContainer = findViewById(R.id.method_container);
        LinearLayout nutritionContainer = findViewById(R.id.nutrition_container);
        TextView storageInfo = findViewById(R.id.storage_info);
        progressBar = findViewById(R.id.progress_bar);

        recipeId = getIntent().getStringExtra("recipeId");
        String imageName = getIntent().getStringExtra("image");
        ArrayList<String> recipeIds = getIntent().getStringArrayListExtra("recipeIds");

        // Set image immediately if passed
        if (imageName != null) {
            int imageResId = getResources().getIdentifier(imageName, "drawable", getPackageName());
            recipeImage.setImageResource(imageResId != 0 ? imageResId : R.drawable.default_recipe_image);
        } else {
            recipeImage.setImageResource(R.drawable.default_recipe_image);
        }

        // Update favorite icon
        updateFavoriteIcon();

        // Favorite icon click listener
        favoriteIcon.setOnClickListener(v -> toggleFavorite());

        backArrow.setOnClickListener(v -> finish());

        // Show preloader
        progressBar.setVisibility(View.VISIBLE);

        recipeRef = FirebaseDatabase.getInstance().getReference("recipes").child(recipeId);
        recipeRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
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
                        int imageResId = getResources().getIdentifier(image, "drawable", getPackageName());
                        recipeImage.setImageResource(imageResId != 0 ? imageResId : R.drawable.default_recipe_image);
                    }

                    // Populate ingredients
                    if (ingredientsValue != null) {
                        String[] ingredients = ingredientsValue.split("\n");
                        for (String ingredient : ingredients) {
                            if (!ingredient.trim().isEmpty()) {
                                LinearLayout ingredientRow = new LinearLayout(FragmentRecipesActivity.this);
                                ingredientRow.setLayoutParams(new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT));
                                ingredientRow.setOrientation(LinearLayout.HORIZONTAL);
                                ingredientRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
                                ingredientRow.setPadding(0, 8, 0, 8);

                                View bullet = new View(FragmentRecipesActivity.this);
                                LinearLayout.LayoutParams bulletParams = new LinearLayout.LayoutParams(6, 6);
                                bulletParams.setMarginEnd(12);
                                bullet.setLayoutParams(bulletParams);
                                bullet.setBackgroundResource(R.drawable.bullet_pink);

                                TextView ingredientText = new TextView(FragmentRecipesActivity.this);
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
                                LinearLayout stepRow = new LinearLayout(FragmentRecipesActivity.this);
                                stepRow.setLayoutParams(new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT));
                                stepRow.setOrientation(LinearLayout.HORIZONTAL);
                                stepRow.setPadding(0, 0, 0, 16);

                                TextView stepNumber = new TextView(FragmentRecipesActivity.this);
                                LinearLayout.LayoutParams numberParams = new LinearLayout.LayoutParams(24, 24);
                                numberParams.setMarginEnd(12);
                                stepNumber.setLayoutParams(numberParams);
                                stepNumber.setText(String.valueOf(i + 1));
                                stepNumber.setTextSize(14);
                                stepNumber.setTextColor(getResources().getColor(R.color.nn_primary));
                                stepNumber.setGravity(android.view.Gravity.CENTER);
                                stepNumber.setBackgroundResource(R.drawable.step_number_bg);

                                TextView stepText = new TextView(FragmentRecipesActivity.this);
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
                                LinearLayout nutritionRow = new LinearLayout(FragmentRecipesActivity.this);
                                nutritionRow.setLayoutParams(new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT));
                                nutritionRow.setOrientation(LinearLayout.HORIZONTAL);
                                nutritionRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
                                nutritionRow.setPadding(0, 8, 0, 8);

                                View bullet = new View(FragmentRecipesActivity.this);
                                LinearLayout.LayoutParams bulletParams = new LinearLayout.LayoutParams(6, 6);
                                bulletParams.setMarginEnd(12);
                                bullet.setLayoutParams(bulletParams);
                                bullet.setBackgroundResource(R.drawable.bullet_pink);

                                TextView nutritionText = new TextView(FragmentRecipesActivity.this);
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
                progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(FragmentRecipesActivity.this, "Error loading recipe", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void toggleFavorite() {
        Set<String> favorites = new HashSet<>(prefs.getStringSet(KEY_FAVORITES, new HashSet<>()));
        if (favorites.contains(recipeId)) {
            favorites.remove(recipeId);
            Toast.makeText(this, "Removed from Favorites", Toast.LENGTH_SHORT).show();
        } else {
            favorites.add(recipeId);
            Toast.makeText(this, "Added to Favorites", Toast.LENGTH_SHORT).show();
        }
        SharedPreferences.Editor editor = prefs.edit();
        editor.putStringSet(KEY_FAVORITES, favorites);
        editor.apply();
        updateFavoriteIcon();
    }

    private void updateFavoriteIcon() {
        Set<String> favorites = prefs.getStringSet(KEY_FAVORITES, new HashSet<>());
        if (favorites.contains(recipeId)) {
            favoriteIcon.setImageResource(R.drawable.ic_heart_filled);
        } else {
            favoriteIcon.setImageResource(R.drawable.ic_heart_outline);
        }
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.enter_from_left, R.anim.exit_to_right);
    }
}
