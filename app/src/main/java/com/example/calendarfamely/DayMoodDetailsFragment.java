package com.example.calendarfamely; // Убедись, что пакет правильный

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout; // <-- Добавлен импорт
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.DefaultValueFormatter;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.example.calendarfamely.util.EmotionIconResolver;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class DayMoodDetailsFragment extends BottomSheetDialogFragment {

    private static final String TAG = "DayMoodDetailsFragment";
    private static final String ARG_TITLE = "dialog_title";
    private static List<DocumentSnapshot> staticEmotionList;

    private PieChart pieChart;
    private RecyclerView recyclerView;
    private TextView tvTitle;
    private TextView tvEmptyNotes;
    private DetailsAdapter adapter;

    // ▼▼▼ НОВЫЕ ПОЛЯ ▼▼▼
    private LinearLayout llMoodDetailsLegend;
    // ▲▲▲ КОНЕЦ ▲▲▲

    public static DayMoodDetailsFragment newInstance(String title, List<DocumentSnapshot> emotions) {
        DayMoodDetailsFragment fragment = new DayMoodDetailsFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        fragment.setArguments(args);
        staticEmotionList = new ArrayList<>(emotions); // Копируем список
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_day_mood_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        pieChart = view.findViewById(R.id.pie_chart_day_details);
        recyclerView = view.findViewById(R.id.rv_day_details_list);
        tvTitle = view.findViewById(R.id.tv_details_title);
        tvEmptyNotes = view.findViewById(R.id.tv_details_empty);

        // ▼▼▼ НОВОЕ ID ▼▼▼
        llMoodDetailsLegend = view.findViewById(R.id.ll_mood_details_legend);
        // ▲▲▲ КОНЕЦ ▲▲▲

        String title = getArguments() != null ? getArguments().getString(ARG_TITLE) : "Детали";
        tvTitle.setText(title);

        List<DocumentSnapshot> emotions = staticEmotionList;

        if (emotions == null || emotions.isEmpty()) {
            dismiss();
            return;
        }

        setupPieChart(emotions);
        setupRecyclerView(emotions);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        staticEmotionList = null;
    }

    // ▼▼▼ ИЗМЕНЕННЫЙ МЕТОД ▼▼▼
    private void setupPieChart(List<DocumentSnapshot> emotions) {
        // Настройка "чистой" диаграммы
        pieChart.setUsePercentValues(false);
        pieChart.getDescription().setEnabled(false);
        pieChart.setExtraOffsets(5, 5, 5, 5); // Минимальные отступы
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.TRANSPARENT);
        pieChart.setDrawCenterText(true);
        pieChart.getLegend().setEnabled(false);
        pieChart.setDrawEntryLabels(false); // Убираем ярлыки

        Map<String, Long> emotionCounts = emotions.stream()
                .map(doc -> doc.getString("emotion"))
                .filter(id -> id != null && !id.equals("unknown"))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        long totalEmotions = 0;
        List<String> emotionOrder = List.of("radost", "neitral", "grust", "gnev", "strax");
        ArrayList<PieEntry> entries = new ArrayList<>();
        ArrayList<Integer> colors = new ArrayList<>();

        llMoodDetailsLegend.removeAllViews(); // Очищаем легенду

        for (String emotionId : emotionOrder) {
            long count = emotionCounts.getOrDefault(emotionId, 0L);
            totalEmotions += count;
            if (count > 0) {
                // ▼▼▼ ИЗМЕНЕНИЕ: Добавляем "чистый" PieEntry (только значение) ▼▼▼
                entries.add(new PieEntry(count));
                // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
                colors.add(ContextCompat.getColor(getContext(), getColorResForEmotion(emotionId)));

                // ▼▼▼ НОВОЕ: Заполняем легенду иконками из Storage ▼▼▼
                addMoodLegendItem(llMoodDetailsLegend, emotionId, count);
            }
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setDrawIcons(false); // Иконки не на диаграмме
        dataSet.setDrawValues(false); // Значения не на диаграмме
        dataSet.setSliceSpace(3f);
        dataSet.setColors(colors);

        PieData data = new PieData(dataSet);
        data.setValueFormatter(new DefaultValueFormatter(0));

        pieChart.setData(data);
        pieChart.setCenterText(String.valueOf(totalEmotions));
        pieChart.setCenterTextColor(Color.BLACK);
        pieChart.setCenterTextSize(16f);
        pieChart.invalidate();
        pieChart.animateY(1000, Easing.EaseInOutQuad);
    }

    private void setupRecyclerView(List<DocumentSnapshot> emotions) {
        List<DocumentSnapshot> emotionsWithNotes = emotions.stream()
                .filter(doc -> doc.getString("note") != null && !doc.getString("note").trim().isEmpty())
                .collect(Collectors.toList());

        if (emotionsWithNotes.isEmpty()) {
            tvEmptyNotes.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmptyNotes.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            adapter = new DetailsAdapter(emotionsWithNotes);
            recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            recyclerView.setAdapter(adapter);
        }
    }

    /**
     * ▼▼▼ НОВЫЙ МЕТОД: Добавляет строку в кастомную легенду (с Glide) ▼▼▼
     */
    private void addMoodLegendItem(LinearLayout container, String emotionId, long count) {
        if (getContext() == null || !isAdded()) return;

        // 1. "Надуваем" макет item_mood_legend.xml
        View legendView = LayoutInflater.from(getContext()).inflate(R.layout.item_mood_legend, container, false);

        // 2. Находим View
        ImageView ivIcon = legendView.findViewById(R.id.iv_legend_icon);
        TextView tvName = legendView.findViewById(R.id.tv_legend_name);
        TextView tvCount = legendView.findViewById(R.id.tv_legend_count);

        Glide.with(this)
                .load(EmotionIconResolver.getIconRes(emotionId))
                .error(R.drawable.ic_placeholder_image) // Убедись, что placeholder существует
                .into(ivIcon);

        // 4. Заполняем текстом
        tvName.setText(getEmotionName(emotionId));
        tvCount.setText("x" + count);

        // 5. Добавляем в контейнер
        container.addView(legendView);
    }

    // --- Адаптер для списка заметок (ИСПОЛЬЗУЕТ НОВЫЙ МАКЕТ) ---
    private class DetailsAdapter extends RecyclerView.Adapter<DetailsAdapter.DetailsViewHolder> {
        private List<DocumentSnapshot> items;
        private SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

        DetailsAdapter(List<DocumentSnapshot> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public DetailsViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            // ▼▼▼ Используем макет item_mood_detail_note (синяя карточка) ▼▼▼
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mood_detail_note, parent, false);
            return new DetailsViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull DetailsViewHolder holder, int position) {
            DocumentSnapshot doc = items.get(position);
            String emotionId = doc.getString("emotion");
            String note = doc.getString("note");
            Timestamp timestamp = doc.getTimestamp("timestamp");

            holder.tvEmotionName.setText(getEmotionName(emotionId));
            holder.tvNote.setText(note);
            holder.tvNote.setVisibility(View.VISIBLE);

            if (timestamp != null) {
                holder.tvTimestamp.setText(dateFormat.format(timestamp.toDate()));
            }

            if (getContext() != null) {
                Glide.with(getContext()).load(EmotionIconResolver.getIconRes(emotionId))
                        .error(R.drawable.ic_placeholder_image) // Убедись, что placeholder существует
                        .into(holder.ivIcon);
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class DetailsViewHolder extends RecyclerView.ViewHolder {
            ImageView ivIcon;
            TextView tvEmotionName, tvTimestamp, tvNote;
            DetailsViewHolder(View itemView) {
                super(itemView);
                ivIcon = itemView.findViewById(R.id.iv_history_icon);
                tvEmotionName = itemView.findViewById(R.id.tv_history_emotion_name);
                tvTimestamp = itemView.findViewById(R.id.tv_history_timestamp);
                tvNote = itemView.findViewById(R.id.tv_history_note);
            }
        }
    }

    // --- Вспомогательные методы ---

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

    // ▼▼▼ Этот метод больше не используется, но мы его оставим, он не мешает ▼▼▼
    private Drawable getIconDrawableForEmotion(String emotionId) {
        if (getContext() == null) return null;
        if (emotionId == null) emotionId = "neitral";

        int drawableId;
        switch (emotionId) {
            case "radost":
                drawableId = R.drawable.ic_emotion_radost;
                break;
            case "grust":
                drawableId = R.drawable.ic_emotion_grust;
                break;
            case "gnev":
                drawableId = R.drawable.ic_emotion_gnev;
                break;
            case "strax":
                drawableId = R.drawable.ic_emotion_strax;
                break;
            case "neitral":
            default:
                drawableId = R.drawable.ic_emotion_neitral;
                break;
        }

        try {
            Drawable drawable = ContextCompat.getDrawable(getContext(), drawableId);
            return drawable;
        } catch (Exception e) {
            Log.e(TAG, "Ошибка загрузки Drawable: " + drawableId, e);
            return null;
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