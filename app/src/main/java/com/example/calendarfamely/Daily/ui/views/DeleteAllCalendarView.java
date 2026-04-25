package com.example.calendarfamely.Daily.ui.views;

import android.content.Context;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.calendarfamely.R;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Стабильная версия календаря для множественного выбора дат для удаления.
 * ОБНОВЛЕНО: Использует унифицированный макет daily_calendar_day_layout.
 */
public class DeleteAllCalendarView extends LinearLayout {
    private final Calendar displayedDate = Calendar.getInstance();
    private final Calendar today = Calendar.getInstance();
    private TextView monthYearText;
    private GridLayout calendarGrid;
    private final Set<String> multiSelectedDates = new HashSet<>();
    private Set<String> taskDates = new HashSet<>();

    private static final String[] MONTHS = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };
    private static final String[] WEEK_DAYS = {"Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб"};

    public interface OnSelectionChangedListener {
        void onSelectionChanged(Set<String> selectedDates);
    }
    private OnSelectionChangedListener onSelectionChangedListener;

    public void setOnSelectionChangedListener(OnSelectionChangedListener listener) {
        this.onSelectionChangedListener = listener;
    }

    public DeleteAllCalendarView(Context context) {
        super(context);
        init();
    }

    public DeleteAllCalendarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public void setTaskDates(Set<String> dates) {
        this.taskDates = dates;
        updateCalendar();
    }

    public Set<String> getSelectedDates() {
        return multiSelectedDates;
    }

    public void clearSelection() {
        multiSelectedDates.clear();
        updateCalendar();
        if (onSelectionChangedListener != null) {
            onSelectionChangedListener.onSelectionChanged(multiSelectedDates);
        }
    }

    private int getColor(int resId) {
        return ResourcesCompat.getColor(getResources(), resId, null);
    }

    private void init() {
        setOrientation(VERTICAL);

        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        Button prevButton = createNavButton("<", v -> navigateMonth(-1));
        monthYearText = createMonthYearTextView();
        Button nextButton = createNavButton(">", v -> navigateMonth(1));

        header.addView(prevButton);
        header.addView(monthYearText);
        header.addView(nextButton);
        addView(header);

        // Дни недели
        GridLayout weekGrid = new GridLayout(getContext());
        weekGrid.setColumnCount(7);
        weekGrid.setRowCount(1);
        for (String day : WEEK_DAYS) {
            TextView tv = createDayTextView(day);
            tv.setTextColor(getColor(R.color.text_dark_gray));
            weekGrid.addView(tv);
        }
        addView(weekGrid);

        // Календарная сетка
        calendarGrid = new GridLayout(getContext());
        calendarGrid.setColumnCount(7);
        calendarGrid.setRowCount(6);
        // Отключаем обрезку
        calendarGrid.setClipChildren(false);
        calendarGrid.setClipToPadding(false);
        addView(calendarGrid);

        updateCalendar();
    }

    private Button createNavButton(String text, OnClickListener listener) {
        Button button = new Button(getContext());
        button.setText(text);
        button.setBackground(null);
        button.setTextColor(getColor(R.color.text_dark));
        button.setOnClickListener(listener);
        return button;
    }

    private TextView createMonthYearTextView() {
        TextView tv = new TextView(getContext());
        tv.setText(getMonthYearString());
        tv.setTextSize(18);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(getColor(R.color.text_dark));
        tv.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        tv.setLayoutParams(params);
        return tv;
    }

    private void navigateMonth(int amount) {
        displayedDate.add(Calendar.MONTH, amount);
        monthYearText.setText(getMonthYearString());
        updateCalendar();
    }

    private String getMonthYearString() {
        int month = displayedDate.get(Calendar.MONTH);
        int year = displayedDate.get(Calendar.YEAR);
        return MONTHS[month] + " " + year;
    }

    public void updateCalendar() {
        calendarGrid.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(getContext());

        Calendar calendar = (Calendar) displayedDate.clone();
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        int firstDayOfWeek = (calendar.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7;
        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);

        // Пустые дни
        for (int i = 0; i < firstDayOfWeek; i++) {
            // Используем пустой View для заполнения
            View empty = new View(getContext());
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f),
                    GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f));
            params.width = 0;
            // Можно поставить фиксированную высоту для пустых ячеек или использовать макет
            params.height = 100; // Примерно
            empty.setLayoutParams(params);
            calendarGrid.addView(empty);
        }

        // Дни месяца
        for (int day = 1; day <= daysInMonth; day++) {
            // --- "Надуваем" XML ---
            FrameLayout cell = (FrameLayout) inflater.inflate(R.layout.daily_calendar_day_layout, calendarGrid, false);
            cell.setClipChildren(false);
            cell.setClipToPadding(false);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f),
                    GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f));
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT; // Квадрат
            cell.setLayoutParams(params);

            // Находим Views
            TextView tv = cell.findViewById(R.id.day_number);
            ImageView todayBg = cell.findViewById(R.id.today_background);
            ImageView selectionOverlay = cell.findViewById(R.id.selection_overlay);

            // Скрываем ненужные маркеры
            View mp = cell.findViewById(R.id.marker_production); if(mp!=null) mp.setVisibility(GONE);
            View ma = cell.findViewById(R.id.marker_academic); if(ma!=null) ma.setVisibility(GONE);
            View cm = cell.findViewById(R.id.category_marker_container); if(cm!=null) cm.setVisibility(GONE);

            tv.setText(String.valueOf(day));

            final String fullDate = getFullDateForDay(day);

            boolean isToday = (day == today.get(Calendar.DAY_OF_MONTH) &&
                    displayedDate.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
                    displayedDate.get(Calendar.YEAR) == today.get(Calendar.YEAR));
            boolean isSelected = multiSelectedDates.contains(fullDate);
            boolean hasTask = taskDates.contains(fullDate);

            // Базовый цвет
            tv.setTextColor(getColor(R.color.text_dark));
            todayBg.setVisibility(GONE);
            selectionOverlay.setVisibility(GONE);

            // Логика стилей (Матрешка)
            if (isToday) {
                // Включаем слой "Сегодня"
                todayBg.setImageResource(R.drawable.circle_today_daily);
                todayBg.setVisibility(VISIBLE);
                // Текст на синем фоне - белый
                tv.setTextColor(Color.WHITE);
            }

            if (isSelected) {
                // Включаем слой "Выбрано"
                selectionOverlay.setVisibility(VISIBLE);
            } else if (!isToday) {
                // Если не выбрано и не сегодня -> проверяем задачи
                if (hasTask) {
                    tv.setTextColor(getColor(R.color.tab_color_daily));
                } else {
                    tv.setTextColor(getColor(R.color.text_dark_gray));
                }
            }

            // Кликер
            if (hasTask) {
                cell.setOnClickListener(v -> {
                    if (multiSelectedDates.contains(fullDate)) {
                        multiSelectedDates.remove(fullDate);
                    } else {
                        multiSelectedDates.add(fullDate);
                    }
                    updateCalendar(); // Перерисовка
                    if (onSelectionChangedListener != null) {
                        onSelectionChangedListener.onSelectionChanged(multiSelectedDates);
                    }
                });
            } else {
                cell.setOnClickListener(v -> Toast.makeText(getContext(), "Выберите дату с задачами", Toast.LENGTH_SHORT).show());
            }

            calendarGrid.addView(cell);
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    // Для шапки дней недели оставляем простой TextView (можно без квадратов)
    private TextView createDayTextView(String text) {
        float density = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        int paddingPx = (int) (8 * density);
        tv.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);
        tv.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));

        int minSizePx = (int) (40 * density);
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
        return String.format(Locale.US, "%d-%02d-%02d", displayedDate.get(Calendar.YEAR), displayedDate.get(Calendar.MONTH) + 1, day);
    }
}