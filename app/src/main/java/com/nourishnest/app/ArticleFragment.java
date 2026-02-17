package com.nourishnest.app;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class ArticleFragment extends Fragment {

    private static final String TAG = "ArticleFragment";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_article, container, false);

        // Back button
        ImageView backButton = view.findViewById(R.id.btn_back);
        backButton.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        // Get data from arguments
        Bundle args = getArguments();
        String title = args != null ? args.getString("ARTICLE_TITLE", "") : "";
        String content = generateArticleContent(title);

        // Log the title and content
        Log.d(TAG, "Received ARTICLE_TITLE: " + title);
        Log.d(TAG, "Generated content: " + content);
        Log.d(TAG, "Content length: " + content.length() + " characters");

        // Find TextViews
        TextView headerTitle = view.findViewById(R.id.header_title);
        TextView titleTextView = view.findViewById(R.id.article_title);
        TextView contentTextView = view.findViewById(R.id.article_content);

        // Ensure TextView properties support full content display
        contentTextView.setMaxLines(Integer.MAX_VALUE);
        contentTextView.setEllipsize(null);

        // Set article data
        headerTitle.setText(title);
        titleTextView.setText(title);
        contentTextView.setText(content);

        // Animate content entrance
        animateContentEntrance(titleTextView, contentTextView);

        return view;
    }

    private String generateArticleContent(String title) {
        switch (title) {
            case "How to introduce allergens safely":
                return "Introducing allergens to your baby is a vital step in building a healthy diet. Early exposure can reduce the risk of food allergies. Follow these expert-recommended steps:\n\n" +
                        "1. **Begin Early**: Introduce allergens between 4-6 months, with pediatrician approval, especially for high-risk infants.\n" +
                        "2. **Pediatrician Consultation**: Discuss with your doctor, particularly if allergies run in the family.\n" +
                        "3. **Single Allergen Introduction**: Start with one allergen (e.g., peanut powder or egg) in small doses to monitor reactions.\n" +
                        "4. **Monitor Reactions**: Watch for signs like rashes, swelling, or breathing difficulties. Stop and seek medical help if reactions occur.\n" +
                        "5. **Safe Food Forms**: Use diluted peanut powder mixed with breast milk or formula to avoid choking hazards.\n" +
                        "6. **Regular Inclusion**: Once tolerated, include allergens regularly to maintain tolerance.\n" +
                        "7. **Emergency Preparedness**: Have an action plan for allergic reactions, including emergency contacts.\n" +
                        "8. **Track Progress**: Maintain a food diary to record introductions and any symptoms.\n" +
                        "9. **Gradual Scaling**: Increase allergen amounts slowly as tolerance builds.\n" +
                        "10. **Stay Updated**: Follow the latest guidelines from trusted sources like the American Academy of Pediatrics.\n\n" +
                        "With careful planning and professional guidance, allergen introduction can be safe and beneficial for your baby.";

            case "Signs baby is ready for solids":
                return "Starting solids is a significant milestone. Look for these signs to ensure your baby is ready for a smooth transition:\n\n" +
                        "1. **Developmental Age**: Babies are typically ready between 6-12 months, but readiness signs are key.\n" +
                        "2. **Stable Head Control**: Your baby should hold their head steady without support.\n" +
                        "3. **Supported Sitting**: Ability to sit in a high chair with minimal help.\n" +
                        "4. **Food Curiosity**: Showing interest in others’ food, such as reaching or mimicking chewing.\n" +
                        "5. **Tongue-Thrust Reflex Gone**: No longer pushing food out with their tongue, indicating swallowing ability.\n" +
                        "6. **Increased Hunger**: Frequent feeding demands or dissatisfaction after milk.\n" +
                        "7. **Hand-Eye Coordination**: Bringing objects to their mouth with ease.\n" +
                        "8. **Chewing Movements**: Making chewing motions with gums, even without teeth.\n" +
                        "9. **Weight Gain**: Typically doubling birth weight, around 13-15 pounds.\n" +
                        "10. **Feeding Enthusiasm**: Showing excitement during feeding attempts.\n\n" +
                        "Introduce solids gradually with single-ingredient purees, ensuring a positive feeding experience.";

            case "Foods to avoid in early months":
                return "Certain foods pose risks to babies due to choking, allergies, or digestion. Avoid these in the early months:\n\n" +
                        "1. **Honey**: Risk of botulism in infants under 12 months.\n" +
                        "2. **Whole Nuts/Seeds**: Choking hazards; avoid until age 4-5.\n" +
                        "3. **Cow’s Milk**: Not suitable as a main drink before 12 months, though fine in small cooking amounts.\n" +
                        "4. **Added Salt**: Baby kidneys can’t process high sodium.\n" +
                        "5. **Sugary Foods/Drinks**: Risk of tooth decay and unhealthy habits.\n" +
                        "6. **Raw/Undercooked Eggs**: Risk of salmonella; ensure fully cooked.\n" +
                        "7. **High-Mercury Fish**: Avoid shark, swordfish, or tuna.\n" +
                        "8. **Choking Risks**: Avoid popcorn, whole grapes, or raw carrots unless pureed or finely chopped.\n" +
                        "9. **Processed Foods**: High in additives, unsuitable for babies.\n" +
                        "10. **Unpasteurized Dairy**: Risk of bacterial contamination like listeria.\n\n" +
                        "Choose age-appropriate foods and consult a pediatrician for personalized advice.";

            case "Best times to feed your baby":
                return "A well-timed feeding schedule supports healthy growth and routines. Here’s how to choose the best times:\n\n" +
                        "1. **Morning Meals**: Offer solids after the first milk feed when your baby is alert.\n" +
                        "2. **Midday Feeding**: Align with family lunch to encourage social eating.\n" +
                        "3. **Evening Solids**: A light meal before bed may promote longer sleep, avoiding heavy foods.\n" +
                        "4. **Routine Timing**: Set consistent meal times, e.g., 8 AM, 12 PM, 5 PM.\n" +
                        "5. **Hunger Cues**: Feed when your baby shows signs like lip-smacking or fussiness.\n" +
                        "6. **Spaced Meals**: Allow 2-3 hours between meals to avoid digestive issues.\n" +
                        "7. **Milk Feed Alignment**: Initially, offer solids after milk for balanced nutrition.\n" +
                        "8. **Flexible Scheduling**: Adjust as nap times or growth change.\n" +
                        "9. **Calm Setting**: Feed in a distraction-free environment for focus.\n" +
                        "10. **Engaged Mood**: Ensure your baby is awake and not overly tired.\n\n" +
                        "A consistent, responsive schedule creates joyful feeding moments.";
            default:
                return "Content not available.";
        }
    }

    private void animateContentEntrance(TextView title, TextView content) {
        // Fade and slide animation for title
        title.setAlpha(0f);
        title.setTranslationY(50f);
        ObjectAnimator titleAnimator = ObjectAnimator.ofFloat(title, "alpha", 0f, 1f);
        titleAnimator.setDuration(600);
        titleAnimator.setInterpolator(new DecelerateInterpolator());
        ObjectAnimator titleSlide = ObjectAnimator.ofFloat(title, "translationY", 50f, 0f);
        titleSlide.setDuration(600);
        titleSlide.setInterpolator(new DecelerateInterpolator());

        // Fade and slide animation for content
        content.setAlpha(0f);
        content.setTranslationY(50f);
        ObjectAnimator contentAnimator = ObjectAnimator.ofFloat(content, "alpha", 0f, 1f);
        contentAnimator.setDuration(600);
        contentAnimator.setStartDelay(200);
        contentAnimator.setInterpolator(new DecelerateInterpolator());
        ObjectAnimator contentSlide = ObjectAnimator.ofFloat(content, "translationY", 50f, 0f);
        contentSlide.setDuration(600);
        contentSlide.setStartDelay(200);
        contentSlide.setInterpolator(new DecelerateInterpolator());

        titleAnimator.start();
        titleSlide.start();
        contentAnimator.start();
        contentSlide.start();
    }
}
