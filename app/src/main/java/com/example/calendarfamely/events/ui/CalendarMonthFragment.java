package com.example.calendarfamely.events.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.example.calendarfamely.events.ui.view.CustomCalendarView;

import java.util.Calendar;

public class CalendarMonthFragment extends Fragment {

    private static final String ARG_YEAR = "year";
    private static final String ARG_MONTH = "month";

    private static final String[] MONTH_NAMES_RU = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };

    private CustomCalendarView calendarView;
    private SharedViewModel sharedViewModel;
    private Calendar displayedDate = Calendar.getInstance();
    private CalendarInteractionListener interactionListener;

    public interface CalendarInteractionListener {
        void onDateChanged(Calendar newDate);
        Calendar getCurrentSelectedDate();
    }

    public static CalendarMonthFragment newInstance(int year, int month) {
        CalendarMonthFragment fragment = new CalendarMonthFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_YEAR, year);
        args.putInt(ARG_MONTH, month);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        Fragment parent = getParentFragment();
        if (parent instanceof CalendarInteractionListener) {
            interactionListener = (CalendarInteractionListener) parent;
        } else {
            throw new RuntimeException("Parent fragment must implement CalendarInteractionListener");
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            int year = getArguments().getInt(ARG_YEAR);
            int month = getArguments().getInt(ARG_MONTH);
            displayedDate.set(Calendar.YEAR, year);
            displayedDate.set(Calendar.MONTH, month);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_calendar_grid, container, false);
    }




    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
        calendarView = view.findViewById(R.id.custom_calendar_view);

        // ▼▼▼ НАЧАЛО: УСТАНОВКА НАЗВАНИЯ МЕСЯЦА ▼▼▼
        TextView monthNameTextView = view.findViewById(R.id.tv_fragment_month_name);

        // Устанавливаем название месяца
        if (getArguments() != null) {
            int month = getArguments().getInt(ARG_MONTH); // Это индекс 0-11
            if (month >= 0 && month < 12) {
                // (Этот массив MONTH_NAMES_RU должен быть определен в классе)
                monthNameTextView.setText(MONTH_NAMES_RU[month]);
            }
        }
        // ▲▲▲ КОНЕЦ: УСТАНОВКА НАЗВАНИЯ МЕСЯЦА ▲▲▲

        if (interactionListener != null) {
            // Устанавливаем *начальное* состояние календаря при его создании
            calendarView.setDate(displayedDate, interactionListener.getCurrentSelectedDate());
        }

        // --- ⬇⬇⬇ Observer для обновления ВЫДЕЛЕНИЯ ⬇⬇⬇ ---
        // Добавляем Observer, который будет следить за выбранной датой в ViewModel.
        // Это заставит календарь ПЕРЕРИСОВАТЬСЯ при каждом нажатии.
        sharedViewModel.getSelectedDate().observe(getViewLifecycleOwner(), selectedDate -> {
            if (calendarView != null && selectedDate != null) {
                // Обновляем календарь, передавая ему новую ВЫБРАННУЮ дату
                calendarView.setDate(displayedDate, selectedDate);
            }
        });
        // --- ⬆⬆⬆ Конец Observer'а ⬆⬆⬆ ---

        // Этот слушатель отправляет нажатие "наверх" в EventFragment
        calendarView.setOnDateSelectedListener(date -> {
            if (interactionListener != null) {
                interactionListener.onDateChanged(date);
            }
        });

        // Этот Observer обновляет маркеры событий (он у вас уже был)
        sharedViewModel.getEventMarkers().observe(getViewLifecycleOwner(), markers -> {
            if (markers != null) {
                // ▼▼▼ ИЗМЕНЕННАЯ ЛОГИКА ▼▼▼
                // SharedPreferences prefs = requireActivity().getSharedPreferences("CalendarSettings", Context.MODE_PRIVATE);
                // boolean productionEnabled = prefs.getBoolean("production_enabled", false);
                // boolean academicEnabled = prefs.getBoolean("academic_enabled", false);
                // calendarView.setHighlightWeekends(productionEnabled || academicEnabled); // <-- ЭТА ЛОГИКА УДАЛЕНА
                calendarView.setEventDateTypes(markers);
                // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
            }
        });
    }

    @Override
    public void onDetach() {
        super.onDetach();
        interactionListener = null;
    }
}