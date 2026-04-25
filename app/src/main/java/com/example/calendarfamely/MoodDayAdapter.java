package com.example.calendarfamely;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.example.calendarfamely.util.EmotionIconResolver;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Collectors;

public class MoodDayAdapter extends RecyclerView.Adapter<MoodDayAdapter.MoodDayViewHolder> {

    private List<Map.Entry<Date, List<DocumentSnapshot>>> dayEntries;
    private Context context;
    private FragmentManager fragmentManager;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("d MMMM yyyy", new Locale("ru"));
    private Random random = new Random();

    // ▼▼▼ ФЛАГ РЕЖИМА ▼▼▼
    private boolean isParentView;

    // ▼▼▼ ОБНОВЛЕННЫЙ КОНСТРУКТОР ▼▼▼
    public MoodDayAdapter(List<Map.Entry<Date, List<DocumentSnapshot>>> entries, FragmentManager fm, boolean isParentView) {
        this.dayEntries = entries;
        this.fragmentManager = fm;
        this.isParentView = isParentView;
    }

    @NonNull
    @Override
    public MoodDayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_mood_day, parent, false);
        return new MoodDayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MoodDayViewHolder holder, int position) {
        Map.Entry<Date, List<DocumentSnapshot>> entry = dayEntries.get(position);
        Date date = entry.getKey();
        List<DocumentSnapshot> emotions = entry.getValue();

        Map<String, Long> emotionCounts = emotions.stream()
                .map(doc -> doc.getString("emotion"))
                .filter(id -> id != null && !id.equals("unknown"))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        String mostFrequentEmotion = getMostFrequentEmotion(emotionCounts);
        String dateText = getFriendlyDateString(date);

        // Генерируем фразу с учетом режима
        String summaryText = generateMoodSummary(emotionCounts, false);

        holder.tvDate.setText(dateText);
        holder.tvSummary.setText(summaryText);

        Glide.with(context)
                .load(EmotionIconResolver.getIconRes(mostFrequentEmotion))
                .error(R.drawable.ic_placeholder_image)
                .into(holder.ivIcon);

        holder.btnDetails.setOnClickListener(v -> {
            DayMoodDetailsFragment.newInstance(dateText, emotions)
                    .show(fragmentManager, "DayMoodDetailsFragment");
        });
    }

    @Override
    public int getItemCount() {
        return dayEntries.size();
    }

    static class MoodDayViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvDate, tvSummary;
        MaterialButton btnDetails;

        MoodDayViewHolder(View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_day_icon);
            tvDate = itemView.findViewById(R.id.tv_day_date);
            tvSummary = itemView.findViewById(R.id.tv_day_summary);
            btnDetails = itemView.findViewById(R.id.btn_day_details);
        }
    }

    private String getFriendlyDateString(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        Calendar today = Calendar.getInstance();
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);

        if (today.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
                today.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)) {
            return "Сегодня";
        } else if (yesterday.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
                yesterday.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)) {
            return "Вчера, " + new SimpleDateFormat("d MMMM", new Locale("ru")).format(date);
        } else {
            return dateFormat.format(date);
        }
    }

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
        if (isTie && !dominantEmotion.equals("neitral")) return "neitral";
        return dominantEmotion;
    }

    // ▼▼▼ ЛОГИКА ГЕНЕРАЦИИ ФРАЗ (С учетом родителя) ▼▼▼
    private String generateMoodSummary(Map<String, Long> counts, boolean isToday) {
        if (counts == null || counts.isEmpty()) return "Нет данных.";

        long totalCount = counts.values().stream().mapToLong(Long::longValue).sum();
        String mostFrequent = getMostFrequentEmotion(counts);
        long joyCount = counts.getOrDefault("radost", 0L);
        long sadCount = counts.getOrDefault("grust", 0L);
        long angerCount = counts.getOrDefault("gnev", 0L);
        long fearCount = counts.getOrDefault("strax", 0L);

        // ФРАЗЫ ДЛЯ СЕБЯ
        String[] joyPhrases = {"Отлично! Вы в прекрасном настроении.", "Похоже, отличный день!", "Вы сияете!"};
        String[] sadPhrases = {"Немного грустно. Отвлекитесь.", "Завтра будет новый день.", "Позаботьтесь о себе."};
        String[] angerPhrases = {"День напряженный. Расслабьтесь.", "Глубокий вдох...", "Что-то вас разозлило."};
        String[] fearPhrases = {"Чувствуете беспокойство? Все будет хорошо!", "Найдите минутку для спокойствия.", "Попробуйте расслабиться."};
        String[] neutralPhrases = {"День прошел спокойно.", "Обычный день.", "Все стабильно."};
        String[] mixedPhrases = {"Настроение менялось.", "День взлетов и падений.", "Смешанные чувства."};

        // ФРАЗЫ ДЛЯ РОДИТЕЛЯ (НОВЫЕ)
        String[] pJoy = {"Ребенок счастлив!", "У ребенка отличное настроение!", "Радостный день для вашего ребенка."};
        String[] pSad = {"Ребенок грустит. Поддержите его.", "Кажется, ребенок расстроен.", "День прошел с грустинкой."};
        String[] pAnger = {"Ребенок рассержен. Поговорите с ним.", "Напряженный день у ребенка.", "Много гнева, стоит обсудить."};
        String[] pFear = {"Ребенок озадачен или напуган, поговорите с ним!", "Тревожный день для ребенка.", "Ребенок чувствует беспокойство."};
        String[] pNeutral = {"День ребенка прошел спокойно.", "Ровное настроение.", "Без резких перепадов."};
        String[] pMixed = {"Настроение ребенка менялось.", "Смешанные чувства у ребенка.", "Неоднозначный день."};

        // Выбор массива фраз
        String[] joyT = isParentView ? pJoy : joyPhrases;
        String[] sadT = isParentView ? pSad : sadPhrases;
        String[] angerT = isParentView ? pAnger : angerPhrases;
        String[] fearT = isParentView ? pFear : fearPhrases;
        String[] neutT = isParentView ? pNeutral : neutralPhrases;
        String[] mixT = isParentView ? pMixed : mixedPhrases;

        // Логика выбора
        if (joyCount > 0 && (sadCount > 0 || angerCount > 0 || fearCount > 0)) {
            return mixT[random.nextInt(mixT.length)];
        }

        if (mostFrequent.equals("neitral")) return neutT[random.nextInt(neutT.length)];

        switch (mostFrequent) {
            case "radost": return joyT[random.nextInt(joyT.length)];
            case "grust": return sadT[random.nextInt(sadT.length)];
            case "gnev": return angerT[random.nextInt(angerT.length)];
            case "strax": return fearT[random.nextInt(fearT.length)];
        }

        return neutT[random.nextInt(neutT.length)];
    }

}