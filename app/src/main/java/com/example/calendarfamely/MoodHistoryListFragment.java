package com.example.calendarfamely; // Убедись, что пакет правильный

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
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
import com.example.calendarfamely.util.EmotionIconResolver;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Random; // <-- Добавлен импорт
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

public class MoodHistoryListFragment extends Fragment {

    private static final String TAG = "MoodHistoryListFragment";
    private static final String ARG_TYPE = "list_type";

    // View для всей вкладки
    private NestedScrollView contentScrollView;
    private TextView tvListPlaceholder;
    private ProgressBar progressBar;

    // View для блока "Сегодня"
    private CardView cardMoodToday;
    private PieChart moodPieChartToday;
    private TextView tvMoodSummary;
    private MaterialButton btnMoodTodayDetails;
    private LinearLayout llMoodTodayEmpty;
    private LinearLayout llMoodChartContainer;
    private LinearLayout llMoodTodayLegend;
    private MaterialCardView cardSummaryBlock;

    // View для блока "История"
    private TextView tvMoodHistoryTitle;
    private RecyclerView rvMoodHistoryDays;
    private TextView tvMoodHistoryEmpty;
    private MoodDayAdapter moodDayAdapter;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    private String listType;
    private ListenerRegistration moodListener;

    // ▼▼▼ НОВЫЙ РАНДОМАЙЗЕР ▼▼▼
    private Random random = new Random();

    public static MoodHistoryListFragment newInstance(String type) {
        MoodHistoryListFragment fragment = new MoodHistoryListFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TYPE, type);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (getArguments() != null) {
            listType = getArguments().getString(ARG_TYPE);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_mood_history_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Находим View
        contentScrollView = view.findViewById(R.id.content_scroll_view);
        tvListPlaceholder = view.findViewById(R.id.tv_list_placeholder);
        progressBar = view.findViewById(R.id.progress_bar_history);

        cardMoodToday = view.findViewById(R.id.card_mood_today);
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

        // Настраиваем RecyclerView
        rvMoodHistoryDays.setLayoutManager(new LinearLayoutManager(getContext()));
        rvMoodHistoryDays.setNestedScrollingEnabled(false);

        // Загружаем данные в зависимости от типа
        if ("EVENTS".equals(listType)) {
            setupMoodSection();
        } else if ("DAILY".equals(listType)) {
            showPlaceholder("Этот раздел в разработке.");
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Обязательно отключаем слушатель
        if (moodListener != null) {
            moodListener.remove();
        }
    }

    // Показывает заглушку (Пусто / Ошибка / В разработке)
    private void showPlaceholder(String message) {
        progressBar.setVisibility(View.GONE);
        contentScrollView.setVisibility(View.GONE);
        tvListPlaceholder.setText(message);
        tvListPlaceholder.setVisibility(View.VISIBLE);
    }

    /**
     * Инициализирует настройку PieChart (чистая)
     */
    private void setupPieChartStyle(PieChart chart) {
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

    /**
     * Главный метод, запускающий загрузку и отображение
     */
    private void setupMoodSection() {
        if (currentUser == null) {
            showPlaceholder("Ошибка: пользователь не найден.");
            return;
        }

        // Показываем загрузку
        progressBar.setVisibility(View.VISIBLE);
        contentScrollView.setVisibility(View.GONE);
        tvListPlaceholder.setVisibility(View.GONE);

        // Настраиваем стиль диаграммы
        setupPieChartStyle(moodPieChartToday);

        // Запускаем постоянное прослушивание ВСЕХ эмоций
        if (moodListener != null) moodListener.remove();

        moodListener = db.collection("users_family").document(currentUser.getUid())
                .collection("emotions")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null || !isAdded()) {
                        Log.w(TAG, "Ошибка прослушивания эмоций", e);
                        showPlaceholder("Не удалось загрузить историю.");
                        return;
                    }

                    progressBar.setVisibility(View.GONE);
                    contentScrollView.setVisibility(View.VISIBLE);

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
                });
    }

    /**
     * Обрабатывает блок "Эмоции сегодня"
     */
    private void processTodayMood(List<DocumentSnapshot> todayEmotions) {
        if (!isAdded() || getContext() == null) return;

        if (todayEmotions.isEmpty()) {
            cardMoodToday.setVisibility(View.VISIBLE);
            llMoodTodayEmpty.setVisibility(View.VISIBLE);
            llMoodChartContainer.setVisibility(View.GONE);
            cardSummaryBlock.setVisibility(View.GONE);
            btnMoodTodayDetails.setVisibility(View.GONE);
            return;
        }

        cardMoodToday.setVisibility(View.VISIBLE);
        llMoodTodayEmpty.setVisibility(View.GONE);
        llMoodChartContainer.setVisibility(View.VISIBLE);
        cardSummaryBlock.setVisibility(View.VISIBLE);
        btnMoodTodayDetails.setVisibility(View.VISIBLE);

        // --- 1. Считаем эмоции и генерируем вывод ---
        Map<String, Long> emotionCounts = todayEmotions.stream()
                .map(doc -> doc.getString("emotion"))
                .filter(id -> id != null && !id.equals("unknown"))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        String summary = generateMoodSummary(emotionCounts, true); // true = для "сегодня"
        tvMoodSummary.setText(summary);

        // --- 2. Настраиваем PieChart и Легенду ---
        llMoodTodayLegend.removeAllViews();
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
                addMoodLegendItem(llMoodTodayLegend, emotionId, count);
            }
        }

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

        // --- 3. Настраиваем кнопку "Детали" ---
        btnMoodTodayDetails.setOnClickListener(v -> {
            DayMoodDetailsFragment.newInstance("Эмоции за сегодня", todayEmotions)
                    .show(getParentFragmentManager(), "DayMoodDetailsFragment");
        });
    }

    /**
     * Добавляет строку в кастомную легенду (с Glide)
     */
    private void addMoodLegendItem(LinearLayout container, String emotionId, long count) {
        if (getContext() == null || !isAdded()) return;

        View legendView = LayoutInflater.from(getContext()).inflate(R.layout.item_mood_legend, container, false);

        ImageView ivIcon = legendView.findViewById(R.id.iv_legend_icon);
        TextView tvName = legendView.findViewById(R.id.tv_legend_name);
        TextView tvCount = legendView.findViewById(R.id.tv_legend_count);

        Glide.with(this)
                .load(EmotionIconResolver.getIconRes(emotionId))
                .error(R.drawable.ic_placeholder_image)
                .into(ivIcon);

        tvName.setText(getEmotionName(emotionId));
        tvCount.setText("x" + count);

        container.addView(legendView);
    }


    /**
     * Обрабатывает и отображает список "История по дням"
     */
    /**
     * Обрабатывает и отображает список "История по дням"
     */
    private void processHistoryMood(List<DocumentSnapshot> pastEmotions) {
        if (!isAdded()) return;

        if (pastEmotions.isEmpty()) {
            tvMoodHistoryTitle.setVisibility(View.VISIBLE);
            rvMoodHistoryDays.setVisibility(View.GONE);
            tvMoodHistoryEmpty.setVisibility(View.VISIBLE);
            return;
        }

        tvMoodHistoryTitle.setVisibility(View.VISIBLE);
        rvMoodHistoryDays.setVisibility(View.VISIBLE);
        tvMoodHistoryEmpty.setVisibility(View.GONE);

        Map<LocalDate, List<DocumentSnapshot>> groupedByDay = pastEmotions.stream()
                .collect(Collectors.groupingBy(
                        doc -> {
                            Timestamp ts = doc.getTimestamp("timestamp");
                            if (ts == null) return LocalDate.now(); // Защита от null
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

        // ▼▼▼ ИСПРАВЛЕНИЕ: Добавлен третий параметр false (это не режим родителя) ▼▼▼
        moodDayAdapter = new MoodDayAdapter(dayEntries, getParentFragmentManager(), false);
        // ▲▲▲ КОНЕЦ ИСПРАВЛЕНИЯ ▲▲▲

        rvMoodHistoryDays.setAdapter(moodDayAdapter);
    }
    // ▼▼▼ НАЧАЛО: УЛУЧШЕННАЯ ЛОГИКА ГЕНЕРАЦИИ ТЕКСТА ▼▼▼

    /**
     * Находит самую частую эмоцию, возвращает "neitral" при равенстве
     */
    private String getMostFrequentEmotion(Map<String, Long> counts) {
        long maxCount = -1;
        String dominantEmotion = "neitral";
        boolean isTie = false;

        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            if (entry.getValue() > maxCount) {
                maxCount = entry.getValue();
                dominantEmotion = entry.getKey();
                isTie = false;
            } else if (entry.getValue() == maxCount) {
                isTie = true;
            }
        }

        // Если была ничья (кроме случая, когда и так "neitral"), возвращаем "neitral"
        if (isTie && !dominantEmotion.equals("neitral")) {
            return "neitral"; // Обозначает смешанные чувства
        }
        return dominantEmotion;
    }

    /**
     * Генерирует текстовый вывод на основе подсчета эмоций
     */
    private String generateMoodSummary(Map<String, Long> counts, boolean isToday) {
        if (counts == null || counts.isEmpty()) {
            return isToday ? "Нет данных о настроении." : "Нет данных за этот день.";
        }

        long totalCount = counts.values().stream().mapToLong(Long::longValue).sum();
        String mostFrequent = getMostFrequentEmotion(counts);
        long joyCount = counts.getOrDefault("radost", 0L);
        long sadCount = counts.getOrDefault("grust", 0L);
        long angerCount = counts.getOrDefault("gnev", 0L);
        long fearCount = counts.getOrDefault("strax", 0L);
        long neutralCount = counts.getOrDefault("neitral", 0L);

        String[] joyPhrases = {"Отлично! Сегодня вы в прекрасном настроении.", "Похоже, сегодня отличный день!", "Продолжайте в том же духе, вы сияете!"};
        String[] sadPhrases = {"Вам сегодня немного грустно. Попробуйте отвлечься и отдохнуть.", "Не грустите, завтра будет новый день.", "Похоже, вам нужна поддержка. Не забывайте заботиться о себе."};
        String[] angerPhrases = {"День выдался напряженным. Не забудьте расслабиться.", "Постарайтесь выдохнуть. Глубокий вдох...", "Похоже, что-то вас разозлило."};
        String[] fearPhrases = {"Вы чувствуете беспокойство. Все будет хорошо!", "Постарайтесь найти минутку для спокойствия.", "Тревожный день. Попробуйте расслабиться."};
        String[] neutralPhrases = {"Ваш день проходит спокойно и ровно.", "Обычный день, без особых потрясений.", "Все стабильно."};
        String[] mixedPhrases = {"Ваше настроение сегодня было переменчивым.", "День был полон взлетов и падений.", "Смешанные чувства. Бывает и так."};

        String[] pastJoy = {"Похоже, это был очень счастливый день.", "Отличные воспоминания!"};
        String[] pastSad = {"Вы были не в лучшем настроении.", "В тот день вам было грустно."};
        String[] pastAnger = {"Что-то вас сильно раздражало в этот день.", "Напряженный был денек."};
        String[] pastFear = {"Что-то вас тревожило в этот день.", "День был беспокойным."};
        String[] pastNeutral = {"Обычный, ровный день.", "День прошел спокойно."};
        String[] pastMixed = {"Довольно переменчивый день.", "День был полон разных эмоций."};


        // --- ЛОГИКА ---

        // 1. Смешанные чувства (Радость + Негатив)
        if (joyCount > 0 && (sadCount > 0 || angerCount > 0 || fearCount > 0)) {
            return isToday ? mixedPhrases[random.nextInt(mixedPhrases.length)] : pastMixed[random.nextInt(pastMixed.length)];
        }

        // 2. Сильное доминирование (более 60%)
        if (counts.get(mostFrequent) > totalCount * 0.6) {
            switch (mostFrequent) {
                case "radost": return isToday ? joyPhrases[random.nextInt(joyPhrases.length)] : pastJoy[random.nextInt(pastJoy.length)];
                case "grust": return isToday ? sadPhrases[random.nextInt(sadPhrases.length)] : pastSad[random.nextInt(pastSad.length)];
                case "gnev": return isToday ? angerPhrases[random.nextInt(angerPhrases.length)] : pastAnger[random.nextInt(pastAnger.length)];
                case "strax": return isToday ? fearPhrases[random.nextInt(fearPhrases.length)] : pastFear[random.nextInt(pastFear.length)];
                case "neitral": return isToday ? neutralPhrases[random.nextInt(neutralPhrases.length)] : pastNeutral[random.nextInt(pastNeutral.length)];
            }
        }

        // 3. Если не было явного доминирования или смешения (например, 50/50 или только негативные)
        // Если "Нейтраль" - самая частая (или ничья)
        if (mostFrequent.equals("neitral")) {
            return isToday ? neutralPhrases[random.nextInt(neutralPhrases.length)] : pastNeutral[random.nextInt(pastNeutral.length)];
        }

        // Если доминирует одна из основных
        switch (mostFrequent) {
            case "radost": return isToday ? joyPhrases[random.nextInt(joyPhrases.length)] : pastJoy[random.nextInt(pastJoy.length)];
            case "grust": return isToday ? sadPhrases[random.nextInt(sadPhrases.length)] : pastSad[random.nextInt(pastSad.length)];
            case "gnev": return isToday ? angerPhrases[random.nextInt(angerPhrases.length)] : pastAnger[random.nextInt(pastAnger.length)];
            case "strax": return isToday ? fearPhrases[random.nextInt(fearPhrases.length)] : pastFear[random.nextInt(pastFear.length)];
        }

        return isToday ? neutralPhrases[random.nextInt(neutralPhrases.length)] : pastNeutral[random.nextInt(pastNeutral.length)];
    }

    // ▲▲▲ КОНЕЦ: УЛУЧШЕННАЯ ЛОГИКА ГЕНЕРАЦИИ ТЕКСТА ▲▲▲


    // --- Вспомогательные методы для ID эмоций ---

    private int getColorResForEmotion(String emotionId) {
        if (getContext() == null) return android.R.color.darker_gray;
        if (emotionId == null) emotionId = "neitral";
        switch (emotionId) {
            case "radost":
                return R.color.emotion_radost_color;
            case "grust":
                return R.color.emotion_grust_color;
            case "gnev":
                return R.color.emotion_gnev_color;
            case "strax":
                return R.color.emotion_strax_color;
            case "neitral":
            default:
                return R.color.emotion_neitral_color;
        }
    }

    private String getEmotionName(String emotionId) {
        if (emotionId == null) return "Нейтраль";
        switch (emotionId) {
            case "radost": return "Радость";
            case "grust": return "Грусть";
            case "gnev": return "Гнев";
            case "strax": return "Страх";
            default: return "Нейтраль";
        }
    }
}