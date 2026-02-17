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
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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

public class RecipeHistoryFragment extends Fragment {
    private static final String PREFS_NAME = "RecipeHistoryCache";
    private static final String KEY_RECIPE_HISTORY = "recipe_history";
    private SharedPreferences prefs;
    private RecyclerView recyclerView;
    private RecipeHistoryAdapter adapter;
    private List<DailyRecipeEntry> historyEntries;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_recipe_history, container, false);

        // Initialize SharedPreferences
        prefs = requireContext().getSharedPreferences(PREFS_NAME, requireActivity().MODE_PRIVATE);

        // Initialize RecyclerView
        recyclerView = view.findViewById(R.id.recipe_history_recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        historyEntries = new ArrayList<>();
        adapter = new RecipeHistoryAdapter(historyEntries);
        recyclerView.setAdapter(adapter);

        // Load and clean up history
        loadHistory();
        cleanupOldEntries();

        // Back button
        ImageView backButton = view.findViewById(R.id.back_button);
        backButton.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        return view;
    }

    private void loadHistory() {
        String historyJson = prefs.getString(KEY_RECIPE_HISTORY, "");
        historyEntries.clear();
        Log.d("RecipeHistory", "Loaded history JSON: " + historyJson); // Debug log to check stored data
        if (!historyJson.isEmpty()) {
            try {
                JSONArray historyArray = new JSONArray(historyJson);
                for (int i = 0; i < historyArray.length(); i++) {
                    JSONObject entry = historyArray.getJSONObject(i);
                    String date = entry.optString("date", "");
                    JSONArray recipesArray = entry.optJSONArray("recipes");
                    List<Recipe> recipes = new ArrayList<>();
                    if (recipesArray != null) {
                        for (int j = 0; j < recipesArray.length(); j++) {
                            JSONObject recipeObj = recipesArray.getJSONObject(j);
                            String id = recipeObj.optString("id", "");
                            String title = recipeObj.optString("title", "Unknown");
                            String image = recipeObj.optString("image", "");
                            String age = recipeObj.optString("age", "");
                            if (!id.isEmpty()) {
                                recipes.add(new Recipe(id, title, image, age));
                            }
                        }
                    }
                    if (!recipes.isEmpty() && !date.isEmpty()) {
                        historyEntries.add(new DailyRecipeEntry(date, recipes));
                    }
                }
                // Sort entries by date (newest first)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    historyEntries.sort((e1, e2) -> e2.date.compareTo(e1.date));
                }
                adapter.notifyDataSetChanged();
            } catch (JSONException e) {
                e.printStackTrace();
                Log.e("RecipeHistory", "Error parsing history: " + e.getMessage());
            }
        } else {
            Log.d("RecipeHistory", "No history data found");
        }
        adapter.notifyDataSetChanged();
    }

    private void cleanupOldEntries() {
        Calendar weekAgo = Calendar.getInstance();
        weekAgo.add(Calendar.DAY_OF_YEAR, -7);
        long weekAgoMillis = weekAgo.getTimeInMillis();

        List<DailyRecipeEntry> validEntries = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        for (DailyRecipeEntry entry : historyEntries) {
            try {
                Date entryDate = sdf.parse(entry.date);
                if (entryDate != null && entryDate.getTime() >= weekAgoMillis) {
                    validEntries.add(entry);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        historyEntries.clear();
        historyEntries.addAll(validEntries);
        saveHistory();
        adapter.notifyDataSetChanged();
    }

    private void saveHistory() {
        try {
            JSONArray historyArray = new JSONArray();
            for (DailyRecipeEntry entry : historyEntries) {
                JSONObject entryObj = new JSONObject();
                entryObj.put("date", entry.date);
                JSONArray recipesArray = new JSONArray();
                for (Recipe recipe : entry.recipes) {
                    JSONObject recipeObj = new JSONObject();
                    recipeObj.put("id", recipe.id);
                    recipeObj.put("title", recipe.title);
                    recipeObj.put("image", recipe.image);
                    recipeObj.put("age", recipe.age);
                    recipesArray.put(recipeObj);
                }
                entryObj.put("recipes", recipesArray);
                historyArray.put(entryObj);
            }
            SharedPreferences.Editor editor = prefs.edit();
            editor.putString(KEY_RECIPE_HISTORY, historyArray.toString());
            editor.apply();
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private class DailyRecipeEntry {
        String date;
        List<Recipe> recipes;

        DailyRecipeEntry(String date, List<Recipe> recipes) {
            this.date = date;
            this.recipes = recipes;
        }
    }

    private class Recipe {
        String id;
        String title;
        String image;
        String age;

        Recipe(String id, String title, String image, String age) {
            this.id = id;
            this.title = title;
            this.image = image;
            this.age = age;
        }
    }

    private class RecipeHistoryAdapter extends RecyclerView.Adapter<RecipeHistoryAdapter.ViewHolder> {
        private List<DailyRecipeEntry> entries;

        RecipeHistoryAdapter(List<DailyRecipeEntry> entries) {
            this.entries = entries;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recipe_history, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            DailyRecipeEntry entry = entries.get(position);
            holder.dateText.setText(entry.date);

            holder.recipeContainer.removeAllViews();
            for (Recipe recipe : entry.recipes) {
                View recipeView = LayoutInflater.from(holder.itemView.getContext())
                        .inflate(R.layout.item_recipe1, holder.recipeContainer, false);

                TextView recipeTitle = recipeView.findViewById(R.id.recipe_title);
                ImageView recipeImage = recipeView.findViewById(R.id.recipe_image);

                // Add null check to prevent NullPointerException
                if (recipeTitle != null) {
                    recipeTitle.setText(recipe.title);
                } else {
                    Log.e("RecipeHistoryAdapter", "TextView with ID recipe_title not found in item_recipe1.xml");
                }

                if (recipeImage != null) {
                    int imageResId = getResources().getIdentifier(recipe.image, "drawable", requireContext().getPackageName());
                    recipeImage.setImageResource(imageResId != 0 ? imageResId : R.drawable.default_recipe_image);
                } else {
                    Log.e("RecipeHistoryAdapter", "ImageView with ID recipe_image not found in item_recipe1.xml");
                }

                recipeView.setOnClickListener(v -> {
                    RecipesDetailsFragment fragment = new RecipesDetailsFragment();
                    Bundle bundle = new Bundle();
                    bundle.putString("recipeId", recipe.id);
                    bundle.putString("image", recipe.image);
                    fragment.setArguments(bundle);

                    requireActivity().getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container, fragment)
                            .addToBackStack(null)
                            .setCustomAnimations(
                                    R.anim.enter_from_right,
                                    R.anim.exit_to_left,
                                    R.anim.enter_from_left,
                                    R.anim.exit_to_right)
                            .commit();
                });

                holder.recipeContainer.addView(recipeView);
            }
        }
        @Override
        public int getItemCount() {
            return entries.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView dateText;
            LinearLayout recipeContainer;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                dateText = itemView.findViewById(R.id.date_text);
                recipeContainer = itemView.findViewById(R.id.recipe_container);
            }
        }
    }
}
