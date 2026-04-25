package com.example.calendarfamely.wishmap;

import android.content.Intent; // Импорт Intent
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarfamely.R;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class WishDetailBottomSheetFragment extends BottomSheetDialogFragment {

    private static final String ARG_CHILD_ID = "child_id";
    private String childId;

    private TextView tvMainGoalTitle;
    private TextView tvMainGoalDate;
    private TextView tvProgressPercent;
    private ProgressBar pbTotalProgress;
    private RecyclerView rvTimeline;

    // Поле для кнопки истории
    private TextView btnHistoryLink;

    public static WishDetailBottomSheetFragment newInstance(String childId) {
        WishDetailBottomSheetFragment fragment = new WishDetailBottomSheetFragment();
        Bundle args = new Bundle();
        args.putString(ARG_CHILD_ID, childId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_wish_detail_sheet, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getArguments() != null) {
            childId = getArguments().getString(ARG_CHILD_ID);
        }

        initViews(view);
        loadData();
    }

    private void initViews(View view) {
        tvMainGoalTitle = view.findViewById(R.id.tv_main_goal_title);
        tvMainGoalDate = view.findViewById(R.id.tv_main_goal_date);
        tvProgressPercent = view.findViewById(R.id.tv_progress_percent);
        pbTotalProgress = view.findViewById(R.id.pb_total_progress);
        rvTimeline = view.findViewById(R.id.rv_timeline);
        rvTimeline.setLayoutManager(new LinearLayoutManager(getContext()));

        // Находим и настраиваем кнопку истории
        btnHistoryLink = view.findViewById(R.id.btn_history_link);
        btnHistoryLink.setOnClickListener(v -> {
            if (getContext() != null) {
                // Запуск Activity с историей архива
                Intent intent = new Intent(getContext(), WishHistoryActivity.class);
                startActivity(intent);
            }
        });
    }

    private void loadData() {
        if (childId == null) return;

        FirebaseFirestore.getInstance().collection("wish_family").document(childId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (!documentSnapshot.exists()) {
                        tvMainGoalTitle.setText("Цели еще не поставлены");
                        return;
                    }

                    // 1. Главная цель
                    String mainGoal = documentSnapshot.getString("mainGoalText");
                    String mainDate = documentSnapshot.getString("mainGoalDate");
                    tvMainGoalTitle.setText(mainGoal != null ? mainGoal : "Нет цели");
                    tvMainGoalDate.setText(mainDate != null ? "Срок до: " + mainDate : "");

                    // 2. Подцели
                    List<Map<String, Object>> subGoalsRaw = (List<Map<String, Object>>) documentSnapshot.get("subGoals");
                    List<WishTimelineAdapter.TimelineItem> timelineItems = new ArrayList<>();

                    int total = 0;
                    int completed = 0;

                    if (subGoalsRaw != null) {
                        total = subGoalsRaw.size();
                        for (Map<String, Object> map : subGoalsRaw) {
                            String text = (String) map.get("text");
                            String date = (String) map.get("date");
                            boolean isDone = map.containsKey("completed") && (Boolean) map.get("completed");

                            if (isDone) completed++;
                            timelineItems.add(new WishTimelineAdapter.TimelineItem(date, text, isDone));
                        }
                    }

                    // Сортируем по дате
                    Collections.sort(timelineItems, (o1, o2) -> o1.date.compareTo(o2.date));

                    // 3. Прогресс
                    int progress = (total > 0) ? (int)((completed / (float)total) * 100) : 0;
                    pbTotalProgress.setProgress(progress);
                    tvProgressPercent.setText(progress + "%");

                    // 4. Установка адаптера
                    WishTimelineAdapter adapter = new WishTimelineAdapter(getContext(), timelineItems);
                    rvTimeline.setAdapter(adapter);
                })
                .addOnFailureListener(e -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Ошибка загрузки", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}