package com.example.calendarfamely;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.calendarfamely.wishmap.WishDetailBottomSheetFragment;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ParentalControlActivity extends AppCompatActivity {

    private static final String TAG = "ParentalControlActivity";

    // --- Views ---
    private ImageView ivExit;

    private MaterialButton btnCalendarHistory;
    private MaterialButton btnShowEmotions;
    private MaterialButton btnDailyStats;
    private MaterialButton btnWishHistory;

    private AutoCompleteTextView actvChildSelector;
    private LinearLayout llControlsContainer;
    private ProgressBar progressBar;

    // --- Firebase & Data ---
    private FirebaseFirestore db;
    private String familyId;
    private String selectedChildId;
    private final List<FamilyMemberAdapter.FamilyMember> childrenList = new ArrayList<>();
    private final List<String> childrenNames = new ArrayList<>();
    private ArrayAdapter<String> dropdownAdapter;


    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_parental_control);

        db = FirebaseFirestore.getInstance();

        if (getIntent() != null && getIntent().hasExtra("FAMILY_ID")) {
            familyId = getIntent().getStringExtra("FAMILY_ID");
        } else {
            Log.e(TAG, "КРИТИЧЕСКАЯ ОШИБКА: ParentalControlActivity запущен без FAMILY_ID.");
            Toast.makeText(this, "Ошибка: ID семьи не найден", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        initViews();
        setupListeners();
        loadChildrenFromFamily();
    }

    private void initViews() {
        ivExit = findViewById(R.id.iv_exit);
        btnCalendarHistory = findViewById(R.id.btn_check_calendar_history);
        btnShowEmotions = findViewById(R.id.btn_show_child_emotions);
        btnDailyStats = findViewById(R.id.btn_check_daily_stats);
        btnWishHistory = findViewById(R.id.btn_check_wish_history);

        actvChildSelector = findViewById(R.id.actv_child_selector);
        llControlsContainer = findViewById(R.id.ll_controls_container);
        progressBar = findViewById(R.id.progress_bar_parental);

        llControlsContainer.setVisibility(View.GONE);
    }

    private void loadChildrenFromFamily() {
        progressBar.setVisibility(View.VISIBLE);

        db.collection("family_family").document(familyId).get()
                .addOnSuccessListener(familyDoc -> {
                    if (!familyDoc.exists()) {
                        showError("Ошибка: Документ семьи не найден.");
                        return;
                    }

                    List<Map<String, Object>> childrenRefs = (List<Map<String, Object>>) familyDoc.get("children");
                    if (childrenRefs == null || childrenRefs.isEmpty()) {
                        showError("В этой семье нет детей.");
                        return;
                    }

                    List<Task<DocumentSnapshot>> tasks = new ArrayList<>();
                    for (Map<String, Object> childRef : childrenRefs) {
                        String userId = (String) childRef.get("userId");
                        if (userId != null) {
                            tasks.add(db.collection("users_family").document(userId).get());
                        }
                    }

                    Tasks.whenAllSuccess(tasks).addOnSuccessListener(results -> {
                        childrenList.clear();
                        childrenNames.clear();

                        for (Object result : results) {
                            DocumentSnapshot userDoc = (DocumentSnapshot) result;
                            if (userDoc.exists()) {
                                FamilyMemberAdapter.FamilyMember member = new FamilyMemberAdapter.FamilyMember(
                                        userDoc.getId(),
                                        userDoc.getString("username"),
                                        userDoc.getString("photoUrl"),
                                        "child",
                                        null
                                );
                                childrenList.add(member);
                                childrenNames.add(member.getName());
                            }
                        }

                        setupDropdownAdapter();
                        progressBar.setVisibility(View.GONE);

                    }).addOnFailureListener(e -> showError("Ошибка загрузки профилей детей."));

                })
                .addOnFailureListener(e -> showError("Ошибка загрузки семьи."));
    }

    private void setupDropdownAdapter() {
        if (isFinishing() || isDestroyed()) return;

        dropdownAdapter = new ArrayAdapter<>(this, R.layout.item_child_dropdown, childrenNames);
        actvChildSelector.setAdapter(dropdownAdapter);

        actvChildSelector.setOnItemClickListener((parent, view, position, id) -> {
            FamilyMemberAdapter.FamilyMember selectedMember = childrenList.get(position);
            selectedChildId = selectedMember.getUid();
            llControlsContainer.setVisibility(View.VISIBLE);
        });
    }

    private void setupListeners() {
        ivExit.setOnClickListener(v -> finish());

        // История Календаря
        btnCalendarHistory.setOnClickListener(v -> {
            if (selectedChildId == null) return;
            HistoryBottomSheetFragment bottomSheet = HistoryBottomSheetFragment.newInstance(
                    "История календаря",
                    selectedChildId,
                    UserActivityLogger.LOG_TYPE_CALENDAR
            );
            bottomSheet.show(getSupportFragmentManager(), "HistoryBottomSheet");
        });

        // Эмоции
        btnShowEmotions.setOnClickListener(v -> {
            if (selectedChildId == null) {
                Toast.makeText(this, "Сначала выберите ребенка", Toast.LENGTH_SHORT).show();
                return;
            }
            MoodHistoryFragment fragment = MoodHistoryFragment.newInstance(selectedChildId);

            getSupportFragmentManager().beginTransaction()
                    .setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left, R.anim.slide_in_left, R.anim.slide_out_right)
                    .add(android.R.id.content, fragment)
                    .addToBackStack("MoodHistoryStack")
                    .commit();
        });

        // Ежедневник
        btnDailyStats.setOnClickListener(v -> {
            if (selectedChildId == null) {
                Toast.makeText(this, "Сначала выберите ребенка", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, DailyHistoryActivity.class);
            intent.putExtra("CHILD_ID", selectedChildId);
            startActivity(intent);
        });

        // Карта Желаний (С ПРОВЕРКОЙ И "ДОЗАПИСЬЮ")
// В ParentalControlActivity.java

// ...
        btnWishHistory.setOnClickListener(v -> {
            if (selectedChildId == null) {
                Toast.makeText(this, "Сначала выберите ребенка", Toast.LENGTH_SHORT).show();
                return;
            }

            // Открываем новый детальный просмотр
            WishDetailBottomSheetFragment detailSheet = WishDetailBottomSheetFragment.newInstance(selectedChildId);
            detailSheet.show(getSupportFragmentManager(), "WishDetailSheet");
        });
// ...);
    }

    // ▼▼▼ НОВЫЙ МЕТОД ДЛЯ ИСПРАВЛЕНИЯ ПУСТОЙ ИСТОРИИ ▼▼▼
    private void checkAndBackfillWishLog(String childId) {
        progressBar.setVisibility(View.VISIBLE);

        // 1. Проверяем, есть ли логи желаний
        db.collection("users_family").document(childId)
                .collection("activity_log")
                .whereEqualTo("logType", UserActivityLogger.LOG_TYPE_WISH)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        // 2. Логов нет. Проверяем, есть ли активная карта желаний
                        db.collection("wish_family").document(childId).get()
                                .addOnSuccessListener(doc -> {
                                    if (doc.exists() && doc.contains("mainGoalText")) {
                                        // 3. Карта есть! Создаем "искусственную" запись в истории
                                        String goalText = doc.getString("mainGoalText");
                                        UserActivityLogger.logActivity(
                                                childId,
                                                UserActivityLogger.LOG_TYPE_WISH,
                                                "Цель уже активна: " + goalText
                                        );
                                        // Небольшая задержка, чтобы Firestore успел записать
                                        new android.os.Handler().postDelayed(() -> {
                                            progressBar.setVisibility(View.GONE);
                                            openWishHistorySheet(childId);
                                        }, 500);
                                    } else {
                                        // Карты нет и логов нет - открываем пустую историю
                                        progressBar.setVisibility(View.GONE);
                                        openWishHistorySheet(childId);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    progressBar.setVisibility(View.GONE);
                                    openWishHistorySheet(childId);
                                });
                    } else {
                        // Логи уже есть, всё ок
                        progressBar.setVisibility(View.GONE);
                        openWishHistorySheet(childId);
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    openWishHistorySheet(childId);
                });
    }

    private void openWishHistorySheet(String childId) {
        HistoryBottomSheetFragment bottomSheet = HistoryBottomSheetFragment.newInstance(
                "История желаний",
                childId,
                UserActivityLogger.LOG_TYPE_WISH
        );
        bottomSheet.show(getSupportFragmentManager(), "WishHistoryBottomSheet");
    }
    // ▲▲▲

    private void showError(String message) {
        progressBar.setVisibility(View.GONE);
        llControlsContainer.setVisibility(View.GONE);
        actvChildSelector.setEnabled(false);
        actvChildSelector.setText(message);
    }
}