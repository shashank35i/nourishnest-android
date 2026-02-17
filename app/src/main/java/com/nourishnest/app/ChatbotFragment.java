package com.nourishnest.app;

import android.animation.Animator;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ChatbotFragment extends Fragment {

    private String childName;
    private String dateOfBirth;
    private LinearLayout chatContainer;
    private LinearLayout optionsContainer;
    private ScrollView chatScroll;
    private EditText chatInput;
    private ImageView sendButton;
    private int childAgeInMonths;
    private List<ChatMessage> chatHistory = new ArrayList<>();
    private SharedPreferences preferences;
    private Gson gson = new Gson();
    private Handler handler = new Handler(Looper.getMainLooper());

    private static class ChatMessage {
        String text;
        boolean isBot;

        ChatMessage(String text, boolean isBot) {
            this.text = text;
            this.isBot = isBot;
        }
    }

    private String[] initialOptions = {
            "Recipe recommendations",
            "Nutrition information",
            "Allergies and dietary restrictions",
            "Child's eating pattern",
            "Exit"
    };

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferences = requireContext().getSharedPreferences("ChatHistory", Context.MODE_PRIVATE);
        loadChatHistory();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chatbot, container, false);

        chatContainer = view.findViewById(R.id.chat_container);
        optionsContainer = view.findViewById(R.id.options_container);
        chatScroll = view.findViewById(R.id.chat_scroll);
        chatInput = view.findViewById(R.id.chat_input);
        sendButton = view.findViewById(R.id.send_button);

        if (getArguments() != null) {
            childName = getArguments().getString("childName", "there");
            dateOfBirth = getArguments().getString("dateOfBirth");
        }

        calculateAge();
        showChatOptionsDialog();

        sendButton.setOnClickListener(v -> {
            String input = chatInput.getText().toString().trim();
            if (!TextUtils.isEmpty(input)) {
                addUserMessage(input);
                chatInput.setText("");
                hideKeyboard();
                handleFreeTextInput(input);
            }
        });

        return view;
    }

    private void showChatOptionsDialog() {
        if (chatHistory.isEmpty()) {
            startNewChat();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Welcome Back, " + childName)
                .setMessage("Would you like to continue your previous chat or start a new one?")
                .setPositiveButton("Continue", (dialog, which) -> {
                    restoreChatHistory();
                    addBotMessage("Hello " + childName + ", how may I help you?");
                    addOptions(initialOptions);
                })
                .setNegativeButton("Start New", (dialog, which) -> {
                    chatHistory.clear();
                    saveChatHistory();
                    startNewChat();
                })
                .setCancelable(false)
                .show();
    }

    private void startNewChat() {
        chatContainer.removeAllViews();
        optionsContainer.removeAllViews();
        addBotMessage("Hello " + childName + ", how may I help you?");
        addOptions(initialOptions);
    }

    private void addBotMessage(String text) {
        TextView tv = createMessageView("", true);
        chatContainer.addView(tv);
        chatHistory.add(new ChatMessage(text, true));
        saveChatHistory();
        animateMessageIn(tv);
        simulateTypingEffect(tv, text);
        scrollToBottom();
    }

    private void addUserMessage(String text) {
        TextView tv = createMessageView(text, false);
        chatContainer.addView(tv);
        chatHistory.add(new ChatMessage(text, false));
        saveChatHistory();
        animateMessageIn(tv);
        scrollToBottom();
    }

    private TextView createMessageView(String text, boolean isBot) {
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setPadding(32, 16, 32, 16);
        tv.setBackgroundResource(isBot ? R.drawable.bot_message_background : R.drawable.user_message_background);
        tv.setTextColor(Color.BLACK);
        tv.setTextSize(16);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.gravity = isBot ? Gravity.START : Gravity.END;
        lp.setMargins(16, 8, 16, 8);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void simulateTypingEffect(TextView textView, String fullText) {
        final int[] index = {0};
        final char[] chars = fullText.toCharArray();
        textView.setText("");
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (index[0] < chars.length) {
                    textView.append(String.valueOf(chars[index[0]]));
                    index[0]++;
                    handler.postDelayed(this, 30); // Adjust speed of typing effect (30ms per character)
                }
            }
        }, 30);
    }

    private void addOptions(String[] options) {
        optionsContainer.removeAllViews();
        LinearLayout optionsLayout = new LinearLayout(getContext());
        optionsLayout.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(8, 4, 8, 4);
        optionsLayout.setLayoutParams(lp);

        for (String option : options) {
            Button button = new Button(getContext());
            button.setText(option);
            button.setBackgroundResource(R.drawable.option_button_background);
            button.setTextColor(Color.WHITE);
            button.setTextSize(14);
            button.setAllCaps(false);
            button.setPadding(16, 12, 16, 12);
            LinearLayout.LayoutParams buttonLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            buttonLp.setMargins(0, 4, 0, 4);
            button.setLayoutParams(buttonLp);
            button.setOnClickListener(v -> {
                addUserMessage(option);
                optionsContainer.removeAllViews();
                handler.postDelayed(() -> handleSelection(option), 2000); // 2-second delay
            });
            optionsLayout.addView(button);
            animateMessageIn(button);
        }

        optionsContainer.addView(optionsLayout);
        saveChatHistory();
    }

    private void animateMessageIn(View view) {
        view.setAlpha(0f);
        view.setTranslationY(50f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(300)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
    }

    private void scrollToBottom() {
        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void handleSelection(String selection) {
        switch (selection) {
            case "Recipe recommendations":
                addBotMessage("Your child is approximately " + childAgeInMonths + " months old.");
                if (childAgeInMonths >= 6) {
                    addBotMessage("I recommend the following recipe for 6+ months:");
                    addBotMessage(getRecipeDetails());
                } else {
                    addBotMessage("Your child may be too young for solids. Please consult a doctor for advice.");
                }
                addOptions(new String[]{"More recipes", "Back to main menu", "Exit"});
                break;
            case "More recipes":
                addBotMessage("Here's another recipe idea: Apple and Pear Puree");
                addBotMessage("Age: 6+ months\nPrep Time: 10 mins\nCook Time: 15 mins\nIngredients: 1 apple, 1 pear, water\nMethod: Peel and chop fruits, steam for 12-15 minutes, blend with water.\nNutrition: Vitamin C, Fiber\nStorage: Refrigerate for 48 hours or freeze for 3 months.");
                addOptions(new String[]{"Back to main menu", "Exit"});
                break;
            case "Nutrition information":
                addBotMessage("Here is general nutrition information based on our recipes:");
                addBotMessage("Rich in Vitamin A from carrots, Iron from beetroot, Protein from peas, Fiber from sweet potato.");
                addOptions(new String[]{"More nutrition tips", "Back to main menu", "Exit"});
                break;
            case "More nutrition tips":
                addBotMessage("Additional tips: Introduce one new food at a time to monitor allergies. Ensure a variety of colors in meals for balanced nutrients.");
                addOptions(new String[]{"Back to main menu", "Exit"});
                break;
            case "Allergies and dietary restrictions":
                addBotMessage("Your child's allergies: None");
                addBotMessage("Dietary Restrictions: None");
                addBotMessage("If this is incorrect, update in the Profile tab.");
                addOptions(new String[]{"Back to main menu", "Exit"});
                break;
            case "Child's eating pattern":
                addBotMessage("Your child's eating pattern: Eats everything");
                addBotMessage("Solids: Purees");
                addBotMessage("If this has changed, update in the Profile tab.");
                addOptions(new String[]{"Back to main menu", "Exit"});
                break;
            case "Back to main menu":
                addBotMessage("How else may I help you?");
                addOptions(initialOptions);
                break;
            case "Exit":
                addBotMessage("Goodbye! Feel free to come back anytime.");
                optionsContainer.removeAllViews();
                break;
            case "Yes, show recipes":
                addBotMessage("Here's a recommended recipe for " + childName + ":");
                addBotMessage(getRecipeDetails());
                addOptions(new String[]{"More recipes", "Back to main menu", "Exit"});
                break;
        }
    }

    private void handleFreeTextInput(String input) {
        input = input.toLowerCase().trim();
        if (input.matches("hi|hello|hey")) {
            addBotMessage("Hi " + childName + "! Nice to hear from you. How can I assist you today?");
            addOptions(initialOptions);
        } else if (input.contains("recipe") || input.contains("food") || input.contains("meal")) {
            addBotMessage("Would you like recipe recommendations for " + childName + "?");
            addOptions(new String[]{"Yes, show recipes", "Back to main menu", "Exit"});
        } else if (input.contains("nutrition") || input.contains("nutrient") || input.contains("healthy")) {
            addBotMessage("Here is general nutrition information based on our recipes:");
            addBotMessage("Our recipes provide balanced nutrients like Vitamin A, Iron, Protein, and Fiber.");
            addOptions(new String[]{"More nutrition tips", "Back to main menu", "Exit"});
        } else if (input.contains("allergy") || input.contains("allergies") || input.contains("restriction")) {
            addBotMessage("Your child's allergies: None. Dietary Restrictions: None. Update in Profile if needed.");
            addOptions(new String[]{"Back to main menu", "Exit"});
        } else if (input.contains("eat") || input.contains("eating") || input.contains("food habit")) {
            addBotMessage("Your child's eating pattern: Eats everything. Solids: Purees.");
            addBotMessage("Update in Profile if this has changed.");
            addOptions(new String[]{"Back to main menu", "Exit"});
        } else if (input.contains("age") || input.contains("how old")) {
            addBotMessage(childName + " is approximately " + childAgeInMonths + " months old.");
            addOptions(new String[]{"Recipe recommendations", "Back to main menu", "Exit"});
        } else if (input.contains("help") || input.contains("assist")) {
            addBotMessage("I'm here to help! Please choose an option or tell me more about what you need.");
            addOptions(initialOptions);
        } else {
            addBotMessage("I'm not sure how to help with that. Try asking about recipes, nutrition, or your child's eating habits!");
            addOptions(initialOptions);
        }
    }

    private void calculateAge() {
        childAgeInMonths = 0;
        if (dateOfBirth != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy");
                LocalDate birth = LocalDate.parse(dateOfBirth, dtf);
                LocalDate now = LocalDate.now();
                Period period = Period.between(birth, now);
                childAgeInMonths = period.getYears() * 12 + period.getMonths();
            } catch (Exception e) {
                // Ignore parsing errors
            }
        }
    }

    private String getRecipeDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append("Title: Rainbow Vegetable Puree\n");
        sb.append("Age: 6+ months\n");
        sb.append("Prep Time: 15 mins\n");
        sb.append("Cook Time: 20 mins\n");
        sb.append("Servings: 4 portions\n");
        sb.append("Description: A colorful, nutrient-rich blend for 6+ months\n");
        sb.append("Ingredients: 2 medium carrots, peeled, 1 sweet potato, peeled, 1 cup butternut squash, cubed, 1 cup green peas, 1 small beetroot, peeled, Water for cooking\n");
        sb.append("Method: Wash and chop vegetables into small cubes. Steam carrots and sweet potato for 10-12 minutes. Add peas and cook for 3-4 minutes. Steam beetroot separately. Blend each vegetable with cooking water. Layer purées for a rainbow effect.\n");
        sb.append("Nutrition: Rich in Vitamin A from carrots, Iron from beetroot, Protein from peas, Fiber from sweet potato.\n");
        sb.append("Storage: Refrigerate in airtight containers for 48 hours or freeze for 3 months. Reheat thoroughly and cool before serving.");
        return sb.toString();
    }

    private void saveChatHistory() {
        SharedPreferences.Editor editor = preferences.edit();
        editor.putString("chat_history", gson.toJson(chatHistory));
        editor.apply();
    }

    private void loadChatHistory() {
        String json = preferences.getString("chat_history", null);
        if (json != null) {
            chatHistory = gson.fromJson(json, new TypeToken<List<ChatMessage>>(){}.getType());
        }
    }

    private void restoreChatHistory() {
        chatContainer.removeAllViews();
        optionsContainer.removeAllViews();
        for (ChatMessage message : chatHistory) {
            TextView tv = createMessageView(message.text, message.isBot);
            chatContainer.addView(tv);
            if (chatContainer.getChildCount() > chatHistory.size() - 5) {
                animateMessageIn(tv);
            }
        }
        scrollToBottom();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(chatInput.getWindowToken(), 0);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        saveChatHistory();
    }
}
