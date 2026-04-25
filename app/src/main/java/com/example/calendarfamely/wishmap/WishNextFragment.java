package com.example.calendarfamely.wishmap;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.example.calendarfamely.UserActivityLogger;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class WishNextFragment extends Fragment {

    private static class SubGoal {
        String date, text;
        SubGoal(String date, String text) { this.date = date; this.text = text; }
    }

    private TextView wishTextView;
    private WishCheckpointCalendarView checkpointCalendarView;
    private MaterialCardView checkpointInputCard;
    private TextInputEditText etCheckpointInput;
    private LinearLayout subGoalsContainer;
    private LinearLayout actionButtonsContainer;
    private ScrollView panelScrollView;
    private ImageButton btnDeleteMode, btnCreateWishMap;
    private ImageButton btnSave;
    private ProgressBar progressBar;

    // Новые кнопки переключения месяца
    private ImageButton btnPrevMonth, btnNextMonth;

    private String mainGoalText;
    private String mainGoalDate;
    private String lastSelectedCheckpointDate;
    private boolean isInputPanelVisible = false;
    private boolean isInDeleteMode = false;
    private boolean isAnimating = false;

    private final Map<String, SubGoal> confirmedSubGoals = new HashMap<>();
    private final Map<String, View> dateKeyToViewMap = new HashMap<>();

    private SharedViewModel sharedViewModel;
    private Handler handler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_wish_next, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        setupInitialData();
        initializeViews(view);
        setupClickListeners();
        setupCalendarListener();
    }

    private void initializeViews(View view) {
        wishTextView = view.findViewById(R.id.wishTextView);
        checkpointCalendarView = view.findViewById(R.id.checkpointCalendarView);
        checkpointInputCard = view.findViewById(R.id.checkpointInputCard);
        etCheckpointInput = view.findViewById(R.id.etCheckpointInput);
        subGoalsContainer = view.findViewById(R.id.sub_goals_container);
        actionButtonsContainer = view.findViewById(R.id.action_buttons_container);
        panelScrollView = view.findViewById(R.id.main_scroll_view);
        btnDeleteMode = view.findViewById(R.id.btnDeleteMode);
        btnCreateWishMap = view.findViewById(R.id.btnCreateWishMap);
        btnSave = btnCreateWishMap;
        progressBar = view.findViewById(R.id.progressBar);

        // Инициализация кнопок переключения месяца
        btnPrevMonth = view.findViewById(R.id.btn_prev_month);
        btnNextMonth = view.findViewById(R.id.btn_next_month);
    }

    private void setupInitialData() {
        Bundle bundle = getArguments();
        if (bundle != null) {
            mainGoalText = bundle.getString("goal_text");
            mainGoalDate = bundle.getString("selected_date");
        }
    }

    private void setupClickListeners() {
        wishTextView.setText("Ваше желание: " + mainGoalText);
        checkpointCalendarView.setStarOnDate(mainGoalDate);

        ImageButton backButton = getView().findViewById(R.id.backButton);
        if (backButton != null) {
            backButton.setOnClickListener(v -> getParentFragmentManager().popBackStack());
        }

        ImageButton btnConfirm = getView().findViewById(R.id.btnConfirmCheckpoint);
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> handleConfirmAction());
        }

        // Логика переключения месяцев
        btnPrevMonth.setOnClickListener(v -> checkpointCalendarView.changeMonth(-1));
        btnNextMonth.setOnClickListener(v -> checkpointCalendarView.changeMonth(1));

        btnDeleteMode.setOnClickListener(v -> toggleDeleteMode());
        btnCreateWishMap.setOnClickListener(v -> saveWishMapToFirestore());

        etCheckpointInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                handleConfirmAction();
                InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                }
                return true;
            }
            return false;
        });
    }

    private void setupCalendarListener() {
        checkpointCalendarView.setOnCheckpointSelectedListener((dateKey, isSelected) -> {
            if (confirmedSubGoals.containsKey(dateKey)) {
                checkpointCalendarView.forceSetStarState(dateKey, true);
                return;
            }
            if (isInputPanelVisible && !dateKey.equals(lastSelectedCheckpointDate)) {
                Toast.makeText(getContext(), "Сначала заполните текущую подцель", Toast.LENGTH_SHORT).show();
                checkpointCalendarView.forceSetStarState(dateKey, !isSelected);
                return;
            }
            if (isSelected) {
                lastSelectedCheckpointDate = dateKey;
                showCheckpointInputPanel();
            } else {
                hideCheckpointInputPanel();
            }
        });
    }

    private void handleConfirmAction() {
        String subGoalText = etCheckpointInput.getText().toString().trim();
        if (subGoalText.isEmpty()) {
            Toast.makeText(getContext(), "Введите текст подцели", Toast.LENGTH_SHORT).show();
            return;
        }
        if (getActivity() != null) {
            InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && etCheckpointInput != null) {
                imm.hideSoftInputFromWindow(etCheckpointInput.getWindowToken(), 0);
            }
        }
        confirmedSubGoals.put(lastSelectedCheckpointDate, new SubGoal(lastSelectedCheckpointDate, subGoalText));
        addCheckpointDisplayCardWithAnimation(subGoalText, lastSelectedCheckpointDate);
        hideCheckpointInputPanel();
    }

    private void saveWishMapToFirestore() {
        if (mainGoalText == null || mainGoalDate == null || confirmedSubGoals.isEmpty()) {
            Toast.makeText(getContext(), "Добавьте хотя бы одну подцель!", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSave.setEnabled(false);
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(getContext(), "Ошибка авторизации", Toast.LENGTH_SHORT).show();
            if (progressBar != null) progressBar.setVisibility(View.GONE);
            btnSave.setEnabled(true);
            return;
        }

        performSaveNewGoal(currentUser.getUid());
    }

    private void performSaveNewGoal(String userId) {
        Map<String, Object> wishMapData = new HashMap<>();
        wishMapData.put("mainGoalText", mainGoalText);
        wishMapData.put("mainGoalDate", mainGoalDate);
        wishMapData.put("mainGoalCompleted", false);
        wishMapData.put("isActive", true);
        wishMapData.put("createdAt", FieldValue.serverTimestamp());

        List<Map<String, Object>> subGoalsList = new ArrayList<>();
        for (SubGoal sg : confirmedSubGoals.values()) {
            Map<String, Object> sgMap = new HashMap<>();
            sgMap.put("date", sg.date);
            sgMap.put("text", sg.text);
            sgMap.put("completed", false);
            subGoalsList.add(sgMap);
        }
        wishMapData.put("subGoals", subGoalsList);

        FirebaseFirestore.getInstance()
                .collection("wish_family")
                .document(userId)
                .collection("wish_maps")
                .add(wishMapData)
                .addOnSuccessListener(documentReference -> {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Цель создана!", Toast.LENGTH_SHORT).show();
                        UserActivityLogger.logActivity(userId, UserActivityLogger.LOG_TYPE_WISH, "Новая цель: " + mainGoalText);

                        if (getParentFragmentManager() != null) {
                            // --- ВАЖНОЕ ИСПРАВЛЕНИЕ: ОЧИСТКА СТЕКА ---
                            // Удаляем всю историю создания (WishMapFragment и WishNextFragment)
                            getParentFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);

                            // Открываем "Мои цели" как новую страницу в стеке
                            getParentFragmentManager().beginTransaction()
                                    .replace(R.id.fragment_container, new WishListFragment())
                                    .addToBackStack(null) // Добавляем, чтобы кнопка Назад работала корректно
                                    .commit();
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        if (progressBar != null) progressBar.setVisibility(View.GONE);
                        btnSave.setEnabled(true);
                        Toast.makeText(getContext(), "Ошибка сохранения: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void addCheckpointDisplayCardWithAnimation(String subGoalText, String dateKey) {
        addDisplayCard(subGoalText, dateKey, true);
        if (actionButtonsContainer.getVisibility() == View.GONE) {
            actionButtonsContainer.setVisibility(View.VISIBLE);
            if (getContext() != null) {
                btnDeleteMode.startAnimation(AnimationUtils.loadAnimation(getContext(), R.anim.slide_in_left));
                btnCreateWishMap.startAnimation(AnimationUtils.loadAnimation(getContext(), R.anim.slide_in_right));
            }
        }
    }

    private void addDisplayCard(String subGoalText, String dateKey, boolean withAnimation) {
        if (getContext() == null) return;
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View displayCardView = inflater.inflate(R.layout.checkpoint_display_item, subGoalsContainer, false);
        displayCardView.setTag(dateKey);
        dateKeyToViewMap.put(dateKey, displayCardView);

        TextView tvDate = displayCardView.findViewById(R.id.tvDisplayDate);
        TextView tvSubGoal = displayCardView.findViewById(R.id.tvDisplaySubGoal);
        tvSubGoal.setText(subGoalText);
        tvDate.setText(formatDate(dateKey));

        displayCardView.setOnClickListener(v -> {
            if (isInDeleteMode) {
                animateAndDeleteSubGoal((String) v.getTag());
            }
        });

        subGoalsContainer.addView(displayCardView);
        if (withAnimation && getContext() != null) {
            displayCardView.startAnimation(AnimationUtils.loadAnimation(getContext(), R.anim.slide_in_left));
        }
    }

    private void showCheckpointInputPanel() {
        if (!isInputPanelVisible) {
            isInputPanelVisible = true;
            if (actionButtonsContainer.getVisibility() == View.VISIBLE) {
                actionButtonsContainer.setVisibility(View.GONE);
            }
            Animation slideIn = AnimationUtils.loadAnimation(getContext(), R.anim.slide_in_left);
            checkpointInputCard.startAnimation(slideIn);
            checkpointInputCard.setVisibility(View.VISIBLE);
            panelScrollView.post(() -> panelScrollView.fullScroll(View.FOCUS_DOWN));
        }
        etCheckpointInput.setText("");
        etCheckpointInput.requestFocus();
    }

    private void hideCheckpointInputPanel() {
        if (isInputPanelVisible) {
            isInputPanelVisible = false;
            if (!confirmedSubGoals.isEmpty()) {
                actionButtonsContainer.setVisibility(View.VISIBLE);
            }
            Animation slideOut = AnimationUtils.loadAnimation(getContext(), R.anim.slide_out_left);
            slideOut.setAnimationListener(new Animation.AnimationListener() {
                @Override public void onAnimationStart(Animation animation) {}
                @Override public void onAnimationEnd(Animation animation) { checkpointInputCard.setVisibility(View.GONE); }
                @Override public void onAnimationRepeat(Animation animation) {}
            });
            checkpointInputCard.startAnimation(slideOut);
            lastSelectedCheckpointDate = null;
        }
    }

    private void toggleDeleteMode() {
        isInDeleteMode = !isInDeleteMode;
        if (isInDeleteMode) {
            Animation shake = AnimationUtils.loadAnimation(getContext(), R.anim.shake);
            int redColor = ContextCompat.getColor(getContext(), R.color.text_error);
            for (View view : dateKeyToViewMap.values()) {
                ((MaterialCardView) view).setCardBackgroundColor(redColor);
                view.startAnimation(shake);
            }
        } else {
            resetSubGoalsAppearance();
            rebuildAndSortSubGoalList();
        }
    }

    private void resetSubGoalsAppearance() {
        isInDeleteMode = false;
        if (getContext() == null) return;
        int originalColor = ContextCompat.getColor(getContext(), R.color.tab_color_daily);
        for (View view : dateKeyToViewMap.values()) {
            if (view instanceof MaterialCardView) {
                view.clearAnimation();
                ((MaterialCardView) view).setCardBackgroundColor(originalColor);
            }
        }
    }

    private void rebuildAndSortSubGoalList() {
        List<Map.Entry<String, SubGoal>> sortedSubGoals = new ArrayList<>(confirmedSubGoals.entrySet());
        Collections.sort(sortedSubGoals, Map.Entry.comparingByKey());
        subGoalsContainer.removeAllViews();
        dateKeyToViewMap.clear();
        for (Map.Entry<String, SubGoal> entry : sortedSubGoals) {
            addDisplayCard(entry.getValue().text, entry.getKey(), false);
        }
    }

    private void animateAndDeleteSubGoal(final String dateKey) {
        if (dateKey == null || isAnimating) return;
        final View viewToRemove = dateKeyToViewMap.get(dateKey);
        if (viewToRemove == null) return;

        isAnimating = true;
        viewToRemove.clearAnimation();

        ValueAnimator animator = ValueAnimator.ofInt(viewToRemove.getHeight(), 0);
        animator.setDuration(300);
        animator.addUpdateListener(animation -> {
            ViewGroup.LayoutParams params = viewToRemove.getLayoutParams();
            params.height = (int) animation.getAnimatedValue();
            viewToRemove.setLayoutParams(params);
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                subGoalsContainer.removeView(viewToRemove);
                dateKeyToViewMap.remove(dateKey);
                confirmedSubGoals.remove(dateKey);
                checkpointCalendarView.forceSetStarState(dateKey, false);

                if (confirmedSubGoals.isEmpty()) {
                    actionButtonsContainer.setVisibility(View.GONE);
                    isAnimating = false;
                    resetSubGoalsAppearance();
                    rebuildAndSortSubGoalList();
                } else {
                    handler.postDelayed(() -> {
                        isAnimating = false;
                        resetSubGoalsAppearance();
                        rebuildAndSortSubGoalList();
                    }, 50);
                }
            }
        });
        animator.start();
    }

    private String formatDate(String dateStr) {
        SimpleDateFormat fromUser = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat myFormat = new SimpleDateFormat("dd MMMM yyyy", new Locale("ru"));
        try {
            Date date = fromUser.parse(dateStr);
            return myFormat.format(Objects.requireNonNull(date));
        } catch (ParseException e) {
            return dateStr;
        }
    }
}