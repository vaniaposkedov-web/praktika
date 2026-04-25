package com.example.calendarfamely.Daily.ui.fragments.deletion;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;

import com.example.calendarfamely.MyApplication;
import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.example.calendarfamely.Daily.ui.views.DeleteAllCalendarView;
import com.google.android.material.button.MaterialButton;

import java.util.Set;

public class DeleteAllFragment extends Fragment implements DeleteAllCalendarView.OnSelectionChangedListener {

    private DeleteAllCalendarView calendarView;
    private TextView selectedCountText;
    private MaterialButton deleteButton;
    private SharedViewModel sharedViewModel;
    private TextView clearSelectionButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_delete_all, container, false);

        calendarView = view.findViewById(R.id.delete_calendar_view);
        selectedCountText = view.findViewById(R.id.selected_dates_count);
        deleteButton = view.findViewById(R.id.btn_delete_selected_dates);
        clearSelectionButton = view.findViewById(R.id.btn_clear_selection);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ИЗМЕНЕНИЕ 1: Правильно получаем единый экземпляр ViewModel из Application
        if (getActivity() != null) {
            MyApplication myApp = (MyApplication) getActivity().getApplication();
            sharedViewModel = myApp.sharedViewModel;
        }

        calendarView.setOnSelectionChangedListener(this);

        // ИЗМЕНЕНИЕ 2: Подписываемся на правильное LiveData поле 'allTaskDates'
        sharedViewModel.allTaskDates.observe(getViewLifecycleOwner(), taskDates -> {
            if (taskDates != null) {
                // Напрямую передаем Set<String> в календарь
                calendarView.setTaskDates(taskDates);
            }
        });

        clearSelectionButton.setOnClickListener(v -> calendarView.clearSelection());

        // ИЗМЕНЕНИЕ 3: Реализуем логику удаления через ViewModel
        deleteButton.setOnClickListener(v -> {
            Set<String> datesToDelete = calendarView.getSelectedDates();
            if (datesToDelete.isEmpty()) {
                Toast.makeText(getContext(), "Выберите даты для удаления", Toast.LENGTH_SHORT).show();
                return;
            }
            // Вызываем метод удаления из ViewModel, который мы добавили ранее
            sharedViewModel.deleteTasksForDates(datesToDelete);

            // ViewModel сама обновит данные, после чего календарь перерисуется.
            // Ручная очистка больше не нужна.
        });

        updateSelectedCount(calendarView.getSelectedDates());
    }

    @Override
    public void onSelectionChanged(Set<String> selectedDates) {
        updateSelectedCount(selectedDates);
    }

    private void updateSelectedCount(Set<String> selectedDates) {
        int count = selectedDates.size();
        selectedCountText.setText("Выбрано: " + count + " д.");
        deleteButton.setEnabled(count > 0);

        if (count > 0) {
            deleteButton.setBackgroundColor(getColor(R.color.tab_color_daily));
        } else {
            deleteButton.setBackgroundColor(getColor(R.color.text_dark_gray));
        }
    }

    private int getColor(int resId) {
        if (getContext() == null) return 0;
        return ResourcesCompat.getColor(getResources(), resId, null);
    }
}