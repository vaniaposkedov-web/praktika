package com.example.calendarfamely.wishmap;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarfamely.MainActivity;
import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class ViewWishMapFragment extends Fragment {

    // Ссылки на элементы UI для анимации
    private View cardGoalInfo;
    private View cardProgress;
    private TextView tvSubgoalsLabel;

    private TextView wishGoalText;
    private ImageView starLeft;
    private ImageView starRight;
    private ImageButton btnExitSettings;
    private GridLayout starsStandGrid;
    private LinearLayout subGoalsListContainer;
    private FloatingActionButton fabMenuTrigger;
    private LinearLayout slidingMenuPanel;
    private ImageButton btnPanelDeleteMap, btnPanelDeleteSubgoal, btnPanelAddSubgoal;
    private ConstraintLayout normalLayout;

    private ConstraintLayout celebrationLayout;
    private ImageView ivCelebrationStarAnimating;
    private ImageView ivCelebrationCenterGlow;
    private MaterialCardView cardStarRestingPlace;
    private ImageView ivCelebrationStarResting;
    private ImageView ivCelebrationGlow;
    private TextView tvCelebrationTitle;
    private TextView tvCelebrationSubtitle;
    private RecyclerView rvCelebrationSubgoals;
    private ImageButton ivCelebrationExit;
    private LinearLayout llCelebrationNewGoal;

    private boolean isMenuOpen = false;
    private boolean isAnimating = false;
    private boolean isInDeleteMode = false;
    private SharedViewModel sharedViewModel;
    private boolean isMainGoalCompleted = false;
    private List<Map<String, Object>> loadedSubGoalsList;
    private String loadedMainGoalText = "Ваша цель";
    private String currentWishMapId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_view_wish_map, container, false);

        if (getArguments() != null) {
            currentWishMapId = getArguments().getString("wish_map_id");
        }

        normalLayout = view.findViewById(R.id.normal_layout);
        wishGoalText = view.findViewById(R.id.wish_goal_text);
        starLeft = view.findViewById(R.id.star_left);
        starRight = view.findViewById(R.id.star_right);
        btnExitSettings = view.findViewById(R.id.btn_exit_settings);
        starsStandGrid = view.findViewById(R.id.stars_stand_grid);
        subGoalsListContainer = view.findViewById(R.id.sub_goals_list_container);
        fabMenuTrigger = view.findViewById(R.id.fab_menu_trigger);
        slidingMenuPanel = view.findViewById(R.id.sliding_menu_panel);
        btnPanelDeleteMap = view.findViewById(R.id.btn_panel_delete_map);
        btnPanelDeleteSubgoal = view.findViewById(R.id.btn_panel_delete_subgoal);
        btnPanelAddSubgoal = view.findViewById(R.id.btn_panel_add_subgoal);

        // Инициализация элементов для анимации
        cardGoalInfo = view.findViewById(R.id.card_goal_info);
        cardProgress = view.findViewById(R.id.card_progress);
        tvSubgoalsLabel = view.findViewById(R.id.tv_subgoals_label);

        // --- ИСПРАВЛЕНИЕ: Скрываем статические элементы сразу же, чтобы не было мерцания ---
        if (cardGoalInfo != null) cardGoalInfo.setAlpha(0f);
        if (cardProgress != null) cardProgress.setAlpha(0f);
        if (tvSubgoalsLabel != null) tvSubgoalsLabel.setAlpha(0f);

        celebrationLayout = view.findViewById(R.id.celebration_layout);
        ivCelebrationStarAnimating = view.findViewById(R.id.iv_celebration_star_animating);
        ivCelebrationCenterGlow = view.findViewById(R.id.iv_celebration_center_glow);
        cardStarRestingPlace = view.findViewById(R.id.card_star_resting_place);
        ivCelebrationStarResting = view.findViewById(R.id.iv_celebration_star_resting);
        ivCelebrationGlow = view.findViewById(R.id.iv_celebration_glow);
        tvCelebrationTitle = view.findViewById(R.id.tv_celebration_title);
        tvCelebrationSubtitle = view.findViewById(R.id.tv_celebration_subtitle);
        rvCelebrationSubgoals = view.findViewById(R.id.rv_celebration_subgoals);
        ivCelebrationExit = view.findViewById(R.id.iv_celebration_exit);
        llCelebrationNewGoal = view.findViewById(R.id.ll_celebration_new_goal);

        loadWishData();
        setupClickListeners();

        // Меню
        slidingMenuPanel.setVisibility(View.INVISIBLE);
        slidingMenuPanel.setScaleX(0f);
        slidingMenuPanel.setAlpha(0f);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
    }

    private void setupClickListeners() {
        btnExitSettings.setOnClickListener(v -> popBack());

        fabMenuTrigger.setOnClickListener(v -> {
            if (isAnimating) return;
            if (isMenuOpen) closeMenu();
            else openMenu();
        });

        btnPanelDeleteMap.setOnClickListener(v -> showDeleteConfirmationDialog());
        btnPanelDeleteSubgoal.setOnClickListener(v -> toggleDeleteMode());

        btnPanelAddSubgoal.setOnClickListener(v -> {
            if (isMenuOpen) closeMenu();
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new AddSubGoalFragment())
                    .addToBackStack(null)
                    .commit();
        });

        ivCelebrationExit.setOnClickListener(v -> goToDailyFragment());
        llCelebrationNewGoal.setOnClickListener(v -> goToWishList());
    }

    private void openMenu() {
        isAnimating = true;
        fabMenuTrigger.animate().rotationBy(360f).setDuration(500).start();
        slidingMenuPanel.setVisibility(View.VISIBLE);
        slidingMenuPanel.post(() -> {
            slidingMenuPanel.setPivotX(slidingMenuPanel.getWidth());
            slidingMenuPanel.setPivotY(slidingMenuPanel.getHeight() / 2f);
            slidingMenuPanel.setScaleX(0f);
            slidingMenuPanel.setAlpha(0f);
            slidingMenuPanel.setTranslationX(200f);
            slidingMenuPanel.animate()
                    .scaleX(1f)
                    .alpha(1f)
                    .translationX(0f)
                    .setInterpolator(new OvershootInterpolator(1.0f))
                    .setDuration(450)
                    .withEndAction(() -> {
                        isAnimating = false;
                        isMenuOpen = true;
                    })
                    .start();
        });
    }

    private void closeMenu() {
        isAnimating = true;
        fabMenuTrigger.animate().rotationBy(-360f).setDuration(500).start();
        slidingMenuPanel.animate()
                .scaleX(0f)
                .alpha(0f)
                .translationX(200f)
                .setDuration(350)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    isAnimating = false;
                    isMenuOpen = false;
                    slidingMenuPanel.setVisibility(View.INVISIBLE);
                    slidingMenuPanel.setTranslationX(0f);
                })
                .start();
    }

    private void toggleDeleteMode() {
        isInDeleteMode = !isInDeleteMode;
        if (isMenuOpen) closeMenu();
        updateSubGoalViewsForDeleteMode();
    }

    private void updateSubGoalViewsForDeleteMode() {
        if (getContext() == null) return;
        Animation shake = AnimationUtils.loadAnimation(getContext(), R.anim.shake);
        int redColor = ContextCompat.getColor(getContext(), R.color.text_error);
        int originalColor = ContextCompat.getColor(getContext(), R.color.tab_color_daily);

        for (int i = 0; i < subGoalsListContainer.getChildCount(); i++) {
            View child = subGoalsListContainer.getChildAt(i);
            if (child instanceof MaterialCardView) {
                MaterialCardView card = (MaterialCardView) child;
                if (isInDeleteMode) {
                    card.setCardBackgroundColor(redColor);
                    card.startAnimation(shake);
                } else {
                    card.setCardBackgroundColor(originalColor);
                    card.clearAnimation();
                }
            }
        }
    }

    private void showDeleteConfirmationDialog() {
        if (getContext() == null) return;
        new AlertDialog.Builder(getContext())
                .setTitle("Удаление Карты Желаний")
                .setMessage("Вы уверены, что хотите удалить эту карту желаний?")
                .setPositiveButton("Удалить", (dialog, which) -> deleteWishMapFromFirebase())
                .setNegativeButton("Отмена", null)
                .setIcon(R.drawable.ic_trash_can)
                .show();
    }

    private void deleteWishMapFromFirebase() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null || currentWishMapId == null) {
            Toast.makeText(getContext(), "Ошибка: данные не найдены.", Toast.LENGTH_SHORT).show();
            return;
        }

        sharedViewModel.isLoading.setValue(true);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("wish_family")
                .document(currentUser.getUid())
                .collection("wish_maps")
                .document(currentWishMapId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Карта желаний удалена.", Toast.LENGTH_SHORT).show();
                    sharedViewModel.wishMapDeletedEvent.setValue(true);
                    sharedViewModel.isLoading.setValue(false);
                    popBack();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Не удалось удалить карту желаний.", Toast.LENGTH_SHORT).show();
                    Log.e("ViewWishMapFragment", "Ошибка удаления карты желаний", e);
                    sharedViewModel.isLoading.setValue(false);
                });
    }

    private void popBack() {
        if (getActivity() != null) {
            getParentFragmentManager().popBackStack();
        }
    }

    private void goToDailyFragment() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).switchToDailyTab();
        }
    }

    private void goToWishList() {
        if (getParentFragmentManager().getBackStackEntryCount() > 0) {
            getParentFragmentManager().popBackStack();
        }
    }

    private void loadWishData() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null || currentWishMapId == null) {
            if(isAdded()) wishGoalText.setText("Ошибка данных.");
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("wish_family")
                .document(currentUser.getUid())
                .collection("wish_maps")
                .document(currentWishMapId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (isAdded() && documentSnapshot.exists()) {
                        loadedMainGoalText = documentSnapshot.getString("mainGoalText");
                        if (loadedMainGoalText == null) loadedMainGoalText = "Не указана";
                        wishGoalText.setText(loadedMainGoalText);

                        isMainGoalCompleted = Boolean.TRUE.equals(documentSnapshot.getBoolean("isCompleted"));
                        if (!isMainGoalCompleted) isMainGoalCompleted = Boolean.TRUE.equals(documentSnapshot.getBoolean("mainGoalCompleted"));

                        loadedSubGoalsList = (List<Map<String, Object>>) documentSnapshot.get("subGoals");
                        if (loadedSubGoalsList == null) loadedSubGoalsList = Collections.emptyList();

                        dispatchLayout(isMainGoalCompleted);

                    } else if (isAdded()) {
                        wishGoalText.setText("Карта желаний не найдена.");
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Log.e("ViewWishMapFragment", "Ошибка загрузки цели: ", e);
                        Toast.makeText(getContext(), "Ошибка загрузки карты желаний.", Toast.LENGTH_SHORT).show();
                        wishGoalText.setText("Ошибка.");
                    }
                });
    }

    private void dispatchLayout(boolean isMainGoalCompleted) {
        if (isMainGoalCompleted) {
            normalLayout.setVisibility(View.GONE);
            celebrationLayout.setVisibility(View.VISIBLE);
            CelebrationSubGoalAdapter adapter = new CelebrationSubGoalAdapter(loadedSubGoalsList);
            rvCelebrationSubgoals.setAdapter(adapter);
            tvCelebrationTitle.setText("Цель - " + loadedMainGoalText + ", Выполнена");
            runCelebrationAnimation();
        } else {
            normalLayout.setVisibility(View.VISIBLE);
            celebrationLayout.setVisibility(View.GONE);
            populateNormalLayout(loadedSubGoalsList);
        }
    }

    private void populateNormalLayout(List<Map<String, Object>> subGoals) {
        if (getContext() == null) return;

        startStarAnimation();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        try {
            subGoals.sort((o1, o2) -> {
                try {
                    String d1 = (String) o1.get("date");
                    String d2 = (String) o2.get("date");
                    if (d1 == null) return -1;
                    if (d2 == null) return 1;
                    return Objects.requireNonNull(sdf.parse(d1)).compareTo(sdf.parse(d2));
                } catch (ParseException e) {
                    return 0;
                }
            });
        } catch (Exception e) { e.printStackTrace(); }

        starsStandGrid.removeAllViews();
        subGoalsListContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(getContext());
        int grayColor = ContextCompat.getColor(getContext(), R.color.text_dark_gray);

        for (Map<String, Object> subGoal : subGoals) {
            ImageView starView = new ImageView(getContext());
            boolean isCompleted = subGoal.containsKey("completed") && (Boolean) subGoal.get("completed");

            starView.setImageResource(R.drawable.ic_star_small);
            if (isCompleted) starView.clearColorFilter();
            else starView.setColorFilter(grayColor, PorterDuff.Mode.SRC_IN);

            int starSize = (int) (40 * getResources().getDisplayMetrics().density);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0; params.height = starSize;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(8, 8, 8, 8);
            starView.setLayoutParams(params);
            starsStandGrid.addView(starView);

            String dateKey = (String) subGoal.get("date");
            View listItemView = inflater.inflate(R.layout.sub_goal_list_item, subGoalsListContainer, false);
            listItemView.setTag(dateKey);

            // --- ИСПРАВЛЕНИЕ: Скрываем элементы списка при создании ---
            listItemView.setAlpha(0f);

            TextView itemDate = listItemView.findViewById(R.id.item_sub_goal_date);
            TextView itemText = listItemView.findViewById(R.id.item_sub_goal_text);
            itemDate.setText(formatDateForList(dateKey));
            itemText.setText((String) subGoal.get("text"));
            listItemView.setOnClickListener(v -> {
                if (isInDeleteMode) {
                    String tag = (String) v.getTag();
                    if (tag != null) deleteSubGoal(tag);
                }
            });
            subGoalsListContainer.addView(listItemView);
        }

        ImageView mainStarView = new ImageView(getContext());
        mainStarView.setImageResource(R.drawable.ic_star);
        if (isMainGoalCompleted) mainStarView.clearColorFilter();
        else mainStarView.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);

        int mainStarSize = (int) (50 * getResources().getDisplayMetrics().density);
        GridLayout.LayoutParams mainParams = new GridLayout.LayoutParams();
        mainParams.width = 0; mainParams.height = mainStarSize;
        mainParams.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        mainParams.setMargins(8, 8, 8, 8);
        mainStarView.setLayoutParams(mainParams);
        starsStandGrid.addView(mainStarView);

        if (isInDeleteMode) updateSubGoalViewsForDeleteMode();

        // ЗАПУСК КАСКАДНОЙ АНИМАЦИИ
        runCascadeAnimation();
    }

    // --- ОБНОВЛЕННЫЙ МЕТОД: Анимация появления элементов ---
    private void runCascadeAnimation() {
        // Собираем все элементы
        List<View> viewsToAnimate = new ArrayList<>();

        if (cardGoalInfo != null) viewsToAnimate.add(cardGoalInfo);
        if (cardProgress != null) viewsToAnimate.add(cardProgress);
        if (tvSubgoalsLabel != null) viewsToAnimate.add(tvSubgoalsLabel);

        for (int i = 0; i < subGoalsListContainer.getChildCount(); i++) {
            viewsToAnimate.add(subGoalsListContainer.getChildAt(i));
        }

        long delay = 0;
        for (View view : viewsToAnimate) {
            // Убеждаемся, что View готово к анимации (на случай если что-то сбилось)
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

    private void deleteSubGoal(String dateKey) {
        if (currentWishMapId == null) return;
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference docRef = db.collection("wish_family")
                .document(FirebaseAuth.getInstance().getUid())
                .collection("wish_maps")
                .document(currentWishMapId);

        docRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                List<Map<String, Object>> subGoals = (List<Map<String, Object>>) documentSnapshot.get("subGoals");
                if (subGoals == null) return;
                Map<String, Object> goalToRemove = null;
                for (Map<String, Object> goal : subGoals) {
                    if (dateKey.equals(goal.get("date"))) {
                        goalToRemove = goal;
                        break;
                    }
                }
                if (goalToRemove != null) {
                    docRef.update("subGoals", FieldValue.arrayRemove(goalToRemove))
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(getContext(), "Подцель удалена", Toast.LENGTH_SHORT).show();
                                loadWishData();
                            });
                }
            }
        });
    }

    private void runCelebrationAnimation() {
        if (getContext() == null || isAnimating) return;
        isAnimating = true;
        cardStarRestingPlace.post(() -> {
            ivCelebrationStarAnimating.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(300).setStartDelay(200).setInterpolator(new DecelerateInterpolator()).setListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animation) {
                    runCenterGlowAnimation();
                    float targetX = cardStarRestingPlace.getX() + (cardStarRestingPlace.getWidth() / 2f) - (ivCelebrationStarAnimating.getWidth() / 2f);
                    float targetY = cardStarRestingPlace.getY() + (cardStarRestingPlace.getHeight() / 2f) - (ivCelebrationStarAnimating.getHeight() / 2f);
                    ivCelebrationStarAnimating.animate().x(targetX).y(targetY).scaleX(120f / 200f).scaleY(120f / 200f).setDuration(500).setStartDelay(1000).setInterpolator(new AccelerateDecelerateInterpolator()).setListener(new AnimatorListenerAdapter() {
                        @Override public void onAnimationEnd(Animator animation) {
                            ivCelebrationStarAnimating.setVisibility(View.GONE);
                            cardStarRestingPlace.setVisibility(View.VISIBLE);
                            ivCelebrationStarResting.setVisibility(View.VISIBLE);
                            runRestingGlowAnimation();
                            tvCelebrationTitle.animate().alpha(1f).setDuration(800).setStartDelay(300).start();
                            tvCelebrationSubtitle.animate().alpha(1f).setDuration(800).setStartDelay(500).start();
                            rvCelebrationSubgoals.animate().alpha(1f).setDuration(800).setStartDelay(800).start();
                            ivCelebrationExit.animate().alpha(1f).setDuration(800).setStartDelay(1000).start();
                            llCelebrationNewGoal.animate().alpha(1f).setDuration(800).setStartDelay(1000).setListener(new AnimatorListenerAdapter() {
                                @Override public void onAnimationEnd(Animator animation) { isAnimating = false; }
                            }).start();
                        }
                    }).start();
                }
            }).start();
        });
    }

    private void runCenterGlowAnimation() {
        ivCelebrationCenterGlow.setAlpha(0.8f);
        ivCelebrationCenterGlow.setScaleX(0.5f);
        ivCelebrationCenterGlow.setScaleY(0.5f);
        ivCelebrationCenterGlow.animate().alpha(0f).scaleX(1.5f).scaleY(1.5f).setDuration(400).setInterpolator(new DecelerateInterpolator()).setListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                ivCelebrationCenterGlow.setAlpha(0.6f);
                ivCelebrationCenterGlow.setScaleX(0.5f);
                ivCelebrationCenterGlow.setScaleY(0.5f);
                ivCelebrationCenterGlow.animate().alpha(0f).scaleX(1.3f).scaleY(1.3f).setDuration(500).setInterpolator(new DecelerateInterpolator()).setListener(null).start();
            }
        }).start();
    }

    private void runRestingGlowAnimation() {
        ivCelebrationGlow.setAlpha(0.7f);
        ivCelebrationGlow.setScaleX(1.0f);
        ivCelebrationGlow.setScaleY(1.0f);
        ivCelebrationGlow.animate().scaleX(1.5f).scaleY(1.5f).alpha(0f).setDuration(800).setInterpolator(new DecelerateInterpolator()).start();
    }

    private String formatDateForList(String dateStr) {
        if (dateStr == null) return "";
        SimpleDateFormat fromUser = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat myFormat = new SimpleDateFormat("dd MMMM yyyy", new Locale("ru"));
        try {
            return myFormat.format(Objects.requireNonNull(fromUser.parse(dateStr)));
        } catch (ParseException e) {
            return dateStr;
        }
    }

    private void startStarAnimation() {
        if(getContext() != null && normalLayout.getVisibility() == View.VISIBLE) {
            Animation starAnimation = AnimationUtils.loadAnimation(getContext(), R.anim.star_jump_animation);
            starLeft.startAnimation(starAnimation);
            starRight.startAnimation(starAnimation);
        }
    }
}