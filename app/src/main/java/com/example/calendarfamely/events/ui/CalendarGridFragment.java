package com.example.calendarfamely.events.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.example.calendarfamely.events.ui.view.CustomCalendarView;
import java.util.Calendar;

public class CalendarGridFragment extends Fragment {

    private static final String ARG_YEAR = "year";
    private static final String ARG_MONTH = "month";

    private CustomCalendarView calendarView;
    private SharedViewModel sharedViewModel;
    private final Calendar displayedDate = Calendar.getInstance();

    // ▼▼▼ ИЗМЕНЕНИЕ: Интерфейс теперь работает с полным объектом Calendar ▼▼▼
    private OnDateClickListener dateClickListener;

    public interface OnDateClickListener {
        void onDateClicked(Calendar date);
    }
    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЙ ▲▲▲

    public static CalendarGridFragment newInstance(int year, int month) {
        CalendarGridFragment fragment = new CalendarGridFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_YEAR, year);
        args.putInt(ARG_MONTH, month);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (getParentFragment() instanceof OnDateClickListener) {
            dateClickListener = (OnDateClickListener) getParentFragment();
        } else {
            // Если вы решите удалить этот файл, этот код не понадобится.
            // Если нет, убедитесь, что родитель (EventFragment) реализует этот интерфейс.
            throw new RuntimeException("Parent fragment must implement OnDateClickListener");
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
        // Убедитесь, что макет fragment_calendar_grid содержит только CustomCalendarView
        return inflater.inflate(R.layout.fragment_calendar_grid, container, false);
    }




    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
        calendarView = view.findViewById(R.id.custom_calendar_view);

        // ▼▼▼ КЛЮЧЕВОЕ ИЗМЕНЕНИЕ: Используем SharedViewModel для установки состояния ▼▼▼
        sharedViewModel.getSelectedDate().observe(getViewLifecycleOwner(), selectedDate -> {
            if (calendarView != null && selectedDate != null) {
                // Используем правильный метод setDate, который ожидает 2 аргумента Calendar
                calendarView.setDate(displayedDate, selectedDate);
            }
        });

        // Слушатель теперь получает полный объект Calendar
        calendarView.setOnDateSelectedListener(date -> {
            if (dateClickListener != null) {
                dateClickListener.onDateClicked(date);
            }
        });
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЙ ▲▲▲

        sharedViewModel.getEventMarkers().observe(getViewLifecycleOwner(), markers -> {
            if (markers != null) {
                // ▼▼▼ ИЗМЕНЕНИЕ: Эта часть кода УДАЛЕНА, так как метод setHighlightWeekends() больше не существует ▼▼▼
                // SharedPreferences prefs = requireActivity().getSharedPreferences("CalendarSettings", Context.MODE_PRIVATE);
                // boolean productionEnabled = prefs.getBoolean("production_enabled", false);
                // boolean academicEnabled = prefs.getBoolean("academic_enabled", false);
                // calendarView.setHighlightWeekends(productionEnabled || academicEnabled);
                // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
                calendarView.setEventDateTypes(markers);
            }
        });
    }
    @Override
    public void onDetach() {
        super.onDetach();
        dateClickListener = null;
    }
}