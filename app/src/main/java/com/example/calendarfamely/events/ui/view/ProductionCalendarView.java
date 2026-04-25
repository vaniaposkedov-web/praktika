package com.example.calendarfamely.events.ui.view;

import android.content.Context;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import com.example.calendarfamely.R;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ProductionCalendarView extends LinearLayout {
    private Calendar displayedDate = Calendar.getInstance();
    private final Calendar today = Calendar.getInstance();
    private TextView monthYearText;
    private GridLayout calendarGrid;
    private int selectedDay = -1;
    private OnDateSelectedListener onDateSelectedListener;
    private Map<String, Set<String>> eventDateTypes = new HashMap<>();
    private Animation shakeAnimation;

    private static final String[] MONTHS = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };
    private static final String[] WEEK_DAYS = {"пн", "вт", "ср", "чт", "пт", "сб", "вс"};

    public interface OnDateSelectedListener {
        void onDateSelected(String date);
    }

    public void setOnDateSelectedListener(OnDateSelectedListener listener) {
        this.onDateSelectedListener = listener;
    }

    public ProductionCalendarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
        selectedDay = today.get(Calendar.DAY_OF_MONTH);
    }

    public void setEventDateTypes(Map<String, Set<String>> dateTypes) {
        this.eventDateTypes = dateTypes;
        updateCalendar();
    }

    private void init() {
        setOrientation(VERTICAL);
        shakeAnimation = AnimationUtils.loadAnimation(getContext(), R.anim.shake_animation);

        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        int paddingHorizontal = dpToPx(8);
        int paddingVertical = dpToPx(8);
        header.setPadding(paddingHorizontal, paddingVertical, paddingHorizontal, paddingVertical);

        Button prevButton = new Button(getContext());
        prevButton.setText("<");
        prevButton.setBackground(null);
        prevButton.setTextColor(Color.WHITE);
        prevButton.setTextSize(20);
        prevButton.setOnClickListener(v -> {
            displayedDate.add(Calendar.MONTH, -1);
            selectedDay = isSameMonthAndYear(displayedDate, today) ? today.get(Calendar.DAY_OF_MONTH) : 1;
            updateCalendar();
        });

        monthYearText = new TextView(getContext());
        monthYearText.setText(getMonthYearString());
        monthYearText.setTextSize(18);
        monthYearText.setGravity(Gravity.CENTER);
        monthYearText.setTextColor(Color.WHITE);
        monthYearText.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        monthYearText.setLayoutParams(params);

        Button nextButton = new Button(getContext());
        nextButton.setText(">");
        nextButton.setBackground(null);
        nextButton.setTextColor(Color.WHITE);
        nextButton.setTextSize(20);
        nextButton.setOnClickListener(v -> {
            displayedDate.add(Calendar.MONTH, 1);
            selectedDay = isSameMonthAndYear(displayedDate, today) ? today.get(Calendar.DAY_OF_MONTH) : 1;
            updateCalendar();
        });

        header.addView(prevButton);
        header.addView(monthYearText);
        header.addView(nextButton);
        addView(header);

        GridLayout weekHeaderGrid = new GridLayout(getContext());
        weekHeaderGrid.setColumnCount(7);
        for (String day : WEEK_DAYS) {
            TextView dayText = new TextView(getContext());
            dayText.setText(day);
            dayText.setGravity(Gravity.CENTER);

            if (day.equals("сб") || day.equals("вс")) {
                dayText.setTextColor(ContextCompat.getColor(getContext(), R.color.error_red));
            } else {
                dayText.setTextColor(Color.WHITE);
            }

            dayText.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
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

        updateCalendar();
    }

    private void updateCalendar() {
        calendarGrid.removeAllViews();
        monthYearText.setText(getMonthYearString());

        Calendar cal = (Calendar) displayedDate.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        int firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 2;
        if (firstDayOfWeek < 0) firstDayOfWeek = 6;
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        for (int i = 0; i < firstDayOfWeek; i++) {
            TextView empty = new TextView(getContext());
            GridLayout.LayoutParams param = new GridLayout.LayoutParams();
            param.width = 0;
            param.height = dpToPx(40);
            param.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            empty.setLayoutParams(param);
            calendarGrid.addView(empty);
        }

        LayoutInflater inflater = LayoutInflater.from(getContext());

        for (int day = 1; day <= daysInMonth; day++) {
            FrameLayout dayView = (FrameLayout) inflater.inflate(R.layout.calendar_day_layout, calendarGrid, false);
            TextView dayNumber = dayView.findViewById(R.id.day_number);
            ImageView markerProduction = dayView.findViewById(R.id.marker_production);

            dayView.findViewById(R.id.marker_academic).setVisibility(View.GONE);
            markerProduction.setVisibility(View.GONE);
            markerProduction.clearAnimation();

            dayNumber.setText(String.valueOf(day));

            String dateKey = String.format(Locale.getDefault(), "%04d-%02d-%02d",
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, day);

            boolean isToday = isSameMonthAndYear(cal, today) && day == today.get(Calendar.DAY_OF_MONTH);
            boolean isSelected = day == selectedDay;

            if (isToday) {
                dayView.setBackgroundResource(R.drawable.circle_today);
            } else if (isSelected) {
                dayView.setBackgroundResource(R.drawable.circle_selected);
            } else {
                dayView.setBackground(null);
            }

            if (eventDateTypes.containsKey(dateKey)) {
                Set<String> types = eventDateTypes.get(dateKey);
                if (types != null) {
                    for (String type : types) {
                        if (type.startsWith("production_")) {
                            markerProduction.setVisibility(View.VISIBLE);
                            markerProduction.startAnimation(shakeAnimation);
                            break;
                        }
                    }
                }
            }

            GridLayout.LayoutParams param = new GridLayout.LayoutParams();
            param.width = 0;
            param.height = dpToPx(40);
            param.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            dayView.setLayoutParams(param);

            final int finalDay = day;
            dayView.setOnClickListener(v -> {
                selectedDay = finalDay;
                if (onDateSelectedListener != null) {
                    onDateSelectedListener.onDateSelected(getSelectedFullDate());
                }
                updateCalendar();
            });
            calendarGrid.addView(dayView);
        }
    }

    public String getSelectedFullDate() {
        if (selectedDay == -1) return null;
        int month = displayedDate.get(Calendar.MONTH) + 1;
        int year = displayedDate.get(Calendar.YEAR);
        return String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month, selectedDay);
    }

    private boolean isSameMonthAndYear(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH);
    }

    private String getMonthYearString() {
        int month = displayedDate.get(Calendar.MONTH);
        int year = displayedDate.get(Calendar.YEAR);
        return MONTHS[month] + " " + year;
    }

    private int dpToPx(int dp) {
        float density = getContext().getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}