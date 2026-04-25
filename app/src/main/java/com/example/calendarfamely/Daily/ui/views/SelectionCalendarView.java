package com.example.calendarfamely.Daily.ui.views;

import android.content.Context;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.example.calendarfamely.R;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SelectionCalendarView extends LinearLayout {
    private final Calendar displayedDate = Calendar.getInstance();
    private final Calendar today = Calendar.getInstance();
    private TextView monthYearText;
    private GridLayout calendarGrid;
    private Set<String> multiSelectedDates = new HashSet<>();
    private Set<String> taskDates = new HashSet<>();
    private static final String[] MONTHS = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };
    // VVV ИЗМЕНЕНИЕ 1: Порядок дней недели изменен, неделя начинается с Понедельника VVV
    private static final String[] WEEK_DAYS = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};

    public interface OnDateSelectedListener {
        void onDateSelected(String date);
    }

    private OnDateSelectedListener onDateSelectedListener;

    public void setOnDateSelectedListener(OnDateSelectedListener listener) {
        this.onDateSelectedListener = listener;
    }

    public Set<String> getMultiSelectedDates() {
        return multiSelectedDates;
    }

    public List<String> getSelectedDates() {
        return new ArrayList<>(multiSelectedDates);
    }

    public void setMultiSelectedDates(Set<String> dates) {
        this.multiSelectedDates = dates;
        updateCalendar();
    }

    public void setTaskDates(Set<String> dates) {
        this.taskDates = dates;
        updateCalendar();
    }

    public SelectionCalendarView(Context context) {
        super(context);
        init();
    }

    public SelectionCalendarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setOrientation(VERTICAL);

        LinearLayout headerContainer = new LinearLayout(getContext());
        headerContainer.setOrientation(VERTICAL);
        headerContainer.setPadding(0, 0, 0, (int) (12 * getResources().getDisplayMetrics().density));


        monthYearText = new TextView(getContext());
        monthYearText.setText(getMonthYearString());
        monthYearText.setTextSize(22);
        monthYearText.setGravity(Gravity.START);
        monthYearText.setTextColor(Color.WHITE);
        monthYearText.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        monthYearText.setLayoutParams(textParams);

        View whiteLine = new View(getContext());
        whiteLine.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, (int) (1 * getResources().getDisplayMetrics().density));
        lineParams.setMargins(0, (int) (8 * getResources().getDisplayMetrics().density), 0, 0);
        whiteLine.setLayoutParams(lineParams);

        headerContainer.addView(monthYearText);
        headerContainer.addView(whiteLine);
        addView(headerContainer);

        GridLayout weekGrid = new GridLayout(getContext());
        weekGrid.setColumnCount(7);
        weekGrid.setRowCount(1);
        for (String day : WEEK_DAYS) {
            TextView tv = createDayTextView(day);
            tv.setTextColor(Color.LTGRAY);
            weekGrid.addView(tv);
        }
        addView(weekGrid);

        calendarGrid = new GridLayout(getContext());
        calendarGrid.setColumnCount(7);
        calendarGrid.setRowCount(6); // Оставляем 6 рядов (как максимум)
        addView(calendarGrid);

        updateCalendar();
    }

    private String getMonthYearString() {
        int month = displayedDate.get(Calendar.MONTH);
        int year = displayedDate.get(Calendar.YEAR);
        return MONTHS[month] + " " + year;
    }

    public void updateCalendar() {
        calendarGrid.removeAllViews();

        Calendar calendar = (Calendar) displayedDate.clone();
        calendar.set(Calendar.DAY_OF_MONTH, 1);

        // VVV ИЗМЕНЕНИЕ 2: Обновлена формула для корректного расчета смещения дней VVV
        // Calendar.MONDAY = 2, Calendar.SUNDAY = 1.
        // Эта формула правильно вычисляет смещение для недели, начинающейся с понедельника.
        // (2 - 2 + 7) % 7 = 0 (для Пн)
        // (1 - 2 + 7) % 7 = 6 (для Вс)
        int firstDayOfWeek = (calendar.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7;
        // ^^^ КОНЕЦ ИЗМЕНЕНИЯ 2 ^^^

        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);

        // --- ▼▼▼ НАЧАЛО ИЗМЕНЕНИЯ 3: Дни прошлого месяца ▼▼▼ ---

        // 1. Получаем, сколько дней было в прошлом месяце
        Calendar prevMonthCal = (Calendar) displayedDate.clone();
        prevMonthCal.add(Calendar.MONTH, -1);
        int daysInPrevMonth = prevMonthCal.getActualMaximum(Calendar.DAY_OF_MONTH);

        // 2. Рисуем "серые" дни прошлого месяца
        for (int i = 0; i < firstDayOfWeek; i++) {
            // (daysInPrevMonth - firstDayOfWeek + 1) - это первый "серый" день
            int dayToShow = daysInPrevMonth - firstDayOfWeek + 1 + i;

            TextView tv = createDayTextView(String.valueOf(dayToShow));
            tv.setTextColor(Color.parseColor("#ababab")); // <--- Серый цвет
            tv.setOnClickListener(null); // <--- Не кликабельный
            tv.setBackground(null);
            calendarGrid.addView(tv);
        }
        // --- ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ 3 ▲▲▲ ---


        // 3. Рисуем дни текущего месяца (Логика почти без изменений)
        for (int day = 1; day <= daysInMonth; day++) {
            TextView tv = createDayTextView(String.valueOf(day));
            final int finalDay = day;
            tv.setOnClickListener(v -> {
                String fullDate = getFullDateForDay(finalDay);
                if (multiSelectedDates.contains(fullDate)) {
                    multiSelectedDates.remove(fullDate);
                } else {
                    multiSelectedDates.add(fullDate);
                }
                updateCalendar();
                if (onDateSelectedListener != null) {
                    onDateSelectedListener.onDateSelected(fullDate);
                }
            });

            String fullDate = getFullDateForDay(day);
            boolean isToday = (day == today.get(Calendar.DAY_OF_MONTH) && displayedDate.get(Calendar.MONTH) == today.get(Calendar.MONTH) && displayedDate.get(Calendar.YEAR) == today.get(Calendar.YEAR));
            boolean isSelected = multiSelectedDates.contains(fullDate);

            tv.setBackground(null);
            tv.setTextColor(Color.WHITE);

            if (isToday && isSelected) {
                tv.setBackgroundResource(R.drawable.daily_date_today_selected_background);
                tv.setTextColor(Color.WHITE);
            }
            else if (isToday) {
                tv.setBackgroundResource(R.drawable.daily_date_today_background);
                tv.setTextColor(Color.WHITE);
            }
            else if (isSelected) {
                tv.setBackgroundResource(R.drawable.daily_date_selection_background);
            }

            calendarGrid.addView(tv);
        }

        // --- ▼▼▼ ИЗМЕНЕНИЕ 4: Блок, рисовавший дни следующего месяца, УДАЛЕН ▼▼▼ ---
        // (Теперь календарь будет занимать 5 или 6 рядов по необходимости)
        // --- ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ 4 ▲▲▲ ---
    }

    private TextView createDayTextView(String text) {
        float density = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        int paddingPx = (int) (8 * density);
        tv.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);
        tv.setTextColor(Color.WHITE);
        tv.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
        int minSizePx = (int) (40 * density);
        tv.setMinWidth(minSizePx);
        tv.setMinHeight(minSizePx);
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f)
        );
        params.width = 0;
        params.height = minSizePx;
        tv.setLayoutParams(params);
        return tv;
    }

    public String getFullDateForDay(int day) {
        return String.format("%d-%02d-%02d", displayedDate.get(Calendar.YEAR), displayedDate.get(Calendar.MONTH) + 1, day);
    }

    public Calendar getDisplayedDate() {
        return (Calendar) displayedDate.clone();
    }
}