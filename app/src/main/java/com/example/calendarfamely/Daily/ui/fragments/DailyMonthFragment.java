package com.example.calendarfamely.Daily.ui.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.calendarfamely.MyApplication;
import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.example.calendarfamely.Daily.ui.views.DailyCalendarView;

import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DailyMonthFragment extends Fragment implements DailyCalendarView.OnDateSelectedListener {

    private static final String ARG_MONTH_OFFSET = "month_offset";

    private DailyCalendarView calendarView;
    private SharedViewModel sharedViewModel;
    private DailyCalendarInteractionListener interactionListener;

    private Calendar monthToDisplay;
    private int monthOffset;

    public static DailyMonthFragment newInstance(int monthOffset) {
        DailyMonthFragment fragment = new DailyMonthFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_MONTH_OFFSET, monthOffset);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (getParentFragment() instanceof DailyCalendarInteractionListener) {
            interactionListener = (DailyCalendarInteractionListener) getParentFragment();
        } else {
            throw new RuntimeException("Родительский фрагмент должен реализовывать DailyCalendarInteractionListener");
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MyApplication myApp = (MyApplication) requireActivity().getApplication();
        sharedViewModel = myApp.sharedViewModel;
        if (getArguments() != null) {
            monthOffset = getArguments().getInt(ARG_MONTH_OFFSET);
        }
        monthToDisplay = Calendar.getInstance();
        monthToDisplay.add(Calendar.MONTH, monthOffset);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_daily_month, container, false);
        calendarView = view.findViewById(R.id.daily_calendar_view_page);
        if (calendarView != null) {
            calendarView.clearCalendar();
        }
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        calendarView.setOnDateSelectedListener(this);
        calendarView.setDate(monthToDisplay, interactionListener.getCurrentSelectedDate());

        Set<String> taskDates = sharedViewModel.allTaskDates.getValue();
        calendarView.setEventDates(taskDates != null ? taskDates : new HashSet<>());

        // ИСПРАВЛЕНИЕ: Используем List<Boolean>
        Map<String, List<Boolean>> mainGoals = sharedViewModel.mainGoalsMap.getValue();
        Set<String> incomplete = sharedViewModel.incompleteSubGoalDates.getValue();
        Set<String> completed = sharedViewModel.completedSubGoalDates.getValue();

        Map<String, List<Boolean>> mainGoalsSafe = (mainGoals != null) ? mainGoals : new HashMap<>();
        Set<String> incompleteSafe = (incomplete != null) ? incomplete : new HashSet<>();
        Set<String> completedSafe = (completed != null) ? completed : new HashSet<>();

        calendarView.setWishMapData(
                mainGoalsSafe,
                incompleteSafe,
                completedSafe
        );

        calendarView.updateCalendar();
        observeViewModel();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (calendarView != null) {
            calendarView.clearCalendar();
        }
        calendarView = null;
    }

    private void observeViewModel() {
        sharedViewModel.allTaskDates.observe(getViewLifecycleOwner(), dates -> {
            if (calendarView == null) return;
            calendarView.setEventDates(dates != null ? dates : new HashSet<>());
            calendarView.updateCalendar();
        });

        sharedViewModel.mainGoalsMap.observe(getViewLifecycleOwner(), map -> {
            if (calendarView == null) return;
            updateWishMapData();
        });

        sharedViewModel.incompleteSubGoalDates.observe(getViewLifecycleOwner(), dates -> {
            if (calendarView == null) return;
            updateWishMapData();
        });

        sharedViewModel.completedSubGoalDates.observe(getViewLifecycleOwner(), dates -> {
            if (calendarView == null) return;
            updateWishMapData();
        });
    }

    private void updateWishMapData() {
        if (calendarView == null) return;

        // ИСПРАВЛЕНИЕ: Используем List<Boolean>
        Map<String, List<Boolean>> mainGoals = sharedViewModel.mainGoalsMap.getValue();
        Set<String> incomplete = sharedViewModel.incompleteSubGoalDates.getValue();
        Set<String> completed = sharedViewModel.completedSubGoalDates.getValue();

        Map<String, List<Boolean>> mainGoalsSafe = (mainGoals != null) ? mainGoals : new HashMap<>();
        Set<String> incompleteSafe = (incomplete != null) ? incomplete : new HashSet<>();
        Set<String> completedSafe = (completed != null) ? completed : new HashSet<>();

        calendarView.setWishMapData(
                mainGoalsSafe,
                incompleteSafe,
                completedSafe
        );

        calendarView.updateCalendar();
    }

    @Override
    public void onDateSelected(Calendar date) {
        interactionListener.onDateChanged(date);
    }

    @Override
    public void onDetach() {
        super.onDetach();
        interactionListener = null;
    }
}