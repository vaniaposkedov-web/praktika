package com.example.calendarfamely.wishmap;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class AddSubGoalFragment extends Fragment {

    private static class SubGoal {
        String date, text;
        SubGoal(String date, String text) { this.date = date; this.text = text; }
    }

    private View calendarCard;
    private WishCheckpointCalendarView checkpointCalendarView;
    private MaterialCardView checkpointInputCard;
    private TextInputEditText etCheckpointInput;
    private ScrollView panelScrollView;
    private LinearLayout subGoalsContainer;
    private LinearLayout actionButtonsContainer;
    private TextView tvExpiredMessage;
    private ImageButton btnDeleteMode, btnSaveNewSubGoals;

    // Кнопки для переключения календаря
    private ImageButton btnPrevMonth, btnNextMonth;

    private String lastSelectedCheckpointDate;
    private String mainGoalDateString;
    private Date mainGoalDateObj;

    private boolean isInDeleteMode = false;
    private boolean isAnimating = false;
    private boolean isGoalExpired = false;

    private final Map<String, SubGoal> confirmedSubGoals = new HashMap<>();
    private final Map<String, View> dateKeyToViewMap = new HashMap<>();
    private SharedViewModel sharedViewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_sub_goal, container, false);

        calendarCard = view.findViewById(R.id.calendar_card);
        checkpointCalendarView = view.findViewById(R.id.checkpointCalendarView);
        checkpointInputCard = view.findViewById(R.id.checkpointInputCard);
        etCheckpointInput = view.findViewById(R.id.etCheckpointInput);
        panelScrollView = view.findViewById(R.id.panel_scroll_view);
        subGoalsContainer = view.findViewById(R.id.sub_goals_container);
        actionButtonsContainer = view.findViewById(R.id.action_buttons_container);
        tvExpiredMessage = view.findViewById(R.id.tv_expired_message);
        btnDeleteMode = view.findViewById(R.id.btnDeleteMode);
        btnSaveNewSubGoals = view.findViewById(R.id.btnSaveNewSubGoals);

        // Инициализация кнопок
        btnPrevMonth = view.findViewById(R.id.btn_prev_month);
        btnNextMonth = view.findViewById(R.id.btn_next_month);

        // Скрываем календарь для будущей анимации
        if (calendarCard != null) calendarCard.setAlpha(0f);

        btnSaveNewSubGoals.setOnClickListener(v -> saveNewSubGoals());
        btnDeleteMode.setOnClickListener(v -> toggleDeleteMode());

        view.findViewById(R.id.btn_back).setOnClickListener(v -> getParentFragmentManager().popBackStack());

        ImageButton btnConfirm = view.findViewById(R.id.btnConfirmCheckpoint);
        if (btnConfirm != null) btnConfirm.setOnClickListener(v -> handleConfirmAction());

        // Привязываем кнопки к календарю
        btnPrevMonth.setOnClickListener(v -> checkpointCalendarView.changeMonth(-1));
        btnNextMonth.setOnClickListener(v -> checkpointCalendarView.changeMonth(1));

        setupCalendarListener();
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
        loadExistingData();
    }

    private void loadExistingData() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("wish_family").document(currentUser.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (isAdded() && documentSnapshot.exists()) {
                        mainGoalDateString = documentSnapshot.getString("mainGoalDate");

                        if (mainGoalDateString != null) {
                            checkpointCalendarView.setStarOnDate(mainGoalDateString);
                            mainGoalDateObj = parseDateObject(mainGoalDateString);
                            checkIfGoalExpired();
                        }

                        List<Map<String, Object>> subGoalsList = (List<Map<String, Object>>) documentSnapshot.get("subGoals");
                        if (subGoalsList != null) {
                            Set<String> confirmedDates = new HashSet<>();
                            for (Map<String, Object> subGoalData : subGoalsList) {
                                String date = (String) subGoalData.get("date");
                                String text = (String) subGoalData.get("text");
                                if (date != null && text != null) {
                                    confirmedDates.add(date);
                                    confirmedSubGoals.put(date, new SubGoal(date, text));
                                    addCheckpointDisplayCard(text, date, false);
                                }
                            }
                            checkpointCalendarView.setConfirmedDates(confirmedDates);
                        }

                        updateUIState();
                        // Запуск каскадной анимации после загрузки данных
                        runCascadeAnimation();
                    }
                })
                .addOnFailureListener(e -> {
                    if(isAdded()) {
                        Toast.makeText(getContext(), "Ошибка загрузки данных", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void runCascadeAnimation() {
        List<View> viewsToAnimate = new ArrayList<>();

        if (calendarCard != null) viewsToAnimate.add(calendarCard);

        for (int i = 0; i < subGoalsContainer.getChildCount(); i++) {
            viewsToAnimate.add(subGoalsContainer.getChildAt(i));
        }

        if (tvExpiredMessage.getVisibility() == View.VISIBLE) {
            tvExpiredMessage.setAlpha(0f);
            viewsToAnimate.add(tvExpiredMessage);
        }

        if (actionButtonsContainer.getVisibility() == View.VISIBLE) {
            actionButtonsContainer.setAlpha(0f);
            viewsToAnimate.add(actionButtonsContainer);
        }

        long delay = 0;
        for (View view : viewsToAnimate) {
            view.setAlpha(0f);
            view.setTranslationY(100f);

            view.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(delay)
                    .setDuration(400)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();

            delay += 50;
        }
    }

    private void checkIfGoalExpired() {
        if (mainGoalDateObj == null) return;
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        Calendar goalDate = Calendar.getInstance();
        goalDate.setTime(mainGoalDateObj);
        if (today.after(goalDate)) {
            isGoalExpired = true;
        }
    }

    private void updateUIState() {
        if (isGoalExpired) {
            actionButtonsContainer.setVisibility(View.GONE);
            tvExpiredMessage.setVisibility(View.VISIBLE);
        } else {
            if (!confirmedSubGoals.isEmpty()) {
                actionButtonsContainer.setVisibility(View.VISIBLE);
            }
            tvExpiredMessage.setVisibility(View.GONE);
        }
    }

    private void setupCalendarListener() {
        checkpointCalendarView.setOnCheckpointSelectedListener((dateKey, isSelected) -> {
            if (isGoalExpired) {
                checkpointCalendarView.forceSetStarState(dateKey, !isSelected);
                return;
            }
            if (isAnimating) {
                checkpointCalendarView.forceSetStarState(dateKey, !isSelected);
                return;
            }
            if (mainGoalDateObj != null) {
                Date selectedDate = parseDateObject(dateKey);
                if (selectedDate != null && selectedDate.after(mainGoalDateObj)) {
                    Toast.makeText(getContext(), "Нельзя ставить подцель после даты главной цели!", Toast.LENGTH_SHORT).show();
                    checkpointCalendarView.forceSetStarState(dateKey, false);
                    return;
                }
            }
            boolean isInputPanelVisible = checkpointInputCard.getVisibility() == View.VISIBLE;
            if (confirmedSubGoals.containsKey(dateKey)) {
                Toast.makeText(getContext(), "На этот день уже есть подцель", Toast.LENGTH_SHORT).show();
                checkpointCalendarView.forceSetStarState(dateKey, true);
                return;
            }
            if (isInputPanelVisible && !dateKey.equals(lastSelectedCheckpointDate)) {
                Toast.makeText(getContext(), "Сначала закончите редактирование текущей точки", Toast.LENGTH_SHORT).show();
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

    private Date parseDateObject(String dateStr) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        try {
            return sdf.parse(dateStr);
        } catch (ParseException e) {
            return null;
        }
    }

    private void handleConfirmAction() {
        String subGoalText = etCheckpointInput.getText().toString().trim();
        if (subGoalText.isEmpty()) {
            Toast.makeText(getContext(), "Пожалуйста, введите подцель", Toast.LENGTH_SHORT).show();
            return;
        }
        confirmedSubGoals.put(lastSelectedCheckpointDate, new SubGoal(lastSelectedCheckpointDate, subGoalText));
        addCheckpointDisplayCard(subGoalText, lastSelectedCheckpointDate, true);
        hideCheckpointInputPanel();
    }

    private void addCheckpointDisplayCard(String subGoalText, String dateKey, boolean animateImmediately) {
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

        if (!animateImmediately) {
            displayCardView.setAlpha(0f);
        } else {
            displayCardView.setAlpha(1f);
            displayCardView.startAnimation(AnimationUtils.loadAnimation(getContext(), R.anim.slide_in_left));
        }

        subGoalsContainer.addView(displayCardView);

        if (!isGoalExpired && actionButtonsContainer.getVisibility() == View.GONE && !confirmedSubGoals.isEmpty()) {
            actionButtonsContainer.setVisibility(View.VISIBLE);
            if (animateImmediately) {
                btnDeleteMode.startAnimation(AnimationUtils.loadAnimation(getContext(), R.anim.slide_in_left));
                btnSaveNewSubGoals.startAnimation(AnimationUtils.loadAnimation(getContext(), R.anim.slide_in_right));
            }
        }
    }

    private void toggleDeleteMode() {
        if (isGoalExpired) return;

        isInDeleteMode = !isInDeleteMode;
        if (isInDeleteMode) {
            Animation shake = AnimationUtils.loadAnimation(getContext(), R.anim.shake);
            int redColor = ContextCompat.getColor(getContext(), R.color.text_error);
            for (View view : dateKeyToViewMap.values()) {
                ((MaterialCardView) view).setCardBackgroundColor(redColor);
                view.startAnimation(shake);
            }
        } else {
            exitDeleteMode();
        }
    }

    private void exitDeleteMode() {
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

    private void animateAndDeleteSubGoal(final String dateKey) {
        if (dateKey == null || isAnimating) return;
        final View viewToRemove = dateKeyToViewMap.get(dateKey);
        if (viewToRemove == null) return;

        exitDeleteMode();
        isAnimating = true;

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
                }
                isAnimating = false;
            }
        });
        animator.start();
    }

    private void showCheckpointInputPanel() {
        if (isGoalExpired) return;

        if (actionButtonsContainer.getVisibility() == View.VISIBLE) {
            actionButtonsContainer.setVisibility(View.GONE);
        }
        if (checkpointInputCard.getVisibility() == View.GONE) {
            Animation slideIn = AnimationUtils.loadAnimation(getContext(), R.anim.slide_in_left);
            checkpointInputCard.startAnimation(slideIn);
            checkpointInputCard.setVisibility(View.VISIBLE);
            panelScrollView.post(() -> panelScrollView.fullScroll(View.FOCUS_DOWN));
        }
        etCheckpointInput.setText("");
        etCheckpointInput.requestFocus();
    }

    private void hideCheckpointInputPanel() {
        if (checkpointInputCard.getVisibility() == View.VISIBLE) {
            if (!isGoalExpired && !confirmedSubGoals.isEmpty()) {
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

    private void saveNewSubGoals() {
        if (isGoalExpired) return;

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        if (confirmedSubGoals.isEmpty()) {
            Toast.makeText(getContext(), "Добавьте или оставьте хотя бы одну подцель", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Map<String, Object>> subGoalsListToSave = new ArrayList<>();
        for (SubGoal subGoal : confirmedSubGoals.values()) {
            Map<String, Object> subGoalData = new HashMap<>();
            subGoalData.put("date", subGoal.date);
            subGoalData.put("text", subGoal.text);
            subGoalData.put("completed", false);
            subGoalsListToSave.add(subGoalData);
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("wish_family").document(currentUser.getUid())
                .update("subGoals", subGoalsListToSave)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Подцели успешно обновлены!", Toast.LENGTH_SHORT).show();
                    sharedViewModel.subGoalsAddedEvent.setValue(true);
                    if (getParentFragmentManager() != null) {
                        getParentFragmentManager().popBackStack();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Ошибка сохранения: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e("AddSubGoalFragment", "Error updating subgoals", e);
                });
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