package com.nourishnest.app;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class RecipeAdapter extends RecyclerView.Adapter<RecipeAdapter.RecipeViewHolder> {

    private final Context context;
    private final ArrayList<String> recipeIds;
    private final ArrayList<String> recipeImages;
    private final ArrayList<String> recipeAges;
    private final String allergies;
    private final DatabaseReference recipesRef;
    private final Map<String, String> titleCache;
    private static final String TAG = "RecipeAdapter";

    public RecipeAdapter(Context context, ArrayList<String> recipeIds, ArrayList<String> recipeTitles,
                         ArrayList<String> recipeImages, ArrayList<String> recipeAges, String allergies) {
        this.context = context;
        this.recipeIds = recipeIds != null ? recipeIds : new ArrayList<>();
        this.recipeImages = recipeImages != null ? recipeImages : new ArrayList<>();
        this.recipeAges = recipeAges != null ? recipeAges : new ArrayList<>();
        this.allergies = allergies != null ? allergies : "";
        this.recipesRef = FirebaseDatabase.getInstance().getReference("categoryrecipes");
        this.titleCache = new HashMap<>();

        Log.d(TAG, "Adapter initialized with " + recipeIds.size() + " recipes: IDs=" + recipeIds.toString() +
                ", Images=" + recipeImages.toString() + ", Ages=" + recipeAges.toString() +
                ", Allergies=" + allergies);
        Log.d(TAG, "Provided Titles (ignored for display): " + (recipeTitles != null ? recipeTitles.toString() : "null"));

        // Validate list sizes
        if (recipeIds.size() != recipeImages.size() || recipeIds.size() != recipeAges.size()) {
            Log.e(TAG, "List size mismatch: IDs=" + recipeIds.size() +
                    ", Images=" + recipeImages.size() + ", Ages=" + recipeAges.size());
        }
    }

    @NonNull
    @Override
    public RecipeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_recipe, parent, false);
        return new RecipeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecipeViewHolder holder, int position) {
        if (position >= recipeIds.size() || position >= recipeImages.size() || position >= recipeAges.size()) {
            Log.e(TAG, "Invalid position: " + position + ", IDs=" + recipeIds.size() +
                    ", Images=" + recipeImages.size() + ", Ages=" + recipeAges.size());
            holder.recipeTitle.setText("Error: Invalid Data");
            holder.recipeAge.setText("");
            holder.recipeImage.setImageResource(R.drawable.default_recipe_image);
            return;
        }

        String recipeId = recipeIds.get(position);
        String image = recipeImages.get(position);
        String age = recipeAges.get(position);

        // Set image and age immediately
        int imageResId = context.getResources().getIdentifier(image, "drawable", context.getPackageName());
        holder.recipeImage.setImageResource(imageResId != 0 ? imageResId : R.drawable.default_recipe_image);
        holder.recipeAge.setText(age);

        // Set placeholder title
        holder.recipeTitle.setText("Loading...");

        // Check cache for title
        if (titleCache.containsKey(recipeId)) {
            String cachedTitle = titleCache.get(recipeId);
            Log.d(TAG, "Using cached title for recipeId=" + recipeId + ": " + cachedTitle);
            holder.recipeTitle.setText(cachedTitle);
            setupClickListener(holder, recipeId, cachedTitle, image);
        } else {
            // Fetch title from Firebase
            recipesRef.child(recipeId).child("title").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    String firebaseTitle = snapshot.getValue(String.class);
                    if (firebaseTitle != null) {
                        titleCache.put(recipeId, firebaseTitle);
                        Log.d(TAG, "Fetched title for recipeId=" + recipeId + ": " + firebaseTitle);
                        holder.recipeTitle.setText(firebaseTitle);
                        setupClickListener(holder, recipeId, firebaseTitle, image);
                    } else {
                        Log.e(TAG, "No title found in Firebase for recipeId=" + recipeId);
                        holder.recipeTitle.setText("Error: Title Not Found");
                        setupClickListener(holder, recipeId, "Error: Title Not Found", image);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Log.e(TAG, "Failed to fetch title for recipeId=" + recipeId + ": " + error.getMessage());
                    holder.recipeTitle.setText("Error: Failed to Load");
                    setupClickListener(holder, recipeId, "Error: Failed to Load", image);
                }
            });
        }
    }

    private void setupClickListener(RecipeViewHolder holder, String recipeId, String title, String image) {
        holder.cardView.setOnClickListener(v -> {
            Log.d(TAG, "Clicked recipe: recipeId=" + recipeId + ", title=" + title + ", image=" + image);
            RecipesDetailsFragment recipesDetailsFragment = new RecipesDetailsFragment();
            Bundle bundle = new Bundle();
            bundle.putString("recipeId", recipeId);
            bundle.putString("image", image);
            bundle.putString("allergies", allergies);
            recipesDetailsFragment.setArguments(bundle);

            if (context instanceof FragmentActivity) {
                ((FragmentActivity) context).getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, recipesDetailsFragment)
                        .addToBackStack(null)
                        .setCustomAnimations(
                                R.anim.enter_from_right,
                                R.anim.exit_to_left,
                                R.anim.enter_from_left,
                                R.anim.exit_to_right)
                        .commit();
            } else {
                Log.e(TAG, "Context is not a FragmentActivity, cannot perform Fragment transaction");
            }
        });
    }

    @Override
    public int getItemCount() {
        return recipeIds.size();
    }

    static class RecipeViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        ImageView recipeImage;
        TextView recipeTitle;
        TextView recipeAge;

        RecipeViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.recipeCard);
            recipeImage = itemView.findViewById(R.id.recipeImage);
            recipeTitle = itemView.findViewById(R.id.recipeTitle);
            recipeAge = itemView.findViewById(R.id.recipeAge);
        }
    }
}
