package com.nourishnest.app;

import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class RecipeListFragment extends Fragment {

    private static final String TAG = "RecipeListFragment";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_recipe_list, container, false);

        // Initialize views
        TextView categoryTitle = view.findViewById(R.id.category_title);
        ImageView backButton = view.findViewById(R.id.back_button);
        RecyclerView recipesRecyclerView = view.findViewById(R.id.recipes_recycler_view);

        // Get data from arguments
        Bundle args = getArguments();
        String category = args != null ? args.getString("category", "") : "";
        ArrayList<String> recipeIds = args != null ? args.getStringArrayList("recipeIds") : null;
        ArrayList<String> recipeTitles = args != null ? args.getStringArrayList("recipeTitles") : null;
        ArrayList<String> recipeImages = args != null ? args.getStringArrayList("recipeImages") : null;
        ArrayList<String> recipeAges = args != null ? args.getStringArrayList("recipeAges") : null;
        String allergies = args != null ? args.getString("allergies", "") : "";

        // Log received data
        Log.d(TAG, "Category: " + category);
        Log.d(TAG, "Recipe IDs: " + (recipeIds != null ? recipeIds.toString() : "null"));
        Log.d(TAG, "Recipe Titles: " + (recipeTitles != null ? recipeTitles.toString() : "null"));
        Log.d(TAG, "Recipe Images: " + (recipeImages != null ? recipeImages.toString() : "null"));
        Log.d(TAG, "Recipe Ages: " + (recipeAges != null ? recipeAges.toString() : "null"));
        Log.d(TAG, "Allergies: " + allergies);

        // Validate data
        if (recipeIds == null || recipeTitles == null || recipeImages == null || recipeAges == null ||
                recipeIds.size() != recipeTitles.size() || recipeIds.size() != recipeImages.size() ||
                recipeIds.size() != recipeAges.size()) {
            Log.e(TAG, "Invalid data received: IDs=" + (recipeIds != null ? recipeIds.size() : "null") +
                    ", Titles=" + (recipeTitles != null ? recipeTitles.size() : "null") +
                    ", Images=" + (recipeImages != null ? recipeImages.size() : "null") +
                    ", Ages=" + (recipeAges != null ? recipeAges.size() : "null"));
            Toast.makeText(requireContext(), "Error: Invalid recipe data", Toast.LENGTH_SHORT).show();
            requireActivity().getSupportFragmentManager().popBackStack();
            return view;
        }

        // Log each recipe entry for verification
        for (int i = 0; i < recipeIds.size(); i++) {
            Log.d(TAG, "Recipe " + i + ": ID=" + recipeIds.get(i) + ", Title=" + recipeTitles.get(i) +
                    ", Image=" + recipeImages.get(i) + ", Age=" + recipeAges.get(i));
        }

        // Set category title
        categoryTitle.setText(category);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            categoryTitle.setTypeface(getResources().getFont(R.font.helvetica_bold));
        }

        // Set up RecyclerView
        recipesRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        RecipeAdapter adapter = new RecipeAdapter(requireContext(), recipeIds, recipeTitles, recipeImages, recipeAges, allergies);
        recipesRecyclerView.setAdapter(adapter);

        // Back button click listener
        backButton.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        return view;
    }
}
