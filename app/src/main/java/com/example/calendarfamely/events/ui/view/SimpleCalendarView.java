package com.example.calendarfamely.events.ui.view;

import android.content.Context;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.view.GestureDetectorCompat;

import com.example.calendarfamely.R;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SimpleCalendarView extends LinearLayout {

    private static class DayViewHolder {
        final FrameLayout dayView;
        final ImageView todayBackground;
        final ImageView selectionOverlay;
        final TextView dayNumber;
        final LinearLayout dotsContainer;
        final ImageView notificationDot; // <--- НОВОЕ ПОЛЕ

        DayViewHolder(View view) {
            dayView = (FrameLayout) view;
            todayBackground = view.findViewById(R.id.today_background);
            selectionOverlay = view.findViewById(R.id.selection_overlay);
            dayNumber = view.findViewById(R.id.day_number);
            dotsContainer = view.findViewById(R.id.dots_container);
            notificationDot = view.findViewById(R.id.notification_dot); // <--- Инициализация
        }
    }
    private Calendar displayedDate = Calendar.getInstance();
    private final Calendar today = Calendar.getInstance();
    private Calendar selectedDate;

    private GridLayout calendarGrid;
    private OnDateSelectedListener onDateSelectedListener;
    private OnMonthChangeListener onMonthChangeListener;

    private GestureDetectorCompat gestureDetector;
    private static final int SWIPE_THRESHOLD = 100;
    private static final int SWIPE_VELOCITY_THRESHOLD = 100;

    private static final String[] WEEK_DAYS = {"ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС"};
    private final List<DayViewHolder> dayViewHolders = new ArrayList<>();
    private final LayoutInflater inflater;

    private final Map<String, Integer> eventCounts = new HashMap<>();

    // Переменные для отслеживания жеста
    private float startX, startY;
    private final java.util.Set<String> changedDates = new java.util.HashSet<>();

    public interface OnDateSelectedListener {
        void onDateSelected(int day);
    }

    public interface OnMonthChangeListener {
        void onChangeMonth(int amount);
    }

    public void setOnDateSelectedListener(OnDateSelectedListener listener) {
        this.onDateSelectedListener = listener;
    }

    public void setOnMonthChangeListener(OnMonthChangeListener listener) {
        this.onMonthChangeListener = listener;
    }

    public void setEventCounts(Map<String, Integer> counts) {
        eventCounts.clear();
        if (counts != null) {
            eventCounts.putAll(counts);
        }
        updateCalendar();
    }

    public void setDisplayedDate(Calendar date) {
        this.displayedDate = (Calendar) date.clone();
        if (selectedDate == null) {
            selectedDate = Calendar.getInstance();
        }
        updateCalendar();
    }
    public void setChangedDates(java.util.List<String> dates) {
        changedDates.clear();
        if (dates != null) {
            changedDates.addAll(dates);
        }
        updateCalendar();
    }

    public SimpleCalendarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        this.inflater = LayoutInflater.from(context);
        selectedDate = Calendar.getInstance();
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        gestureDetector = new GestureDetectorCompat(getContext(), new CalendarGestureListener());

        GridLayout weekHeaderGrid = new GridLayout(getContext());
        weekHeaderGrid.setColumnCount(7);
        for (String day : WEEK_DAYS) {
            TextView dayText = new TextView(getContext());
            dayText.setText(day);
            dayText.setGravity(Gravity.CENTER);
            dayText.setTextColor(Color.parseColor("#CCFFFFFF"));
            dayText.setTextSize(12f);
            dayText.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
            dayText.setPadding(0, 16, 0, 16);

            GridLayout.LayoutParams param = new GridLayout.LayoutParams();
            param.width = 0;
            param.height = GridLayout.LayoutParams.WRAP_CONTENT;
            param.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            dayText.setLayoutParams(param);
            weekHeaderGrid.addView(dayText);
        }
        addView(weekHeaderGrid);

        calendarGrid = new GridLayout(getContext());
        calendarGrid.setColumnCount(7);
        addView(calendarGrid);

        for (int i = 0; i < 42; i++) {
            View dayView = inflater.inflate(R.layout.simple_calendar_day_layout, calendarGrid, false);
            GridLayout.LayoutParams gridParam = new GridLayout.LayoutParams();
            gridParam.width = 0;
            gridParam.height = dpToPx(52);
            gridParam.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            dayView.setLayoutParams(gridParam);

            calendarGrid.addView(dayView);
            dayViewHolders.add(new DayViewHolder(dayView));
        }
        updateCalendar();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        switch (ev.getAction()) {
            case MotionEvent.ACTION_DOWN:
                startX = ev.getX();
                startY = ev.getY();
                getParent().requestDisallowInterceptTouchEvent(true);
                break;

            case MotionEvent.ACTION_MOVE:
                float dx = Math.abs(ev.getX() - startX);
                float dy = Math.abs(ev.getY() - startY);

                // Если скроллим вертикально, отдаем управление родителю
                if (dy > dx) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
                break;
        }

        if (gestureDetector != null) {
            gestureDetector.onTouchEvent(ev);
        }
        return super.dispatchTouchEvent(ev);
    }

    private void resetHolder(DayViewHolder holder) {
        holder.dayView.setVisibility(View.GONE);
        holder.dayView.setOnClickListener(null);
        holder.todayBackground.setVisibility(View.GONE);
        holder.selectionOverlay.setVisibility(View.GONE);
        holder.dotsContainer.setVisibility(View.GONE);
        holder.dotsContainer.removeAllViews();
        holder.dayNumber.setTextColor(Color.WHITE);

        // Сброс красной точки
        holder.notificationDot.setVisibility(View.GONE);
    }
    private void updateCalendar() {
        Calendar cellDate = (Calendar) displayedDate.clone();
        cellDate.set(Calendar.DAY_OF_MONTH, 1);
        int daysInMonth = cellDate.getActualMaximum(Calendar.DAY_OF_MONTH);
        int firstDayOfWeek = cellDate.get(Calendar.DAY_OF_WEEK) - 2;
        if (firstDayOfWeek < 0) firstDayOfWeek = 6;
        cellDate.add(Calendar.DAY_OF_MONTH, -firstDayOfWeek);

        boolean showSixthRow = (firstDayOfWeek + daysInMonth > 35);

        int colorWhite = Color.WHITE;
        int colorTodayText = ContextCompat.getColor(getContext(), R.color.tab_color_events);
        int colorGrayDate = Color.parseColor("#E0E0E0");

        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);

        for (int i = 0; i < 42; i++) {
            DayViewHolder holder = dayViewHolders.get(i);
            resetHolder(holder);

            if (i >= 35 && !showSixthRow) {
                holder.dayView.setVisibility(View.GONE);
                cellDate.add(Calendar.DAY_OF_MONTH, 1);
                continue;
            }

            holder.dayView.setVisibility(View.VISIBLE);
            int day = cellDate.get(Calendar.DAY_OF_MONTH);
            holder.dayNumber.setText(String.valueOf(day));
            holder.dayNumber.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));

            boolean isCurrentMonth = isSameMonth(cellDate, displayedDate);

            if (isCurrentMonth) {
                boolean isToday = isSameDay(cellDate, today);
                boolean isSelected = isSameDay(cellDate, selectedDate);

                // 1. ВЫБРАНО
                if (isSelected) {
                    holder.selectionOverlay.setVisibility(View.VISIBLE);
                    holder.dayNumber.setTextColor(colorWhite);
                }

                // 2. СЕГОДНЯ
                if (isToday) {
                    holder.todayBackground.setVisibility(View.VISIBLE);
                    if (!isSelected) holder.dayNumber.setTextColor(colorTodayText);
                }

                // 3. ОБЫЧНЫЙ
                if (!isSelected && !isToday) {
                    holder.dayNumber.setTextColor(colorWhite);
                }

                String dateString = sdf.format(cellDate.getTime());

                // --- ЛОГИКА КРАСНОЙ ТОЧКИ (УВЕДОМЛЕНИЕ) ---
                if (changedDates.contains(dateString)) {
                    holder.notificationDot.setVisibility(View.VISIBLE);
                }

                // --- ЛОГИКА БЕЛЫХ ТОЧЕК (КОЛИЧЕСТВО СОБЫТИЙ) ---
                int count = eventCounts.getOrDefault(dateString, 0);
                int dotsToShow = Math.min(count, 4);

                if (dotsToShow > 0) {
                    holder.dotsContainer.setVisibility(View.VISIBLE);
                    for (int k = 0; k < dotsToShow; k++) {
                        View dot = new View(getContext());
                        int size = dpToPx(5);
                        int margin = dpToPx(1);
                        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
                        params.setMargins(margin, 0, margin, 0);
                        dot.setLayoutParams(params);
                        dot.setBackgroundResource(R.drawable.circle_white);

                        // Точки всегда белые
                        android.graphics.drawable.GradientDrawable dotBg = (android.graphics.drawable.GradientDrawable) dot.getBackground().mutate();
                        dotBg.setColor(colorWhite);

                        holder.dotsContainer.addView(dot);
                    }
                }

                final int dayToSelect = day;
                holder.dayView.setOnClickListener(v -> {
                    selectedDate = (Calendar) displayedDate.clone();
                    selectedDate.set(Calendar.DAY_OF_MONTH, dayToSelect);
                    if (onDateSelectedListener != null) {
                        onDateSelectedListener.onDateSelected(dayToSelect);
                    }
                    updateCalendar();
                });

            } else {
                // Чужой месяц
                holder.dayNumber.setTextColor(colorGrayDate);
                holder.dayView.setOnClickListener(null);
            }

            cellDate.add(Calendar.DAY_OF_MONTH, 1);
        }
    }
    private boolean isSameMonth(Calendar c1, Calendar c2) {
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
                c1.get(Calendar.MONTH) == c2.get(Calendar.MONTH);
    }

    private boolean isSameDay(Calendar c1, Calendar c2) {
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
                c1.get(Calendar.MONTH) == c2.get(Calendar.MONTH) &&
                c1.get(Calendar.DAY_OF_MONTH) == c2.get(Calendar.DAY_OF_MONTH);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getContext().getResources().getDisplayMetrics().density);
    }

    private class CalendarGestureListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDown(@NonNull MotionEvent e) { return true; }

        @Override
        public boolean onFling(@NonNull MotionEvent e1, @NonNull MotionEvent e2, float velocityX, float velocityY) {
            try {
                float diffY = e2.getY() - e1.getY();
                float diffX = e2.getX() - e1.getX();
                if (Math.abs(diffX) > Math.abs(diffY)) {
                    if (Math.abs(diffX) > SWIPE_THRESHOLD && Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                        // ИСПРАВЛЕННАЯ ЛОГИКА ЗДЕСЬ
                        if (diffX > 0) {
                            if (onMonthChangeListener != null) onMonthChangeListener.onChangeMonth(-1);
                        } else {
                            if (onMonthChangeListener != null) onMonthChangeListener.onChangeMonth(1);
                        }
                        return true;
                    }
                }
            } catch (Exception exception) { exception.printStackTrace(); }
            return false;
        }
    }
}