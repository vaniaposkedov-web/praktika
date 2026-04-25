package com.example.calendarfamely;

import android.os.Bundle;
import android.transition.ChangeBounds;
import android.transition.Fade;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.calendarfamely.databinding.FragmentTemplateLibraryBinding;

public class TemplateLibraryFragment extends Fragment {

    private FragmentTemplateLibraryBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentTemplateLibraryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.ivBackLibrary.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().popBackStack();
            }
        });

        // Настраиваем каждую карточку-шаблон с демо-данными
        setupExpandableCard(binding.template1.getRoot(), "Домашние дела", new String[]{"Уборка:09:00 - 10:00", "Стирка:10:00 - 10:30"});
        setupExpandableCard(binding.template2.getRoot(), "Утренний ритуал", new String[]{"Пробежка:07:00 - 08:00", "Завтрак:08:15 - 08:45", "Душ:09:00 - 09:20"});
        setupExpandableCard(binding.template3.getRoot(), "Рабочая концентрация", new String[]{"Ответить на письма:09:00 - 10:00"});
        setupExpandableCard(binding.template4.getRoot(), "Вечерний отдых", new String[]{"Чтение книги:21:00 - 22:00", "Медитация:22:00 - 22:15"});
        setupExpandableCard(binding.template5.getRoot(), "Забота о детях", new String[]{"Забрать детей из школы:15:00 - 15:30", "Домашнее задание:16:00 - 17:00"});
    }

    private void setupExpandableCard(View cardContainer, String title, String[] tasks) {
        // Находим элементы внутри карточки
        TextView templateTitle = cardContainer.findViewById(R.id.tv_template_title);
        View cardHeader = cardContainer.findViewById(R.id.card_header);
        LinearLayout expandableLayout = cardContainer.findViewById(R.id.expandable_layout);
        ImageView expandArrow = cardContainer.findViewById(R.id.iv_expand_arrow);
        LinearLayout tasksContainer = cardContainer.findViewById(R.id.tasks_container);
        View addButton = cardContainer.findViewById(R.id.btn_add_template);

        // Устанавливаем заголовок карточки
        templateTitle.setText(title);

        // Динамически добавляем задачи в контейнер
        tasksContainer.removeAllViews(); // Очищаем на случай переиспользования
        for (String taskData : tasks) {
            String[] parts = taskData.split(":", 2);
            String taskTitle = parts[0];
            String time = parts.length > 1 ? parts[1].trim() : "";
            addTaskToLayout(tasksContainer, taskTitle, time);
        }

        // ▼▼▼ НАЧАЛО ИЗМЕНЕНИЯ ▼▼▼

        // 1. Скрываем стрелку, так как раскрытие списка больше не используется
        expandArrow.setVisibility(View.GONE);

        // 2. Убедимся, что раскрывающийся список по умолчанию скрыт
        expandableLayout.setVisibility(View.GONE);

        // 3. Заменяем логику раскрытия на показ сообщения
        cardHeader.setOnClickListener(v -> {
            /*
            // Старая логика раскрытия (УДАЛЕНА)
            TransitionSet transition = new TransitionSet()
                    .addTransition(new ChangeBounds())
                    .addTransition(new Fade())
                    .setDuration(350)
                    .setInterpolator(new AccelerateDecelerateInterpolator());

            TransitionManager.beginDelayedTransition((ViewGroup) cardContainer, transition);

            boolean isExpanded = expandableLayout.getVisibility() == View.VISIBLE;
            expandableLayout.setVisibility(isExpanded ? View.GONE : View.VISIBLE);
            expandArrow.animate().rotation(isExpanded ? 0f : 180f).setDuration(350).start();
            */

            // Новая логика: Показ сообщения
            Toast.makeText(getContext(), "В разработке", Toast.LENGTH_SHORT).show();
        });

        // 4. Заменяем логику кнопки "добавить" на показ сообщения
        addButton.setOnClickListener(v -> {
            // Старая логика: Toast.makeText(getContext(), "'" + title + "' применен (демо)", Toast.LENGTH_SHORT).show();

            // Новая логика: Показ сообщения
            Toast.makeText(getContext(), "В разработке", Toast.LENGTH_SHORT).show();
        });

        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▼▼▼
    }
    private void addTaskToLayout(LinearLayout container, String title, String time) {
        if (getContext() == null) return;
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View taskView = inflater.inflate(R.layout.item_template_task, container, false);

        TextView tvTitle = taskView.findViewById(R.id.tv_task_title);
        TextView tvTime = taskView.findViewById(R.id.tv_task_time);

        tvTitle.setText(title);
        tvTime.setText(time);
        tvTime.setVisibility(time.isEmpty() ? View.GONE : View.VISIBLE);

        container.addView(taskView);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}