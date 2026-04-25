package com.example.calendarfamely.events.ui.adapters;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;


import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;
import androidx.transition.TransitionSet;
import com.example.calendarfamely.events.ui.adapters.OnTaskInteractionListener;
import com.example.calendarfamely.UserActivityLogger;

import com.example.calendarfamely.R;
import com.example.calendarfamely.events.model.Event;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

// Импортируем твой PhotosAdapter
import com.example.calendarfamely.events.ui.adapters.PhotosAdapter;

public class TaskAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final List<Event> tasks = new ArrayList<>();

    private final OnTaskInteractionListener listener; // Используем для колбэков

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_TASK = 1;
    private final float density;
    private static final String TAG = "TaskAdapter";
    private RecyclerView recyclerView;

    public TaskAdapter(OnTaskInteractionListener listener) {
        this.listener = listener;

        // Безопасно получаем density, проверяя, является ли listener Фрагментом
        if (listener instanceof Fragment) {
            // Это наш обычный случай (EventFragment, MyTasksHistoryFragment...)
            this.density = ((Fragment) listener).getResources().getDisplayMetrics().density;
        } else {
            // Фоллбэк (например, если listener - это Activity или null в превью)
            // Мы не можем получить context, поэтому используем значение по умолчанию
            this.density = 2.0f; // Типичное значение
            if (listener == null) {
                Log.w(TAG, "TaskAdapter: Listener is null, density might be inaccurate.");
            }
        }
    }

    public void updateTasks(List<Event> newTasks) {
        Log.d(TAG, "--- Обновление TASK_ADAPTER ---");
        Log.d(TAG, "Старый размер списка: " + this.tasks.size());

        this.tasks.clear();

        if (newTasks != null) {
            Log.d(TAG, "Пришло НОВЫХ задач: " + newTasks.size());
            this.tasks.addAll(newTasks);
            for (Event task : newTasks) {
                // ИСПРАВЛЕНИЕ: Используем .getStatus()
                Log.d(TAG, "Добавлена ID: " + task.getId() + " | Имя: " + task.getName() + " | Статус: " + task.getStatus());
            }
        } else {
            Log.d(TAG, "Пришел пустой (null) список задач.");
        }

        Log.d(TAG, "Новый (итоговый) размер списка: " + this.tasks.size());
        Log.d(TAG, "--- Конец обновления TASK_ADAPTER ---");
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return position == 0 ? TYPE_HEADER : TYPE_TASK;
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        this.recyclerView = recyclerView;
    }

    @Override
    public int getItemCount() {
        return tasks.isEmpty() ? 0 : tasks.size() + 1;
    }

    private enum TaskStatus {
        ACTIVE,
        COMPLETED,
        OVERDUE
    }

    private TaskStatus getTaskStatus(Event event) {
        // 1. Сначала проверяем, выполнена ли она вручную
        if ("completed".equals(event.getStatus())) { //
            return TaskStatus.COMPLETED;
        }

        // 2. Если не выполнена, проверяем, не просрочена ли
        String dateStr = event.getDate(); //
        String timeStr = event.getTime(); //

        // Если нет даты, она не может быть просрочена
        if (dateStr == null || dateStr.isEmpty()) {
            return TaskStatus.ACTIVE;
        }

        try {
            LocalDateTime taskDateTime;
            LocalDate taskDate = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);

            if (timeStr == null || timeStr.isEmpty()) {
                // Если нет времени, задача активна весь день
                // Она станет просроченной только в 00:00 следующего дня
                taskDateTime = taskDate.atTime(LocalTime.MAX); // 23:59:59...
            } else {
                // Если время есть, используем его
                LocalTime taskTime = LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()));
                taskDateTime = LocalDateTime.of(taskDate, taskTime);
            }

            // Сравниваем с текущим временем
            if (LocalDateTime.now().isAfter(taskDateTime)) {
                return TaskStatus.OVERDUE;
            } else {
                return TaskStatus.ACTIVE;
            }

        } catch (Exception e) {
            Log.e(TAG, "Ошибка парсинга даты/времени для задачи: " + event.getId(), e);
            return TaskStatus.ACTIVE; // В случае ошибки считаем активной
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            // ИСПОЛЬЗУЕМ МАКЕТ ДЛЯ ЗАГОЛОВКА, КОТОРЫЙ МЫ СОЗДАЛИ
            View headerView = LayoutInflater.from(parent.getContext()).inflate(R.layout.adapter_header_title, parent, false);
            return new HeaderViewHolder(headerView);
        } else {
            // ИСПОЛЬЗУЕМ МАКЕТ ДЛЯ КАРТОЧКИ
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
            return new TaskViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (getItemViewType(position) == TYPE_HEADER) {
            HeaderViewHolder headerHolder = (HeaderViewHolder) holder;
            headerHolder.textView.setText("Задания");
        } else {
            TaskViewHolder taskHolder = (TaskViewHolder) holder;
            Event event = tasks.get(position - 1);
            TaskStatus status = getTaskStatus(event);

            taskHolder.bind(event, listener, status, recyclerView);
        }
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView textView;
        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            textView = itemView.findViewById(R.id.tv_header_title);
        }
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder implements PhotosAdapter.OnPhotoClickListener {
        Context context;
        OnTaskInteractionListener listener; // Храним ссылку на фрагмент для колбэков

        // Views
        View colorStrip;
        TextView tvTaskAssigner, tvTaskName, tvTaskTime, tvTaskReward;
        ImageView ivExpandIcon;
        LinearLayout animatedContainer, buttonsContainer;
        MaterialCardView btnAddTaskPhotoContainer, btnCompleteTaskContainer;
        RecyclerView photosRecyclerView;
        LinearLayout completedOverlay;
        ImageView ivStatusIcon;
        TextView tvStatusText;

        // Adapters
        PhotosAdapter photoAdapter;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            context = itemView.getContext();

            // Находим все View из item_task.xml
            colorStrip = itemView.findViewById(R.id.color_strip);
            tvTaskAssigner = itemView.findViewById(R.id.tv_task_assigner);
            tvTaskName = itemView.findViewById(R.id.tv_task_name);
            tvTaskTime = itemView.findViewById(R.id.tv_task_time);
            tvTaskReward = itemView.findViewById(R.id.tv_task_reward);
            ivExpandIcon = itemView.findViewById(R.id.iv_expand_icon);
            animatedContainer = itemView.findViewById(R.id.animated_container);
            buttonsContainer = itemView.findViewById(R.id.buttons_container);
            btnAddTaskPhotoContainer = itemView.findViewById(R.id.btn_add_task_photo_container);
            btnCompleteTaskContainer = itemView.findViewById(R.id.btn_complete_task_container);
            photosRecyclerView = itemView.findViewById(R.id.photos_recycler_view);
            completedOverlay = itemView.findViewById(R.id.completed_overlay);
            ivStatusIcon = itemView.findViewById(R.id.iv_status_icon);
            tvStatusText = itemView.findViewById(R.id.tv_status_text);
        }

        void bind(Event event, OnTaskInteractionListener listener, TaskStatus status, RecyclerView recyclerView) {
            this.listener = listener;

            // ▼▼▼ ДИЗАЙН: Иконка раскрытия ВСЕГДА белая ▼▼▼
            ivExpandIcon.setColorFilter(ContextCompat.getColor(context, android.R.color.white));
            // ▲▲▲ КОНЕЦ ПРАВКИ ▲▲▲

            // 1. Заполняем основные данные
            if (event.getName() != null) {
                tvTaskName.setText(event.getName());
            } else {
                tvTaskName.setText("Без названия");
            }

            if (event.getAssignerUsername() != null && !event.getAssignerUsername().isEmpty()) {
                tvTaskAssigner.setText("Задача от: " + event.getAssignerUsername());
                tvTaskAssigner.setVisibility(View.VISIBLE);
            } else {
                tvTaskAssigner.setText("Задача");
            }

            if (event.getTime() != null && !event.getTime().isEmpty()) {
                tvTaskTime.setText(event.getTime());
                tvTaskTime.setVisibility(View.VISIBLE);
            } else {
                tvTaskTime.setVisibility(View.GONE);
            }

            if (event.getReward() != null && !event.getReward().isEmpty()) {
                tvTaskReward.setText(event.getReward());
                ((View) tvTaskReward.getParent().getParent()).setVisibility(View.VISIBLE);
            } else {
                ((View) tvTaskReward.getParent().getParent()).setVisibility(View.GONE);
            }

            if (event.getEventColor() != 0) {
                colorStrip.setBackgroundColor(event.getEventColor());
            } else {
                colorStrip.setBackgroundColor(ContextCompat.getColor(context, R.color.tab_color_profile));
            }

            // 2. Настраиваем Expand/Collapse
            animatedContainer.setVisibility(event.isExpanded() ? View.VISIBLE : View.GONE);
            ivExpandIcon.setRotation(event.isExpanded() ? 180f : 0f);

            ivExpandIcon.setOnClickListener(v -> {
                event.setExpanded(!event.isExpanded());
                toggleDescription(this, recyclerView, event.isExpanded());
            });

            // 3. Настраиваем RecyclerView для Фото
            if (event.getImageUrls() != null && !event.getImageUrls().isEmpty()) {
                photoAdapter = new PhotosAdapter(context, event.getImageUrls(), this);
                photosRecyclerView.setAdapter(photoAdapter);
                photosRecyclerView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
                photosRecyclerView.setVisibility(View.VISIBLE);
            } else {
                photosRecyclerView.setVisibility(View.GONE);
            }

            // 4. Логика Статусов
            switch (status) {
                case COMPLETED:
                    // ЗАДАЧА ВЫПОЛНЕНА
                    completedOverlay.setVisibility(View.VISIBLE);
                    buttonsContainer.setVisibility(View.GONE);
                    ivExpandIcon.setEnabled(true);
                    ((MaterialCardView) itemView).setCardElevation(0f);

                    // Настраиваем оверлей
                    ivStatusIcon.setImageResource(R.drawable.ic_check);
                    ivStatusIcon.setColorFilter(ContextCompat.getColor(context, R.color.green_success_color));
                    tvStatusText.setText("Выполнено");
                    tvStatusText.setTextColor(ContextCompat.getColor(context, R.color.green_success_color));
                    break;

                case OVERDUE:
                    // ЗАДАЧА ПРОСРОЧЕНА
                    completedOverlay.setVisibility(View.VISIBLE);
                    buttonsContainer.setVisibility(View.GONE);
                    ivExpandIcon.setEnabled(true);
                    ((MaterialCardView) itemView).setCardElevation(0f);

                    // Настраиваем оверлей
                    ivStatusIcon.setImageResource(R.drawable.ic_close);
                    ivStatusIcon.setColorFilter(ContextCompat.getColor(context, R.color.calendar_weekend_red));
                    tvStatusText.setText("Невыполнено");
                    tvStatusText.setTextColor(ContextCompat.getColor(context, R.color.calendar_weekend_red));
                    break;

                case ACTIVE:
                default:
                    // ЗАДАЧА АКТИВНА
                    completedOverlay.setVisibility(View.GONE);
                    ivExpandIcon.setEnabled(true);
                    ((MaterialCardView) itemView).setCardElevation(context.getResources().getDisplayMetrics().density * 4);

                    buttonsContainer.setVisibility(View.VISIBLE);

                    // Кнопка "Выполнил"
                    btnCompleteTaskContainer.setVisibility(View.VISIBLE);
                    btnCompleteTaskContainer.setOnClickListener(v -> confirmCompleteTask(event));

                    // Кнопка "Фото"
                    if (event.isPhotoReportRequired()) {
                        btnAddTaskPhotoContainer.setVisibility(View.VISIBLE);
                        btnAddTaskPhotoContainer.setOnClickListener(v -> {
                            if (listener != null) {
                                listener.onAddPhotoClicked(event);
                            }
                        });
                    } else {
                        btnAddTaskPhotoContainer.setVisibility(View.GONE);
                    }
                    break;
            }
        }
        // Анимация (логика скопирована из EventAdapter)
        private void toggleDescription(TaskViewHolder holder, RecyclerView recyclerView, boolean isExpanded) {
            if (recyclerView != null && recyclerView.getParent() instanceof ViewGroup) {
                TransitionManager.beginDelayedTransition((ViewGroup) recyclerView.getParent(), new AutoTransition().setDuration(300));
            } else if (recyclerView != null) {
                TransitionManager.beginDelayedTransition(recyclerView, new AutoTransition().setDuration(300));
            }

            holder.animatedContainer.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
            holder.ivExpandIcon.animate().rotation(isExpanded ? 180f : 0f).setDuration(300).start();

            if (isExpanded) {
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (holder.itemView != null) {
                        final Rect rect = new Rect(0, 0, holder.itemView.getWidth(), holder.itemView.getHeight());
                        holder.itemView.requestRectangleOnScreen(rect, false);
                    }
                }, 350);
            }
        }

        // Диалог подтверждения
        private void confirmCompleteTask(Event event) {
            new AlertDialog.Builder(context)
                    .setTitle("Подтверждение")
                    .setMessage("Вы уверены, что хотите отметить эту задачу как выполненную? Отменить это действие будет нельзя.")
                    .setPositiveButton("Да, выполнил", (d, which) -> {
                        completeTask(event);
                    })
                    .setNegativeButton("Отмена", null)
                    .show();
        }

        // Логика выполнения
// (в TaskAdapter.java -> TaskViewHolder)

        // Логика выполнения
        private void completeTask(Event event) {
            FirebaseFirestore.getInstance().collection("event_family").document(event.getId())
                    .update("status", "completed")
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(context, "Задача выполнена!", Toast.LENGTH_SHORT).show();

                        // ▼▼▼ НОВЫЙ БЛОК: Логгирование ▼▼▼
                        // event.getUserId() - это ID того, КТО выполнил задачу
                        UserActivityLogger.logActivity(
                                event.getUserId(),
                                UserActivityLogger.LOG_TYPE_DAILY,
                                "Выполнил(а) задачу: " + event.getName()
                        );
                        // ▲▲▲ КОНЕЦ ▲▲▲

                        // Firestore listener обновит UI
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(context, "Ошибка: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
        // Коллбэк для PhotosAdapter.OnPhotoClickListener
        @Override
        public void onPhotoClick(String imageUrl) {
            if (listener != null) {
                listener.onPhotoClicked(imageUrl);
            }
        }
    }
}