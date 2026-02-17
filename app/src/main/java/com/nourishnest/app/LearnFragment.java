package com.nourishnest.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class LearnFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activtiy_tips, container, false);

        // Back button
        ImageView backArrow = view.findViewById(R.id.btn_back);
        backArrow.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        // Find article LinearLayouts
        LinearLayout article1 = view.findViewById(R.id.article_1);
        LinearLayout article2 = view.findViewById(R.id.article_2);
        LinearLayout article3 = view.findViewById(R.id.article_3);
        LinearLayout article4 = view.findViewById(R.id.article_4);

        // Set click listeners for articles
        article1.setOnClickListener(v -> openArticle(
                "How to introduce allergens safely",
                "Learn the step-by-step process for introducing common allergens to your baby safely."
        ));

        article2.setOnClickListener(v -> openArticle(
                "Signs baby is ready for solids",
                "Key developmental signs that show your baby is ready to start eating solid foods."
        ));

        article3.setOnClickListener(v -> openArticle(
                "Foods to avoid in early months",
                "A complete guide to foods that are not safe for babies during their early months."
        ));

        article4.setOnClickListener(v -> openArticle(
                "Best times to feed your baby",
                "Tips for creating an optimal feeding schedule for your little one."
        ));

        return view;
    }

    private void openArticle(String title, String content) {
        ArticleFragment articleFragment = new ArticleFragment();
        Bundle bundle = new Bundle();
        bundle.putString("ARTICLE_TITLE", title);
        bundle.putString("ARTICLE_CONTENT", content);
        articleFragment.setArguments(bundle);

        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, articleFragment)
                .addToBackStack(null)
                .setCustomAnimations(
                        R.anim.enter_from_right,
                        R.anim.exit_to_left,
                        R.anim.enter_from_left,
                        R.anim.exit_to_right)
                .commit();
    }
}
