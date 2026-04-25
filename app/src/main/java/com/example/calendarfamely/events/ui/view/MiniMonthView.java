package com.example.calendarfamely.events.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.calendarfamely.R;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MiniMonthView extends View {

    private Paint monthNamePaint;
    private Paint dayOfWeekPaint;
    private Paint dayNumberPaint;
    private Paint todayTextPaint;
    private Paint todayCirclePaint;
    private Paint highlightedMonthNamePaint;
    private Paint highlightedDayNumberPaint;

    // ▼▼▼ PAINTS ДЛЯ ЦВЕТОВ ▼▼▼
    private Paint academicPaint;
    private Paint weekendPaint;
    private Paint otherMonthPaint;
    private int academicColor = 0;
    private int weekendColor = 0;
    private int otherMonthColor = 0;
    private int tabColor = 0; // <-- Новое поле для хранения цвета вкладки
    // ▲▲▲

    private float largeDayNumberTextSize;
    private float smallDayNumberTextSize;

    private int year;
    private int month;
    private boolean isCurrent = false;

    private final Calendar calendar = Calendar.getInstance();
    private final Calendar todayCalendar = Calendar.getInstance();

    private Map<String, Set<CustomCalendarView.CalendarMarker>> markers = new HashMap<>();
    private boolean academicEnabled = false;

    private float cellWidth;
    private float cellHeight;

    private static final String[] FULL_MONTH_NAMES = {"Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"};
    private static final String[] DAY_OF_WEEK_INITIALS = {"ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС"};

    public MiniMonthView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        Typeface comfortaaBold = ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold);
        // Сохраняем цвет в поле класса
        tabColor = ContextCompat.getColor(getContext(), R.color.tab_color_events);

        monthNamePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        monthNamePaint.setColor(Color.WHITE);
        monthNamePaint.setTextAlign(Paint.Align.CENTER);
        monthNamePaint.setTypeface(comfortaaBold);

        highlightedMonthNamePaint = new Paint(monthNamePaint);
        highlightedMonthNamePaint.setColor(tabColor);

        dayOfWeekPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dayOfWeekPaint.setColor(Color.WHITE);
        dayOfWeekPaint.setAlpha(255);
        dayOfWeekPaint.setTextAlign(Paint.Align.CENTER);
        dayOfWeekPaint.setTypeface(comfortaaBold);

        dayNumberPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dayNumberPaint.setColor(Color.WHITE);
        dayNumberPaint.setTextAlign(Paint.Align.CENTER);
        dayNumberPaint.setTypeface(comfortaaBold);

        // Инициализация цветов
        try {
            academicColor = Color.parseColor("#34C924");
        } catch (Exception e) {
            academicColor = Color.GREEN;
        }
        weekendColor = ContextCompat.getColor(getContext(), R.color.calendar_weekend_red);
        otherMonthColor = Color.parseColor("#ababab");

        highlightedDayNumberPaint = new Paint(dayNumberPaint);
        highlightedDayNumberPaint.setColor(tabColor);

        academicPaint = new Paint(dayNumberPaint);
        academicPaint.setColor(academicColor);

        weekendPaint = new Paint(dayNumberPaint);
        weekendPaint.setColor(weekendColor);

        otherMonthPaint = new Paint(dayNumberPaint);
        otherMonthPaint.setColor(otherMonthColor);

        todayCirclePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        todayCirclePaint.setColor(tabColor);
        todayCirclePaint.setStyle(Paint.Style.FILL);

        todayTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        todayTextPaint.setColor(Color.WHITE);
        todayTextPaint.setTextAlign(Paint.Align.CENTER);
        todayTextPaint.setTypeface(comfortaaBold);
    }

    public void setDate(int year, int month, Map<String, Set<CustomCalendarView.CalendarMarker>> markers, boolean academicEnabled) {
        this.year = year;
        this.month = month;
        this.markers = (markers != null) ? markers : new HashMap<>();
        this.academicEnabled = academicEnabled;
        invalidate();
    }

    public void setCurrent(boolean isCurrent) {
        this.isCurrent = isCurrent;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = (int) (width * 1.15f);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        cellWidth = (float) w / 7;
        cellHeight = (float) h / 8;

        float monthTextSize = cellHeight * 0.9f;
        float dayOfWeekTextSize = cellWidth * 0.48f;

        largeDayNumberTextSize = cellWidth * 0.6f;
        smallDayNumberTextSize = largeDayNumberTextSize * 0.85f;

        monthNamePaint.setTextSize(monthTextSize);
        highlightedMonthNamePaint.setTextSize(monthTextSize);
        dayOfWeekPaint.setTextSize(dayOfWeekTextSize);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (year == 0) return;

        // 1. Рисуем название месяца
        Paint currentMonthPaint = isCurrent ? highlightedMonthNamePaint : monthNamePaint;
        String monthName = FULL_MONTH_NAMES[month];
        float maxTextSize = cellHeight * 0.9f;
        currentMonthPaint.setTextSize(maxTextSize);
        float availableWidth = getWidth() - (cellWidth * 0.5f);
        float textWidth = currentMonthPaint.measureText(monthName);
        if (textWidth > availableWidth) {
            float newSize = (availableWidth / textWidth) * maxTextSize;
            currentMonthPaint.setTextSize(newSize);
        }
        float monthTextCenterY = cellHeight / 2 - (currentMonthPaint.descent() + currentMonthPaint.ascent()) / 2;
        canvas.drawText(monthName, getWidth() / 2f, monthTextCenterY, currentMonthPaint);


        // 2. Рисуем заголовки дней недели
        float dayOfWeekCenterY = cellHeight * 1.5f - (dayOfWeekPaint.descent() + dayOfWeekPaint.ascent()) / 2;
        for (int i = 0; i < DAY_OF_WEEK_INITIALS.length; i++) {
            float x = cellWidth * (i + 0.5f);
            if (i == 5 || i == 6) {
                dayOfWeekPaint.setColor(weekendColor);
            } else {
                // ▼▼▼ ИЗМЕНЕНИЕ: Если это текущий месяц (светлый фон), делаем текст синим ▼▼▼
                if (isCurrent) {
                    dayOfWeekPaint.setColor(tabColor);
                } else {
                    dayOfWeekPaint.setColor(Color.WHITE);
                }
                // ▲▲▲
            }
            canvas.drawText(DAY_OF_WEEK_INITIALS[i], x, dayOfWeekCenterY, dayOfWeekPaint);
        }

        // 3. Рисуем числа (Итератор)
        calendar.set(year, month, 1);
        int firstDayOfWeek = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7; // 0=Пн

        // Расчет необходимости 6-го ряда
        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        boolean hideSixthRow = (firstDayOfWeek + daysInMonth <= 35);

        // Создаем итератор
        Calendar dayIterator = (Calendar) calendar.clone();
        dayIterator.add(Calendar.DAY_OF_MONTH, -firstDayOfWeek);

        for (int row = 0; row < 6; row++) {
            if (row == 5 && hideSixthRow) {
                break;
            }

            float currentTextSize = (row < 2) ? largeDayNumberTextSize : smallDayNumberTextSize;
            dayNumberPaint.setTextSize(currentTextSize);
            highlightedDayNumberPaint.setTextSize(currentTextSize);
            todayTextPaint.setTextSize(currentTextSize);
            academicPaint.setTextSize(currentTextSize);
            weekendPaint.setTextSize(currentTextSize);
            otherMonthPaint.setTextSize(currentTextSize);

            for (int col = 0; col < 7; col++) {
                int day = dayIterator.get(Calendar.DAY_OF_MONTH);
                int currentMonth = dayIterator.get(Calendar.MONTH);
                int currentYear = dayIterator.get(Calendar.YEAR);

                float x = cellWidth * (col + 0.5f);
                float cellCenterY = cellHeight * (row + 2.5f);
                float textBaselineY = cellCenterY - (dayNumberPaint.descent() + dayNumberPaint.ascent()) / 2;

                boolean isThisMonth = (currentMonth == month && currentYear == year);

                if (isThisMonth) {
                    boolean isToday = (day == todayCalendar.get(Calendar.DAY_OF_MONTH) &&
                            currentMonth == todayCalendar.get(Calendar.MONTH) &&
                            currentYear == todayCalendar.get(Calendar.YEAR));

                    boolean isWeekend = (col == 5 || col == 6);
                    int customDateColor = 0;

                    if (academicEnabled && markers != null) {
                        String dateKey = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, day);
                        if (markers.containsKey(dateKey)) {
                            Set<CustomCalendarView.CalendarMarker> dayMarkers = markers.get(dateKey);
                            if (dayMarkers != null) {
                                for (CustomCalendarView.CalendarMarker marker : dayMarkers) {
                                    if ("date_color".equals(marker.type)) {
                                        customDateColor = academicColor;
                                        break;
                                    }
                                }
                            }
                        }
                    }

                    if (isToday) {
                        float circleRadius = Math.min(cellWidth, cellHeight) / 2.3f;
                        canvas.drawCircle(x, cellCenterY, circleRadius, todayCirclePaint);
                        canvas.drawText(String.valueOf(day), x, textBaselineY, todayTextPaint);
                    } else {
                        Paint currentDayPaint;
                        if (isWeekend) {
                            currentDayPaint = weekendPaint;
                        } else if (customDateColor != 0) {
                            currentDayPaint = academicPaint;
                        } else {
                            currentDayPaint = isCurrent ? highlightedDayNumberPaint : dayNumberPaint;
                        }
                        canvas.drawText(String.valueOf(day), x, textBaselineY, currentDayPaint);
                    }

                } else {
                    canvas.drawText(String.valueOf(day), x, textBaselineY, otherMonthPaint);
                }

                dayIterator.add(Calendar.DAY_OF_MONTH, 1);
            }
        }
    }
}