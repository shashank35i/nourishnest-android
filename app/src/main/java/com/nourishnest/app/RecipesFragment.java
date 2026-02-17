package com.nourishnest.app;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RecipesFragment extends Fragment {

    private DatabaseReference recipesRef;
    private SharedPreferences prefs;
    private static final String PREFS_NAME = "FavoritesPrefs";
    private static final String KEY_FAVORITES = "favorite_recipe_ids";
    private static final String TAG = "RecipesFragment";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_recipes, container, false);

        recipesRef = FirebaseDatabase.getInstance().getReference("categoryrecipes");
        prefs = requireContext().getSharedPreferences(PREFS_NAME, requireContext().MODE_PRIVATE);

        RecyclerView categoriesRecyclerView = view.findViewById(R.id.categoriesRecyclerView);
        categoriesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        CategoryAdapter adapter = new CategoryAdapter(getContext(), this::fetchRecipesForCategory);
        categoriesRecyclerView.setAdapter(adapter);

        return view;
    }

    private void fetchRecipesForCategory(String category) {
        Log.d(TAG, "Fetching recipes for category: " + category);
        recipesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> recipeIds = new ArrayList<>();
                List<String> recipeTitles = new ArrayList<>();
                List<String> recipeImages = new ArrayList<>();
                List<String> recipeAges = new ArrayList<>();

                if (category.equals("Favorites")) {
                    showFavoriteRecipes();
                    return;
                }

                for (DataSnapshot recipeSnapshot : snapshot.getChildren()) {
                    String recipeId = recipeSnapshot.getKey();
                    String recipeCategory = recipeSnapshot.child("category").getValue(String.class);
                    String title = recipeSnapshot.child("title").getValue(String.class);
                    String image = recipeSnapshot.child("image").getValue(String.class);
                    String age = recipeSnapshot.child("age").getValue(String.class);

                    Log.d(TAG, "Processing: ID=" + recipeId + ", Category=" + recipeCategory + ", Title=" + title + ", Image=" + image + ", Age=" + age);

                    if (recipeCategory != null && category.equals(recipeCategory) &&
                            title != null && image != null && age != null) {
                        recipeIds.add(recipeId);
                        recipeTitles.add(title);
                        recipeImages.add(image);
                        recipeAges.add(age);
                        Log.d(TAG, "Added: ID=" + recipeId + ", Title=" + title);
                    } else {
                        Log.w(TAG, "Skipped recipe " + recipeId + ": Invalid data (Category=" + recipeCategory + ", Title=" + title + ", Image=" + image + ", Age=" + age + ")");
                    }
                    if (recipeIds.size() >= 10) break; // Limit to 10 recipes
                }

                if (recipeIds.isEmpty()) {
                    Log.d(TAG, "No valid recipes found for category: " + category);
                    Toast.makeText(getContext(), "No recipes found for " + category, Toast.LENGTH_SHORT).show();
                    return;
                }

                // Validate list sizes
                if (recipeIds.size() != recipeTitles.size() || recipeIds.size() != recipeImages.size() || recipeIds.size() != recipeAges.size()) {
                    Log.e(TAG, "List size mismatch: IDs=" + recipeIds.size() + ", Titles=" + recipeTitles.size() +
                            ", Images=" + recipeImages.size() + ", Ages=" + recipeAges.size());
                    Toast.makeText(getContext(), "Error: Data mismatch for " + category, Toast.LENGTH_SHORT).show();
                    return;
                }

                Log.d(TAG, "Found " + recipeIds.size() + " recipes for category: " + category +
                        ", IDs=" + recipeIds + ", Titles=" + recipeTitles);
                startRecipeListFragment(category, recipeIds, recipeTitles, recipeImages, recipeAges);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Firebase error: " + error.getMessage());
                Toast.makeText(getContext(), "Error fetching recipes: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showFavoriteRecipes() {
        Set<String> favoriteIds = prefs.getStringSet(KEY_FAVORITES, new HashSet<>());
        Log.d(TAG, "Favorite IDs: " + favoriteIds.toString());
        if (favoriteIds.isEmpty()) {
            Log.d(TAG, "No favorite recipes yet");
            Toast.makeText(getContext(), "No favorite recipes yet", Toast.LENGTH_SHORT).show();
            return;
        }

        recipesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> recipeIds = new ArrayList<>();
                List<String> recipeTitles = new ArrayList<>();
                List<String> recipeImages = new ArrayList<>();
                List<String> recipeAges = new ArrayList<>();

                for (String recipeId : favoriteIds) {
                    DataSnapshot recipeSnapshot = snapshot.child(recipeId);
                    if (recipeSnapshot.exists()) {
                        String title = recipeSnapshot.child("title").getValue(String.class);
                        String image = recipeSnapshot.child("image").getValue(String.class);
                        String age = recipeSnapshot.child("age").getValue(String.class);
                        if (title != null && image != null && age != null) {
                            recipeIds.add(recipeId);
                            recipeTitles.add(title);
                            recipeImages.add(image);
                            recipeAges.add(age);
                            Log.d(TAG, "Favorite added: ID=" + recipeId + ", Title=" + title);
                        } else {
                            Log.w(TAG, "Skipped favorite " + recipeId + ": Invalid data (Title=" + title + ", Image=" + image + ", Age=" + age + ")");
                        }
                    } else {
                        Log.w(TAG, "Favorite recipe not found in Firebase: " + recipeId);
                    }
                }

                if (recipeIds.isEmpty()) {
                    Log.d(TAG, "No valid favorite recipes found");
                    Toast.makeText(getContext(), "No valid favorite recipes found", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Validate list sizes
                if (recipeIds.size() != recipeTitles.size() || recipeIds.size() != recipeImages.size() || recipeIds.size() != recipeAges.size()) {
                    Log.e(TAG, "Favorites list size mismatch: IDs=" + recipeIds.size() + ", Titles=" + recipeTitles.size() +
                            ", Images=" + recipeImages.size() + ", Ages=" + recipeAges.size());
                    Toast.makeText(getContext(), "Error: Favorites data mismatch", Toast.LENGTH_SHORT).show();
                    return;
                }

                Log.d(TAG, "Found " + recipeIds.size() + " favorite recipes: IDs=" + recipeIds + ", Titles=" + recipeTitles);
                startRecipeListFragment("Favorites", recipeIds, recipeTitles, recipeImages, recipeAges);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Firebase error: " + error.getMessage());
                Toast.makeText(getContext(), "Error fetching favorite recipes: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void startRecipeListFragment(String category, List<String> recipeIds, List<String> recipeTitles,
                                         List<String> recipeImages, List<String> recipeAges) {
        RecipeListFragment recipeListFragment = new RecipeListFragment();
        Bundle bundle = new Bundle();
        bundle.putString("category", category);
        bundle.putStringArrayList("recipeIds", new ArrayList<>(recipeIds));
        bundle.putStringArrayList("recipeTitles", new ArrayList<>(recipeTitles));
        bundle.putStringArrayList("recipeImages", new ArrayList<>(recipeImages));
        bundle.putStringArrayList("recipeAges", new ArrayList<>(recipeAges));
        recipeListFragment.setArguments(bundle);

        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, recipeListFragment)
                .addToBackStack(null)
                .setCustomAnimations(
                        R.anim.enter_from_right,
                        R.anim.exit_to_left,
                        R.anim.enter_from_left,
                        R.anim.exit_to_right)
                .commit();
    }
}
