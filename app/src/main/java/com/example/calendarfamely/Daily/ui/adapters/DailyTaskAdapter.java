package com.example.calendarfamely.Daily.ui.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.R;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.List;

public class DailyTaskAdapter extends RecyclerView.Adapter<DailyTaskAdapter.ViewHolder> {

    private final List<Task> tasks = new ArrayList<>();
    private final OnTaskCompletedListener taskCompletedListener;

    public interface OnTaskCompletedListener {
        void onTaskCompleted(Task task, String emotionResourceName);
    }

    public DailyTaskAdapter(OnTaskCompletedListener listener) {
        this.taskCompletedListener = listener;
    }

    public void updateTasks(List<Task> newTasks) {
        tasks.clear();
        if (newTasks != null) {
            tasks.addAll(newTasks);
        }
        notifyDataSetChanged(); // Используем notifyDataSetChanged для простоты
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.daily_task_item_v2, parent, false);
        return new ViewHolder(view); // Убрали передачу адаптера
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Task task = tasks.get(position);
        holder.bind(task, taskCompletedListener);
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView titleText, timeText;
        MaterialButton completeButton;
        Context context;

        // Цвета
        int colorTextDark;
        int colorTextLight;
        int colorBgLight;
        int colorBgDark;

        public ViewHolder(View itemView) {
            super(itemView);
            this.context = itemView.getContext();

            // --- Находим View ---
            titleText = itemView.findViewById(R.id.task_title);
            timeText = itemView.findViewById(R.id.task_time);
            completeButton = itemView.findViewById(R.id.btn_show_emojis);

            // --- Прячем ненужные View ---
            View emotionBlock = itemView.findViewById(R.id.emotion_selection_block);
            if (emotionBlock != null) emotionBlock.setVisibility(View.GONE);
            View emotionIcon = itemView.findViewById(R.id.iv_emotion_display);
            if (emotionIcon != null) emotionIcon.setVisibility(View.GONE);

            // --- Загружаем цвета стиля ---
            colorTextDark = ContextCompat.getColor(context, R.color.tab_color_daily);
            colorTextLight = ContextCompat.getColor(context, android.R.color.white);
            colorBgLight = ContextCompat.getColor(context, android.R.color.white);
            colorBgDark = ContextCompat.getColor(context, R.color.tab_color_daily);
        }

        public void bind(final Task task, final OnTaskCompletedListener listener) {
            // Устанавливаем текст
            titleText.setText(task.getTitle() != null ? task.getTitle() : "");
            timeText.setText(task.getTime() != null ? task.getTime() : "");

            // --- ЛОГИКА СТИЛИЗАЦИИ ---
            // Адаптер теперь просто читает состояние из объекта Task
            if (task.isCompleted()) {
                styleButtonCompleted();
            } else {
                styleButtonActive();
            }

            // Устанавливаем слушатель клика
            completeButton.setOnClickListener(v -> {
                // Он больше не меняет состояние сам!
                // Он просто сообщает Фрагменту о нажатии.
                if (listener != null) {
                    listener.onTaskCompleted(task, null);
                }
            });
        }

        // Стиль для активной кнопки ("Завершить")
        private void styleButtonActive() {
            completeButton.setText("Завершить");
            completeButton.setIcon(null);
            completeButton.setEnabled(true);
            completeButton.setBackgroundColor(colorBgLight);
            completeButton.setTextColor(colorTextDark);
        }

        // Стиль для выполненной кнопки ("Выполнено")
        private void styleButtonCompleted() {
            completeButton.setText("Выполнено");
            completeButton.setEnabled(false); // Блокируем
            completeButton.setBackgroundColor(colorBgDark);
            completeButton.setTextColor(colorTextLight);
            completeButton.setIcon(ContextCompat.getDrawable(context, R.drawable.ic_check));
            completeButton.setIconTint(ColorStateList.valueOf(colorTextLight));
        }
    }
}