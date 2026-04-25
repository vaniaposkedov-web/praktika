package com.example.calendarfamely.emotions.adapter; // Убедись, что пакет правильный

import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.example.calendarfamely.R;
import com.example.calendarfamely.emotions.model.EmotionItem;

import java.util.List;

public class EmotionAdapter extends RecyclerView.Adapter<EmotionAdapter.EmotionViewHolder> {

    private List<EmotionItem> emotions;
    private OnEmotionInteractionListener listener; // ИЗМЕНЕН ИНТЕРФЕЙС
    private String selectedEmotionId; // ID текущей *центральной* эмоции

    // --- ИЗМЕНЕННЫЙ ИНТЕРФЕЙС ---
    public interface OnEmotionInteractionListener {
        void onEmotionClicked(int adapterPosition); // Вызывается при любом клике
        void onEmotionSelected(EmotionItem emotion); // Вызывается диалогом для обновления ID
    }

    // --- КОНСТРУКТОР ОБНОВЛЕН ---
    public EmotionAdapter(List<EmotionItem> emotions, OnEmotionInteractionListener listener) {
        this.emotions = emotions;
        this.listener = listener;
    }

    // Метод для установки выбранной (центральной) эмоции извне
    public void setSelectedEmotion(String emotionId) {
        // Просто обновляем весь список для перерисовки выделения
        this.selectedEmotionId = emotionId;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EmotionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_emotion, parent, false);
        return new EmotionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EmotionViewHolder holder, int position) {
        // Получаем эмоцию циклически для "вечного" барабана
        EmotionItem emotion = emotions.get(position % emotions.size());
        holder.bind(emotion);
    }

    @Override
    public int getItemCount() {
        // Бесконечная прокрутка
        return Integer.MAX_VALUE;
    }

    class EmotionViewHolder extends RecyclerView.ViewHolder {
        ImageView emotionIcon;
        TextView emotionName;

        public EmotionViewHolder(@NonNull View itemView) {
            super(itemView);
            emotionIcon = itemView.findViewById(R.id.iv_emotion_icon);
            emotionName = itemView.findViewById(R.id.tv_emotion_name);
        }

        public void bind(EmotionItem emotion) {
            // Локальная загрузка иконок эмоций (без Firebase Storage)
            Glide.with(itemView.getContext())
                    .load(emotion.getIconResId())
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            Log.e("GlideError", "Failed to load local emotion icon: " + emotion.getId(), e);
                            return false;
                        }
                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            return false;
                        }
                    })
                    .into(emotionIcon);

            emotionName.setText(emotion.getName());

            // Логика выделения (сравнение с selectedEmotionId)
            boolean isSelected = emotion.getId().equals(selectedEmotionId);
            float targetAlpha = isSelected ? 1.0f : 0.6f;

            // Анимация прозрачности
            if (itemView.getAlpha() != targetAlpha) {
                itemView.animate().alpha(targetAlpha).setDuration(150).start();
            } else {
                itemView.setAlpha(targetAlpha);
            }

            emotionName.setTextColor(ContextCompat.getColor(itemView.getContext(),
                    isSelected ? emotion.getColorResId() : R.color.grey_icon_tint));

            // --- ОБНОВЛЕННЫЙ ОБРАБОТЧИК КЛИКА ---
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    int currentPosition = getAdapterPosition();
                    if (currentPosition != RecyclerView.NO_POSITION) {
                        // Сообщаем диалогу позицию клика
                        listener.onEmotionClicked(currentPosition);
                    }
                }
            });
            // --- КОНЕЦ ИЗМЕНЕНИЙ ---
        }
    }
}