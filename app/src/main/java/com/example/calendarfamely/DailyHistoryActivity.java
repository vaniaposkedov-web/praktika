package com.example.calendarfamely;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DailyHistoryActivity extends AppCompatActivity {

    private static final String TAG = "DailyHistoryActivity";
    private String childId;
    private FirebaseFirestore db;

    private TextView tvTodayDate;
    private TextView tvTodayProgressText;
    private ProgressBar pbTodayProgress;
    private ImageView ivExpandToday;
    private RecyclerView rvTodayTasks;

    // Контейнеры для анимации
    private LinearLayout llMainContentContainer;
    private LinearLayout llTodayHeaderClickable;
    private LinearLayout llTodayExpandableContent;

    private boolean isTodayExpanded = false;

    private RecyclerView rvHistoryList;
    private TextView tvEmptyHistory;
    private ProgressBar progressBarLoading;

    private String plannerId;
    // Формат базы данных
    private final SimpleDateFormat dbDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    // Новый формат отображения "1 сентября"
    private final SimpleDateFormat displayFormat = new SimpleDateFormat("d MMMM", new Locale("ru"));

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daily_history);

        childId = getIntent().getStringExtra("CHILD_ID");
        db = FirebaseFirestore.getInstance();

        initViews();
        loadPlannerAndTasks();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());

        // View Binding (Manual)
        tvTodayDate = findViewById(R.id.tv_today_date);
        tvTodayProgressText = findViewById(R.id.tv_today_progress_text);
        pbTodayProgress = findViewById(R.id.pb_today_progress);
        ivExpandToday = findViewById(R.id.iv_expand_today);
        rvTodayTasks = findViewById(R.id.rv_today_tasks);

        // Containers
        llMainContentContainer = findViewById(R.id.ll_main_content_container); // Главный контейнер внутри ScrollView
        llTodayHeaderClickable = findViewById(R.id.ll_today_header_clickable);
        llTodayExpandableContent = findViewById(R.id.ll_today_expandable_content);

        rvHistoryList = findViewById(R.id.rv_history_list);
        tvEmptyHistory = findViewById(R.id.tv_empty_history);
        progressBarLoading = findViewById(R.id.progress_bar_loading);

        // Устанавливаем дату сегодня
        tvTodayDate.setText(displayFormat.format(new Date()));

        // Логика клика
        llTodayHeaderClickable.setOnClickListener(v -> toggleTodayExpansion());

        // Настройка списков
        rvTodayTasks.setLayoutManager(new LinearLayoutManager(this));
        rvHistoryList.setLayoutManager(new LinearLayoutManager(this));

        // Важно: отключаем nested scroll, так как они внутри NestedScrollView
        rvTodayTasks.setNestedScrollingEnabled(false);
        rvHistoryList.setNestedScrollingEnabled(false);
    }

    private void toggleTodayExpansion() {
        isTodayExpanded = !isTodayExpanded;

        // ФИКС АНИМАЦИИ:
        // Применяем Transition к ГЛАВНОМУ контейнеру, который держит карточку и список истории.
        // Это заставит нижние элементы (Историю) плавно ехать вверх/вниз.
        AutoTransition transition = new AutoTransition();
        transition.setDuration(300); // Чуть медленнее для плавности
        TransitionManager.beginDelayedTransition(llMainContentContainer, transition);

        llTodayExpandableContent.setVisibility(isTodayExpanded ? View.VISIBLE : View.GONE);
        ivExpandToday.setRotation(isTodayExpanded ? 180f : 0f);
    }

    private void loadPlannerAndTasks() {
        if (childId == null) return;
        progressBarLoading.setVisibility(View.VISIBLE);

        db.collection("daily_planners")
                .whereEqualTo("user_id", childId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        plannerId = querySnapshot.getDocuments().get(0).getId();
                        loadTasks();
                    } else {
                        progressBarLoading.setVisibility(View.GONE);
                        tvEmptyHistory.setText("Ежедневник еще не создан");
                        tvEmptyHistory.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    progressBarLoading.setVisibility(View.GONE);
                    Toast.makeText(this, "Ошибка загрузки ежедневника", Toast.LENGTH_SHORT).show();
                });
    }

    private void loadTasks() {
        db.collection("daily_tasks")
                .whereEqualTo("planner_id", db.document("daily_planners/" + plannerId))
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    progressBarLoading.setVisibility(View.GONE);
                    processTasks(querySnapshot);
                })
                .addOnFailureListener(e -> {
                    progressBarLoading.setVisibility(View.GONE);
                    Toast.makeText(this, "Ошибка загрузки задач", Toast.LENGTH_SHORT).show();
                });
    }

    private void processTasks(com.google.firebase.firestore.QuerySnapshot snapshot) {
        String todayDbStr = dbDateFormat.format(new Date());
        List<DayStat> historyList = new ArrayList<>();
        List<DailyTaskItem> todayTasks = new ArrayList<>();

        int todayCompleted = 0;
        int todayTotal = 0;

        for (QueryDocumentSnapshot doc : snapshot) {
            String date = doc.getString("date");
            List<Map<String, Object>> tasks = (List<Map<String, Object>>) doc.get("tasks");

            if (tasks == null || tasks.isEmpty()) continue;

            int completed = 0;
            int total = tasks.size();

            // Создаем список задач для сортировки
            List<DailyTaskItem> tempList = new ArrayList<>();
            for (Map<String, Object> taskMap : tasks) {
                boolean isDone = taskMap.containsKey("completed") && (Boolean) taskMap.get("completed");
                String title = (String) taskMap.get("title");
                if (isDone) completed++;
                tempList.add(new DailyTaskItem(title, isDone));
            }

            if (date != null && date.equals(todayDbStr)) {
                todayCompleted = completed;
                todayTotal = total;
                todayTasks.addAll(tempList);
            } else {
                historyList.add(new DayStat(date, completed, total));
            }
        }

        // Обновляем UI "Сегодня"
        pbTodayProgress.setMax(todayTotal);
        pbTodayProgress.setProgress(todayCompleted);
        tvTodayProgressText.setText(todayCompleted + "/" + todayTotal + " Выполнено");

        // Сортируем задачи сегодня: невыполненные сверху
        Collections.sort(todayTasks, (t1, t2) -> Boolean.compare(t1.isCompleted, t2.isCompleted));

        SimpleTaskAdapter taskAdapter = new SimpleTaskAdapter(todayTasks);
        rvTodayTasks.setAdapter(taskAdapter);

        // Обновляем UI Истории
        Collections.sort(historyList, (o1, o2) -> o2.date.compareTo(o1.date)); // Сортировка по дате (строковая работает для yyyy-MM-dd)

        if (historyList.isEmpty()) {
            tvEmptyHistory.setVisibility(View.VISIBLE);
            rvHistoryList.setVisibility(View.GONE);
        } else {
            tvEmptyHistory.setVisibility(View.GONE);
            rvHistoryList.setVisibility(View.VISIBLE);
            DailyHistoryAdapter historyAdapter = new DailyHistoryAdapter(historyList);
            rvHistoryList.setAdapter(historyAdapter);
        }
    }

    // --- Модели данных ---

    private static class DayStat {
        String date;
        int completed;
        int total;
        public DayStat(String date, int completed, int total) {
            this.date = date;
            this.completed = completed;
            this.total = total;
        }
    }

    private static class DailyTaskItem {
        String title;
        boolean isCompleted;
        public DailyTaskItem(String title, boolean isCompleted) {
            this.title = title;
            this.isCompleted = isCompleted;
        }
    }

    // --- Адаптеры ---

    // Адаптер для списка задач "Сегодня"
    private static class SimpleTaskAdapter extends RecyclerView.Adapter<SimpleTaskAdapter.TaskHolder> {
        List<DailyTaskItem> tasks;
        public SimpleTaskAdapter(List<DailyTaskItem> tasks) { this.tasks = tasks; }

        @NonNull @Override public TaskHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            // Используем новый красивый лейаут
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_daily_task, parent, false);
            return new TaskHolder(v);
        }
        @Override public void onBindViewHolder(@NonNull TaskHolder holder, int position) {
            DailyTaskItem item = tasks.get(position);
            holder.tvTitle.setText(item.title);

            if (item.isCompleted) {
                holder.ivStatus.setImageResource(R.drawable.ic_check_circle);
                holder.ivStatus.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.tab_color_daily));
                holder.tvTitle.setAlpha(0.5f); // Делаем выполненные тусклее
            } else {
                // Кружочек (outline) если не выполнено. Можно использовать другой drawable или tint
                holder.ivStatus.setImageResource(R.drawable.ic_check_circle);
                holder.ivStatus.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.grey_icon_tint));
                holder.tvTitle.setAlpha(1.0f);
            }
        }
        @Override public int getItemCount() { return tasks.size(); }

        static class TaskHolder extends RecyclerView.ViewHolder {
            TextView tvTitle;
            ImageView ivStatus;
            public TaskHolder(View v) {
                super(v);
                tvTitle = v.findViewById(R.id.tv_task_title);
                ivStatus = v.findViewById(R.id.iv_task_status);
            }
        }
    }

    // Адаптер для Истории
    private class DailyHistoryAdapter extends RecyclerView.Adapter<DailyHistoryAdapter.HistoryHolder> {
        List<DayStat> stats;

        public DailyHistoryAdapter(List<DayStat> stats) { this.stats = stats; }

        @NonNull @Override public HistoryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_daily_history_day, parent, false);
            return new HistoryHolder(v);
        }

        @Override public void onBindViewHolder(@NonNull HistoryHolder holder, int position) {
            DayStat stat = stats.get(position);

            // Форматирование даты
            try {
                Date d = dbDateFormat.parse(stat.date);
                if (d != null) {
                    holder.tvDate.setText(displayFormat.format(d));
                } else {
                    holder.tvDate.setText(stat.date);
                }
            } catch (ParseException e) {
                holder.tvDate.setText(stat.date);
            }

            holder.tvStats.setText(stat.completed + " из " + stat.total + " выполнено");
            holder.progressBar.setMax(stat.total);
            holder.progressBar.setProgress(stat.completed);

            // Расчет процента для бейджика
            int percent = (stat.total > 0) ? (int)((stat.completed / (float)stat.total) * 100) : 0;
            holder.tvPercent.setText(percent + "%");
        }

        @Override public int getItemCount() { return stats.size(); }

        class HistoryHolder extends RecyclerView.ViewHolder {
            TextView tvDate, tvStats, tvPercent;
            ProgressBar progressBar;
            public HistoryHolder(View v) {
                super(v);
                tvDate = v.findViewById(R.id.tv_history_date);
                tvStats = v.findViewById(R.id.tv_history_stats);
                tvPercent = v.findViewById(R.id.tv_percent);
                progressBar = v.findViewById(R.id.pb_history_progress);
            }
        }
    }
}