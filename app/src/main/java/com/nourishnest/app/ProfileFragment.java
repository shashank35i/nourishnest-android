package com.nourishnest.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.squareup.picasso.Transformation;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ProfileFragment extends Fragment {

    private static final String PREFS_NAME = "NourishNestPrefs";
    private static final String KEY_CHILD_NAME = "childName";
    private static final String KEY_DATE_OF_BIRTH = "dateOfBirth";
    private static final String KEY_PROFILE_IMAGE_BASE64 = "profileImageBase64";
    private static final String KEY_USERS_SET = "usersSet";
    private static final String KEY_CURRENT_USER = "currentUser";
    private static final String KEY_EMAIL = "email";
    private ImageView babyPhoto;
    private TextView babyName;
    private TextView babyAge;
    private Button logoutButton;
    private TextView accountSwitcherUsername;
    private ImageView accountSwitcherArrow;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private ActivityResultLauncher<PickVisualMediaRequest> photoPickerLauncher;
    private List<String> userIds;
    private BottomSheetDialog bottomSheetDialog;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        // Initialize views
        babyPhoto = view.findViewById(R.id.baby_photo);
        babyName = view.findViewById(R.id.baby_name);
        babyAge = view.findViewById(R.id.baby_age);
        logoutButton = view.findViewById(R.id.logout_button);
        accountSwitcherUsername = view.findViewById(R.id.account_switcher_username);
        accountSwitcherArrow = view.findViewById(R.id.account_switcher_arrow);

        // Apply fonts
        babyName.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));
        babyAge.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        logoutButton.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica));
        accountSwitcherUsername.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));

        // Initialize photo picker launcher
        photoPickerLauncher = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri != null) {
                        requireContext().getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        uploadImageToDatabase(uri);
                    } else {
                        Toast.makeText(requireContext(), "No image selected", Toast.LENGTH_SHORT).show();
                    }
                });

        // Load user IDs
        userIds = loadUserIds();

        // Set click listeners
        view.findViewById(R.id.account_switcher_container).setOnClickListener(v -> showAccountSwitcher());
        logoutButton.setOnClickListener(v -> logout());
        view.findViewById(R.id.edit_photo_icon).setOnClickListener(v -> openPhotoPicker());

        // Load profile data
        loadProfileData();

        return view;
    }

    private void openPhotoPicker() {
        photoPickerLauncher.launch(new PickVisualMediaRequest());
    }

    private void uploadImageToDatabase(Uri imageUri) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(requireContext(), "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }
        if (imageUri == null) {
            Toast.makeText(requireContext(), "No image selected", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // Load and compress image
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(requireContext().getContentResolver(), imageUri);
            if (bitmap == null) {
                Toast.makeText(requireContext(), "Failed to load image", Toast.LENGTH_SHORT).show();
                return;
            }

            // Compress image to Base64
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
            byte[] bytes = baos.toByteArray();
            String base64Image = Base64.encodeToString(bytes, Base64.DEFAULT);
            Log.d("ImageUpload", "Base64 string length: " + base64Image.length());

            // Upload to Firebase
            String userId = user.getUid();
            mDatabase.child("kids_data").child(userId).child("profileImageBase64").setValue(base64Image)
                    .addOnSuccessListener(aVoid -> {
                        // Cache the Base64 string
                        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                        prefs.edit()
                                .putString(KEY_PROFILE_IMAGE_BASE64 + "_" + userId, base64Image)
                                .apply();
                        Log.d("ImageUpload", "Image cached successfully for user: " + userId);

                        // Display the image directly from Bitmap
                        Bitmap circularBitmap = new CircleTransform().transform(Bitmap.createBitmap(bitmap));
                        if (circularBitmap != null) {
                            babyPhoto.setImageBitmap(circularBitmap);
                            Toast.makeText(requireContext(), "Profile image updated", Toast.LENGTH_SHORT).show();
                        } else {
                            Log.e("ImageLoad", "Circular bitmap is null after upload transformation");
                            babyPhoto.setImageResource(R.drawable.logo);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e("DatabaseError", "Failed to upload image: " + e.getMessage(), e);
                        Toast.makeText(requireContext(), "Failed to upload image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        babyPhoto.setImageResource(R.drawable.logo);
                    });
        } catch (IOException e) {
            Log.e("UploadError", "Error processing image: " + e.getMessage(), e);
            Toast.makeText(requireContext(), "Error processing image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            babyPhoto.setImageResource(R.drawable.logo);
        }
    }

    private void logout() {
        mAuth.signOut();
        requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        requireActivity().finish();
        Toast.makeText(requireContext(), "Logged out successfully", Toast.LENGTH_SHORT).show();
    }

    private List<String> loadUserIds() {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> userIdSet = prefs.getStringSet(KEY_USERS_SET, new HashSet<>());
        return new ArrayList<>(userIdSet);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == getActivity().RESULT_OK && data != null) {
            String newUserId = data.getStringExtra("newUserId");
            String email = data.getStringExtra("email");
            if (newUserId != null && email != null) {
                saveUserId(newUserId, email);
                userIds.add(newUserId);
                switchAccount(newUserId, email);
                showAccountSwitcher(); // Refresh the dialog to show the new account as current
            }
        }
    }

    private void showAccountSwitcher() {
        if (bottomSheetDialog != null && bottomSheetDialog.isShowing()) {
            bottomSheetDialog.dismiss();
        }
        bottomSheetDialog = new BottomSheetDialog(requireContext());
        View bottomSheetView = LayoutInflater.from(requireContext()).inflate(R.layout.bottom_sheet_account_switcher, null);
        bottomSheetDialog.setContentView(bottomSheetView);

        LinearLayout otherUsersContainer = bottomSheetView.findViewById(R.id.other_users_container);
        otherUsersContainer.removeAllViews();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        final String currentUserId = currentUser != null ? currentUser.getUid() : null;
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // Synchronize SharedPreferences with Firebase Auth
        if (currentUserId != null) {
            String storedUserId = prefs.getString(KEY_CURRENT_USER, null);
            if (!currentUserId.equals(storedUserId)) {
                prefs.edit().putString(KEY_CURRENT_USER, currentUserId).apply();
            }
        }

        // Current User
        if (currentUserId != null) {
            ImageView currentUserProfileImage = bottomSheetView.findViewById(R.id.current_user_profile_image);
            TextView currentUserUsername = bottomSheetView.findViewById(R.id.current_user_username);
            ImageView currentUserCheckmark = bottomSheetView.findViewById(R.id.current_user_checkmark);
            LinearLayout currentUserContainer = bottomSheetView.findViewById(R.id.current_user_container);

            // Load cached child name and profile image
            String cachedChildName = prefs.getString(KEY_CHILD_NAME + "_" + currentUserId, null);
            String cachedImage = prefs.getString(KEY_PROFILE_IMAGE_BASE64 + "_" + currentUserId, null);

            if (cachedChildName != null) {
                currentUserUsername.setText(cachedChildName);
            } else {
                currentUserUsername.setText("Loading...");
            }
            loadProfileImage(currentUserProfileImage, cachedImage, currentUserId);

            // Make current user clickable to close dialog
            currentUserContainer.setOnClickListener(v -> bottomSheetDialog.dismiss());
            currentUserCheckmark.setVisibility(View.VISIBLE); // Highlight current user
        } else {
            bottomSheetView.findViewById(R.id.current_user_container).setVisibility(View.GONE);
        }

        // Other Users
        for (String userId : userIds) {
            if (userId.equals(currentUserId)) continue; // Skip current user

            LinearLayout userItem = new LinearLayout(requireContext());
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            userItem.setLayoutParams(layoutParams);
            userItem.setOrientation(LinearLayout.HORIZONTAL);
            userItem.setPadding(convertDpToPx(16), convertDpToPx(12), convertDpToPx(16), convertDpToPx(12));
            userItem.setBackground(ContextCompat.getDrawable(requireContext(), android.R.drawable.list_selector_background));

            ImageView profileImage = new ImageView(requireContext());
            LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(
                    convertDpToPx(40), convertDpToPx(40));
            imageParams.setMargins(0, 0, convertDpToPx(12), 0);
            profileImage.setLayoutParams(imageParams);
            profileImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
            profileImage.setBackgroundResource(R.drawable.circle_background);
            profileImage.setPadding(convertDpToPx(2), convertDpToPx(2), convertDpToPx(2), convertDpToPx(2));

            TextView userText = new TextView(requireContext());
            userText.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            userText.setTextSize(16);
            userText.setTextColor(ContextCompat.getColor(requireContext(), R.color.nn_on_surface));
            userText.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.helvetica_bold));

            ImageView checkmark = new ImageView(requireContext());
            checkmark.setLayoutParams(new LinearLayout.LayoutParams(
                    convertDpToPx(24), convertDpToPx(24)));
            checkmark.setImageResource(R.drawable.ic_check);
            checkmark.setContentDescription("User checkmark");
            checkmark.setVisibility(View.GONE);

            // Load cached data
            String cachedChildName = prefs.getString(KEY_CHILD_NAME + "_" + userId, null);
            String cachedImage = prefs.getString(KEY_PROFILE_IMAGE_BASE64 + "_" + userId, null);

            if (cachedChildName != null) {
                userText.setText(cachedChildName);
            } else {
                userText.setText("Loading...");
            }
            loadProfileImage(profileImage, cachedImage, userId);

            userItem.setOnClickListener(v -> {
                String userEmail = prefs.getString(KEY_EMAIL + "_" + userId, null);
                if (userEmail != null) {
                    switchAccount(userId, userEmail);
                    bottomSheetDialog.dismiss();
                } else {
                    mDatabase.child("kids_data").child(userId).child("email").addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            String email = snapshot.getValue(String.class);
                            if (email != null) {
                                prefs.edit().putString(KEY_EMAIL + "_" + userId, email).apply();
                                switchAccount(userId, email);
                            } else {
                                Toast.makeText(requireContext(), "Failed to fetch account email", Toast.LENGTH_SHORT).show();
                            }
                            bottomSheetDialog.dismiss();
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Log.e("ProfileFragment", "Failed to fetch email for user " + userId + ": " + error.getMessage());
                            Toast.makeText(requireContext(), "Failed to switch account", Toast.LENGTH_SHORT).show();
                            bottomSheetDialog.dismiss();
                        }
                    });
                }
            });

            userItem.addView(profileImage);
            userItem.addView(userText);
            userItem.addView(checkmark);
            otherUsersContainer.addView(userItem);
        }

        // Add Account Option
        bottomSheetView.findViewById(R.id.add_account_container).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.putExtra("addAccount", true);
            startActivityForResult(intent, 100);
            bottomSheetDialog.dismiss();
        });

        bottomSheetDialog.show();
        accountSwitcherArrow.setRotation(180);
        bottomSheetDialog.setOnDismissListener(dialog -> accountSwitcherArrow.setRotation(0));
    }

    private void switchAccount(String userId, String email) {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String password = prefs.getString("password_" + userId, null);
        Log.d("ProfileFragment", "Switching to userId: " + userId + ", email: " + email + ", password found: " + (password != null ? "Yes" : "No"));

        prefs.edit().putString(KEY_CURRENT_USER, userId).apply();
        prefs.edit().putString(KEY_EMAIL + "_" + userId, email).apply();

        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.putExtra("switchAccount", true);
        intent.putExtra("userId", userId);
        intent.putExtra("email", email);
        if (password != null) {
            intent.putExtra("password", password);
            Log.d("ProfileFragment", "Password included in intent for userId: " + userId);
        } else {
            Log.w("ProfileFragment", "No password stored for userId: " + userId + ", prompting for password");
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    private void loadProfileImage(ImageView imageView, String cachedImage, String userId) {
        if (cachedImage != null && !cachedImage.isEmpty()) {
            try {
                byte[] decodedBytes = Base64.decode(cachedImage, Base64.DEFAULT);
                Bitmap decodedBitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                if (decodedBitmap != null) {
                    Bitmap circularBitmap = new CircleTransform().transform(Bitmap.createBitmap(decodedBitmap));
                    if (circularBitmap != null) {
                        imageView.setImageBitmap(circularBitmap);
                        return;
                    }
                }
            } catch (Exception e) {
                Log.e("ImageDecode", "Error decoding cached image for user " + userId + ": " + e.getMessage(), e);
            }
        }

        mDatabase.child("kids_data").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String base64Image = snapshot.child("profileImageBase64").getValue(String.class);
                if (base64Image != null && !base64Image.isEmpty()) {
                    try {
                        byte[] decodedBytes = Base64.decode(base64Image, Base64.DEFAULT);
                        Bitmap decodedBitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                        if (decodedBitmap != null) {
                            Bitmap circularBitmap = new CircleTransform().transform(Bitmap.createBitmap(decodedBitmap));
                            if (circularBitmap != null) {
                                imageView.setImageBitmap(circularBitmap);
                                SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                                prefs.edit().putString(KEY_PROFILE_IMAGE_BASE64 + "_" + userId, base64Image).apply();
                            } else {
                                imageView.setImageResource(R.drawable.logo);
                            }
                        } else {
                            imageView.setImageResource(R.drawable.logo);
                        }
                    } catch (Exception e) {
                        Log.e("ImageDecode", "Error decoding Firebase image for user " + userId + ": " + e.getMessage(), e);
                        imageView.setImageResource(R.drawable.logo);
                    }
                } else {
                    imageView.setImageResource(R.drawable.logo);
                }
                String childName = snapshot.child("childName").getValue(String.class);
                if (childName != null) {
                    View parent = (View) imageView.getParent();
                    TextView usernameTextView = parent.findViewById(R.id.current_user_username);
                    if (usernameTextView == null) {
                        usernameTextView = (TextView) ((LinearLayout) parent).getChildAt(1);
                    }
                    if (usernameTextView != null) {
                        usernameTextView.setText(childName);
                        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                        prefs.edit().putString(KEY_CHILD_NAME + "_" + userId, childName).apply();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("ImageDecode", "Failed to fetch data for user " + userId + ": " + error.getMessage());
                imageView.setImageResource(R.drawable.logo);
                View parent = (View) imageView.getParent();
                TextView usernameTextView = parent.findViewById(R.id.current_user_username);
                if (usernameTextView == null) {
                    usernameTextView = (TextView) ((LinearLayout) parent).getChildAt(1);
                }
                if (usernameTextView != null) {
                    usernameTextView.setText("Name not set");
                }
            }
        });
    }

    private int convertDpToPx(int dp) {
        return (int) (dp * requireContext().getResources().getDisplayMetrics().density);
    }

    private void saveUserId(String userId, String email) {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> userIdSet = new HashSet<>(prefs.getStringSet(KEY_USERS_SET, new HashSet<>()));
        userIdSet.add(userId);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putStringSet(KEY_USERS_SET, userIdSet);
        editor.putString(KEY_EMAIL + "_" + userId, email);
        editor.putString(KEY_CURRENT_USER, userId);
        editor.apply();
    }

    private void loadProfileData() {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String currentUserId = prefs.getString(KEY_CURRENT_USER, mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : null);

        if (currentUserId != null) {
            String cachedChildName = prefs.getString(KEY_CHILD_NAME + "_" + currentUserId, null);
            if (cachedChildName != null) {
                accountSwitcherUsername.setText(cachedChildName);
            } else {
                accountSwitcherUsername.setText("Loading...");
                mDatabase.child("kids_data").child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String childName = snapshot.child("childName").getValue(String.class);
                        if (childName != null) {
                            accountSwitcherUsername.setText(childName);
                            prefs.edit().putString(KEY_CHILD_NAME + "_" + currentUserId, childName).apply();
                        } else {
                            accountSwitcherUsername.setText("Name not set");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        accountSwitcherUsername.setText("Name not set");
                    }
                });
            }

            String childName = prefs.getString(KEY_CHILD_NAME + "_" + currentUserId, null);
            String dateOfBirth = prefs.getString(KEY_DATE_OF_BIRTH + "_" + currentUserId, null);
            String base64Image = prefs.getString(KEY_PROFILE_IMAGE_BASE64 + "_" + currentUserId, null);

            Log.d("ProfileData", "Cache - User: " + currentUserId + ", Name: " + childName + ", DOB: " + dateOfBirth + ", Image Length: " + (base64Image != null ? base64Image.length() : 0));

            babyPhoto.setImageResource(R.drawable.logo);

            if (childName != null && !childName.isEmpty()) {
                babyName.setText(childName);
            } else {
                babyName.setText("Name not set");
            }
            if (dateOfBirth != null && !dateOfBirth.isEmpty()) {
                babyAge.setText("Age: " + calculateAge(dateOfBirth));
            } else {
                babyAge.setText("Age: Not available");
            }

            if (base64Image != null && !base64Image.isEmpty()) {
                try {
                    byte[] decodedBytes = Base64.decode(base64Image, Base64.DEFAULT);
                    Log.d("ImageDecode", "Decoded byte array length: " + decodedBytes.length);
                    Bitmap decodedBitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                    if (decodedBitmap != null) {
                        Bitmap circularBitmap = new CircleTransform().transform(Bitmap.createBitmap(decodedBitmap));
                        if (circularBitmap != null) {
                            babyPhoto.setImageBitmap(circularBitmap);
                            Log.d("ImageLoad", "Cached image loaded successfully");
                            return;
                        } else {
                            Log.e("ImageLoad", "Circular bitmap is null after transformation");
                        }
                    } else {
                        Log.e("ImageDecode", "Decoded bitmap is null");
                    }
                } catch (Exception e) {
                    Log.e("ImageDecode", "Error decoding cached image: " + e.getMessage(), e);
                }
            }

            Log.d("ProfileData", "Fetching data for UserID: " + currentUserId);
            DatabaseReference userRef = mDatabase.child("kids_data").child(currentUserId);

            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    String childName = snapshot.child("childName").getValue(String.class);
                    String dateOfBirth = snapshot.child("dateOfBirth").getValue(String.class);
                    String base64Image = snapshot.child("profileImageBase64").getValue(String.class);

                    Log.d("ProfileData", "Firebase - Name: " + childName + ", DOB: " + dateOfBirth + ", Image Length: " + (base64Image != null ? base64Image.length() : 0));

                    SharedPreferences.Editor editor = prefs.edit();
                    editor.putString(KEY_CHILD_NAME + "_" + currentUserId, childName);
                    editor.putString(KEY_DATE_OF_BIRTH + "_" + currentUserId, dateOfBirth);
                    editor.putString(KEY_PROFILE_IMAGE_BASE64 + "_" + currentUserId, base64Image);
                    editor.apply();

                    babyName.setText(childName != null && !childName.isEmpty() ? childName : "Name not set");
                    babyAge.setText(dateOfBirth != null && !dateOfBirth.isEmpty() ?
                            "Age: " + calculateAge(dateOfBirth) : "Age: Not available");

                    if (base64Image != null && !base64Image.isEmpty()) {
                        try {
                            byte[] decodedBytes = Base64.decode(base64Image, Base64.DEFAULT);
                            Log.d("ImageDecode", "Firebase decoded byte array length: " + decodedBytes.length);
                            Bitmap decodedBitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                            if (decodedBitmap != null) {
                                Bitmap circularBitmap = new CircleTransform().transform(Bitmap.createBitmap(decodedBitmap));
                                if (circularBitmap != null) {
                                    babyPhoto.setImageBitmap(circularBitmap);
                                    Log.d("ImageLoad", "Firebase image loaded successfully");
                                } else {
                                    Log.e("ImageLoad", "Circular bitmap is null after Firebase transformation");
                                    babyPhoto.setImageResource(R.drawable.logo);
                                }
                            } else {
                                Log.e("ImageDecode", "Firebase decoded bitmap is null");
                                babyPhoto.setImageResource(R.drawable.logo);
                            }
                        } catch (Exception e) {
                            Log.e("ImageDecode", "Error decoding Firebase image: " + e.getMessage(), e);
                            babyPhoto.setImageResource(R.drawable.logo);
                        }
                    } else {
                        Log.d("ImageLoad", "No Firebase image found");
                        babyPhoto.setImageResource(R.drawable.logo);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Log.e("ProfileData", "Failed to load profile data: " + error.getMessage());
                    Toast.makeText(requireContext(), "Failed to load profile data: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    babyName.setText("Name not set");
                    babyAge.setText("Age: Not available");
                    babyPhoto.setImageResource(R.drawable.logo);
                }
            });
        } else {
            Log.e("Auth", "No user logged in");
            Toast.makeText(requireContext(), "User not logged in", Toast.LENGTH_SHORT).show();
            babyName.setText("Name not set");
            babyAge.setText("Age: Not available");
            babyPhoto.setImageResource(R.drawable.logo);
            accountSwitcherUsername.setText("No User");
        }
    }

    private String calculateAge(String dateOfBirth) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
            Date dob = sdf.parse(dateOfBirth);
            Calendar dobCal = Calendar.getInstance();
            dobCal.setTime(dob);
            Calendar today = Calendar.getInstance();

            int years = today.get(Calendar.YEAR) - dobCal.get(Calendar.YEAR);
            int months = today.get(Calendar.MONTH) - dobCal.get(Calendar.MONTH);
            int days = today.get(Calendar.DAY_OF_MONTH) - dobCal.get(Calendar.DAY_OF_MONTH);

            if (days < 0) {
                months--;
                days += today.getActualMaximum(Calendar.DAY_OF_MONTH);
            }
            if (months < 0) {
                years--;
                months += 12;
            }

            if (years > 0) {
                return years + (years == 1 ? " year" : " years");
            } else if (months > 0) {
                return months + (months == 1 ? " month" : " months");
            } else {
                return days + (days == 1 ? " day" : " days");
            }
        } catch (ParseException e) {
            Log.e("AgeCalculation", "Error parsing date: " + e.getMessage());
            return "Not available";
        }
    }

    private static class CircleTransform implements Transformation {
        @Override
        public Bitmap transform(Bitmap source) {
            if (source == null || source.isRecycled()) {
                return null;
            }

            int size = Math.min(source.getWidth(), source.getHeight());
            int x = (source.getWidth() - size) / 2;
            int y = (source.getHeight() - size) / 2;

            Bitmap squaredBitmap = Bitmap.createBitmap(source, x, y, size, size);
            if (squaredBitmap != source) {
                source.recycle();
            }

            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            Paint paint = new Paint();
            paint.setShader(new BitmapShader(squaredBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            paint.setAntiAlias(true);
            float r = size / 2f;
            canvas.drawCircle(r, r, r, paint);
            squaredBitmap.recycle();
            return bitmap;
        }

        @Override
        public String key() {
            return "circle";
        }
    }
}
