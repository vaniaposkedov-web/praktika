package com.example.calendarfamely;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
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
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.DefaultValueFormatter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

public class MoodHistoryFragment extends Fragment {

    private static final String TAG = "MoodHistoryFragment";
    private static final String ARG_USER_ID = "arg_user_id";

    // View
    private ImageView ivBack;
    private Toolbar toolbar;
    private NestedScrollView contentScrollView;
    private TextView tvListPlaceholder;
    private ProgressBar progressBar;

    // Блок "Сегодня"
    private CardView cardMoodToday;
    private TextView tvMoodTodayTitle; // <-- Добавлено для смены заголовка
    private PieChart moodPieChartToday;
    private TextView tvMoodSummary;
    private MaterialButton btnMoodTodayDetails;
    private LinearLayout llMoodTodayEmpty;
    private LinearLayout llMoodChartContainer;
    private LinearLayout llMoodTodayLegend;
    private MaterialCardView cardSummaryBlock;

    // Блок "История"
    private TextView tvMoodHistoryTitle;
    private RecyclerView rvMoodHistoryDays;
    private TextView tvMoodHistoryEmpty;
    private MoodDayAdapter moodDayAdapter;

    // Data
    private FirebaseFirestore db;
    private String targetUserId;
    private ListenerRegistration moodListener;

    // ▼▼▼ Флаг режима просмотра ▼▼▼
    private boolean isParentView = false;
    private Random random = new Random();

    public static MoodHistoryFragment newInstance(String userId) {
        MoodHistoryFragment fragment = new MoodHistoryFragment();
        Bundle args = new Bundle();
        args.putString(ARG_USER_ID, userId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            targetUserId = getArguments().getString(ARG_USER_ID);
        }

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (targetUserId == null && currentUser != null) {
            targetUserId = currentUser.getUid();
        }

        // ▼▼▼ ОПРЕДЕЛЯЕМ РЕЖИМ (Я смотрю себя или Родитель смотрит ребенка) ▼▼▼
        if (currentUser != null && targetUserId != null) {
            isParentView = !targetUserId.equals(currentUser.getUid());
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        try {
            return inflater.inflate(R.layout.fragment_mood_history, container, false);
        } catch (Exception e) {
            Log.e(TAG, "Error inflating layout", e);
            return null;
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        try {
            db = FirebaseFirestore.getInstance();

            toolbar = view.findViewById(R.id.toolbar_mood_history);
            ivBack = view.findViewById(R.id.iv_history_back);
            contentScrollView = view.findViewById(R.id.content_scroll_view);
            tvListPlaceholder = view.findViewById(R.id.tv_list_placeholder);
            progressBar = view.findViewById(R.id.progress_bar_history);

            cardMoodToday = view.findViewById(R.id.card_mood_today);
            tvMoodTodayTitle = view.findViewById(R.id.tv_mood_today_title); // <-- Находим заголовок
            moodPieChartToday = view.findViewById(R.id.mood_pie_chart_today);
            tvMoodSummary = view.findViewById(R.id.tv_mood_summary);
            btnMoodTodayDetails = view.findViewById(R.id.btn_mood_today_details);
            llMoodTodayEmpty = view.findViewById(R.id.ll_mood_today_empty);
            llMoodChartContainer = view.findViewById(R.id.ll_mood_chart_container);
            llMoodTodayLegend = view.findViewById(R.id.ll_mood_today_legend);
            cardSummaryBlock = view.findViewById(R.id.card_summary_block);

            tvMoodHistoryTitle = view.findViewById(R.id.tv_mood_history_title);
            rvMoodHistoryDays = view.findViewById(R.id.rv_mood_history_days);
            tvMoodHistoryEmpty = view.findViewById(R.id.tv_mood_history_empty);

            if (rvMoodHistoryDays != null) {
                rvMoodHistoryDays.setLayoutManager(new LinearLayoutManager(getContext()));
                rvMoodHistoryDays.setNestedScrollingEnabled(false);
            }

            if (ivBack != null) {
                ivBack.setOnClickListener(v -> {
                    if (getParentFragmentManager() != null) getParentFragmentManager().popBackStack();
                });
            }

            // ▼▼▼ НАСТРОЙКА ЗАГОЛОВКОВ ДЛЯ РОДИТЕЛЯ ▼▼▼
            if (isParentView) {
                if (tvMoodTodayTitle != null) tvMoodTodayTitle.setText("Эмоции ребенка сегодня");
                TextView headerTitle = view.findViewById(R.id.tv_header_title_history);
                if (headerTitle != null) headerTitle.setText("Эмоции ребенка");
            }
            // ▲▲▲

            setupMoodSection();

        } catch (Exception e) {
            Log.e(TAG, "Error in onViewCreated", e);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (moodListener != null) moodListener.remove();
    }

    private void showPlaceholder(String message) {
        if (progressBar != null) progressBar.setVisibility(View.GONE);
        if (contentScrollView != null) contentScrollView.setVisibility(View.GONE);
        if (tvListPlaceholder != null) {
            tvListPlaceholder.setText(message);
            tvListPlaceholder.setVisibility(View.VISIBLE);
        }
    }

    private void setupPieChartStyle(PieChart chart) {
        if (chart == null) return;
        chart.setUsePercentValues(false);
        chart.getDescription().setEnabled(false);
        chart.setExtraOffsets(5, 5, 5, 5);
        chart.setDragDecelerationFrictionCoef(0.95f);
        chart.setDrawHoleEnabled(true);
        chart.setHoleColor(Color.TRANSPARENT);
        chart.setDrawCenterText(true);
        chart.setRotationEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setDrawEntryLabels(false);
        chart.animateY(1000, Easing.EaseInOutQuad);
    }

    private void setupMoodSection() {
        if (targetUserId == null) {
            showPlaceholder("Ошибка: пользователь не найден.");
            return;
        }

        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        if (contentScrollView != null) contentScrollView.setVisibility(View.GONE);
        setupPieChartStyle(moodPieChartToday);

        if (moodListener != null) moodListener.remove();

        moodListener = db.collection("users_family").document(targetUserId)
                .collection("emotions")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null || !isAdded() || getContext() == null) return;

                    try {
                        if (progressBar != null) progressBar.setVisibility(View.GONE);
                        if (contentScrollView != null) contentScrollView.setVisibility(View.VISIBLE);

                        List<DocumentSnapshot> allEmotions = snapshots.getDocuments();
                        List<DocumentSnapshot> todayEmotions = new ArrayList<>();
                        List<DocumentSnapshot> pastEmotions = new ArrayList<>();

                        Calendar todayStart = Calendar.getInstance();
                        todayStart.set(Calendar.HOUR_OF_DAY, 0);
                        todayStart.set(Calendar.MINUTE, 0);
                        todayStart.set(Calendar.SECOND, 0);
                        todayStart.set(Calendar.MILLISECOND, 0);
                        Date todayDate = todayStart.getTime();

                        for (DocumentSnapshot doc : allEmotions) {
                            Timestamp ts = doc.getTimestamp("timestamp");
                            if (ts != null && ts.toDate().after(todayDate)) {
                                todayEmotions.add(doc);
                            } else {
                                pastEmotions.add(doc);
                            }
                        }

                        processTodayMood(todayEmotions);
                        processHistoryMood(pastEmotions);

                    } catch (Exception ex) {
                        Log.e(TAG, "Processing error", ex);
                    }
                });
    }



    private void processTodayMood(List<DocumentSnapshot> todayEmotions) {
        if (!isAdded() || getContext() == null || cardMoodToday == null) return;

        if (todayEmotions.isEmpty()) {
            cardMoodToday.setVisibility(View.VISIBLE);
            llMoodTodayEmpty.setVisibility(View.VISIBLE);
            llMoodChartContainer.setVisibility(View.GONE);
            cardSummaryBlock.setVisibility(View.GONE);
            btnMoodTodayDetails.setVisibility(View.GONE);

            // ▼▼▼ ИСПРАВЛЕНИЕ: Поиск View и установка текста ▼▼▼
            TextView emptyText = llMoodTodayEmpty.findViewById(R.id.tv_mood_today_empty_text);
            if (emptyText != null) {
                if (isParentView) {
                    emptyText.setText("Данных о настроении ребенка пока нет.");
                } else {
                    emptyText.setText("Вы еще не отмечали настроение сегодня.");
                }
            }
            // ▲▲▲ КОНЕЦ ИСПРАВЛЕНИЯ ▲▲▲
            return;
        }

        cardMoodToday.setVisibility(View.VISIBLE);
        llMoodTodayEmpty.setVisibility(View.GONE);
        llMoodChartContainer.setVisibility(View.VISIBLE);
        cardSummaryBlock.setVisibility(View.VISIBLE);
        btnMoodTodayDetails.setVisibility(View.VISIBLE);

        Map<String, Long> emotionCounts = todayEmotions.stream()
                .map(doc -> doc.getString("emotion"))
                .filter(id -> id != null && !id.equals("unknown"))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        // Генерируем фразу (передаем isParentView)
        String summary = generateMoodSummary(emotionCounts, true);
        if (tvMoodSummary != null) tvMoodSummary.setText(summary);

        if (llMoodTodayLegend != null) llMoodTodayLegend.removeAllViews();

        long totalEmotions = 0;
        List<String> emotionOrder = List.of("radost", "neitral", "grust", "gnev", "strax");
        ArrayList<PieEntry> entries = new ArrayList<>();
        ArrayList<Integer> colors = new ArrayList<>();

        for (String emotionId : emotionOrder) {
            long count = emotionCounts.getOrDefault(emotionId, 0L);
            totalEmotions += count;
            if (count > 0) {
                entries.add(new PieEntry(count));
                colors.add(ContextCompat.getColor(getContext(), getColorResForEmotion(emotionId)));
                if (llMoodTodayLegend != null) {
                    addMoodLegendItem(llMoodTodayLegend, emotionId, count);
                }
            }
        }

        if (moodPieChartToday != null) {
            PieDataSet dataSet = new PieDataSet(entries, "");
            dataSet.setColors(colors);
            dataSet.setDrawIcons(false);
            dataSet.setDrawValues(false);
            PieData data = new PieData(dataSet);
            data.setValueFormatter(new DefaultValueFormatter(0));
            moodPieChartToday.setData(data);
            moodPieChartToday.setCenterText(String.valueOf(totalEmotions));
            moodPieChartToday.setCenterTextColor(Color.BLACK);
            moodPieChartToday.setCenterTextSize(16f);
            moodPieChartToday.invalidate();
            moodPieChartToday.animateY(1000, Easing.EaseInOutQuad);
        }

        btnMoodTodayDetails.setOnClickListener(v -> {
            if (getParentFragmentManager() != null) {
                DayMoodDetailsFragment.newInstance("Эмоции за сегодня", todayEmotions)
                        .show(getParentFragmentManager(), "DayMoodDetailsFragment");
            }
        });
    }
    // Копия метода добавления легенды (нужен внутри класса)
    private void addMoodLegendItem(LinearLayout container, String emotionId, long count) {
        if (getContext() == null) return;
        try {
            View legendView = LayoutInflater.from(getContext()).inflate(R.layout.item_mood_legend, container, false);
            ImageView ivIcon = legendView.findViewById(R.id.iv_legend_icon);
            TextView tvName = legendView.findViewById(R.id.tv_legend_name);
            TextView tvCount = legendView.findViewById(R.id.tv_legend_count);

            // Используем простой ресурс или Glide
            int resId = getIconResId(emotionId); // Простой метод для иконок
            if (resId != 0) ivIcon.setImageResource(resId);

            tvName.setText(getEmotionName(emotionId));
            tvCount.setText("x" + count);
            container.addView(legendView);
        } catch (Exception e) { Log.e(TAG, "Legend error", e); }
    }

    // Простой метод получения ресурса иконки (чтобы не зависеть от Storage в легенде, если иконки есть локально)
    // Если локальных нет, используйте Glide как раньше. Здесь для примера Glide.
    private int getIconResId(String emotionId) {
        // Заглушка. Лучше использовать Glide как в прошлом коде, если иконки в Storage.
        // Но для скорости UI лучше иметь локальные ресурсы.
        // Вернем 0 и используем Glide в processTodayMood если нужно, или оставим как было.
        return 0;
    }

    private void processHistoryMood(List<DocumentSnapshot> pastEmotions) {
        if (!isAdded() || tvMoodHistoryTitle == null || rvMoodHistoryDays == null) return;

        if (pastEmotions.isEmpty()) {
            tvMoodHistoryTitle.setVisibility(View.VISIBLE);
            rvMoodHistoryDays.setVisibility(View.GONE);
            tvMoodHistoryEmpty.setVisibility(View.VISIBLE);
            return;
        }

        tvMoodHistoryTitle.setVisibility(View.VISIBLE);
        rvMoodHistoryDays.setVisibility(View.VISIBLE);
        tvMoodHistoryEmpty.setVisibility(View.GONE);

        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                Map<LocalDate, List<DocumentSnapshot>> groupedByDay = pastEmotions.stream()
                        .collect(Collectors.groupingBy(
                                doc -> {
                                    Timestamp ts = doc.getTimestamp("timestamp");
                                    if (ts == null) return LocalDate.now();
                                    return ts.toDate().toInstant()
                                            .atZone(ZoneId.systemDefault())
                                            .toLocalDate();
                                },
                                () -> new TreeMap<>(Collections.reverseOrder()),
                                Collectors.toList()
                        ));

                List<Map.Entry<Date, List<DocumentSnapshot>>> dayEntries = new ArrayList<>();
                for (Map.Entry<LocalDate, List<DocumentSnapshot>> entry : groupedByDay.entrySet()) {
                    Date date = Date.from(entry.getKey().atStartOfDay(ZoneId.systemDefault()).toInstant());
                    dayEntries.add(Map.entry(date, entry.getValue()));
                }

                // ▼▼▼ ИСПРАВЛЕНИЕ: Добавлен третий параметр isParentView ▼▼▼
                moodDayAdapter = new MoodDayAdapter(dayEntries, getParentFragmentManager(), isParentView);
                // ▲▲▲ КОНЕЦ ИСПРАВЛЕНИЯ ▲▲▲

                rvMoodHistoryDays.setAdapter(moodDayAdapter);

            } else {
                showPlaceholder("Требуется Android 8.0+");
            }
        } catch (Exception e) {
            Log.e(TAG, "History error", e);
        }
    }
    // ▼▼▼ УМНАЯ ГЕНЕРАЦИЯ ФРАЗ (Для блока 'Сегодня') ▼▼▼
    private String generateMoodSummary(Map<String, Long> counts, boolean isToday) {
        if (counts == null || counts.isEmpty()) return "Нет данных.";

        String mostFrequent = getMostFrequentEmotion(counts);
        long joy = counts.getOrDefault("radost", 0L);
        long sad = counts.getOrDefault("grust", 0L);
        long anger = counts.getOrDefault("gnev", 0L);
        long fear = counts.getOrDefault("strax", 0L);

        // Смешанные
        if (joy > 0 && (sad > 0 || anger > 0 || fear > 0)) {
            if (isParentView) return "Настроение ребенка менялось. Были и радость, и сложные моменты.";
            else return "День был полон взлетов и падений. Смешанные чувства.";
        }

        // Доминирующие
        switch (mostFrequent) {
            case "radost":
                if (isParentView) return isToday ? "Ребенок сегодня счастлив! Отличный день." : "У ребенка был радостный день.";
                else return isToday ? "Отлично! Сегодня вы в прекрасном настроении." : "Похоже, это был очень счастливый день.";

            case "grust":
                if (isParentView) return isToday ? "Ваш ребенок грустит. Поговорите с ним и поддержите." : "В этот день ребенок был расстроен.";
                else return isToday ? "Вам сегодня немного грустно. Попробуйте отвлечься." : "Вы были не в лучшем настроении.";

            case "gnev":
                if (isParentView) return isToday ? "Ребенок чем-то рассержен или напряжен. Стоит обсудить." : "День выдался напряженным для ребенка.";
                else return isToday ? "День выдался напряженным. Не забудьте расслабиться." : "Что-то вас сильно раздражало.";

            case "strax":
                if (isParentView) return isToday ? "Ваш ребенок чем-то озадачен или напуган, поговорите с ним!" : "Ребенок чувствовал беспокойство.";
                else return isToday ? "Вы чувствуете беспокойство. Все будет хорошо!" : "Что-то вас тревожило в этот день.";

            case "neitral":
            default:
                if (isParentView) return "День ребенка проходит спокойно и ровно.";
                else return "Ваш день проходит спокойно.";
        }
    }

    private String getMostFrequentEmotion(Map<String, Long> counts) {
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("neitral");
    }

    private int getColorResForEmotion(String emotionId) {
        if (getContext() == null) return android.R.color.darker_gray;
        if (emotionId == null) emotionId = "neitral";
        switch (emotionId) {
            case "radost": return R.color.emotion_radost_color;
            case "grust": return R.color.emotion_grust_color;
            case "gnev": return R.color.emotion_gnev_color;
            case "strax": return R.color.emotion_strax_color;
            default: return R.color.emotion_neitral_color;
        }
    }

    private String getEmotionName(String id) {
        if (id == null) return "Нейтраль";
        switch (id) {
            case "radost": return "Радость";
            case "grust": return "Грусть";
            case "gnev": return "Гнев";
            case "strax": return "Страх";
            default: return "Нейтраль";
        }
    }
}