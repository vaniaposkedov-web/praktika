package com.example.calendarfamely.Daily.ui.fragments; // (Проверь свой пакет)

import java.util.Calendar;

/**
 * Интерфейс для общения между DailyMonthFragment (страницей)
 * и DailyFragment (хостом ViewPager2).
 */
public interface DailyCalendarInteractionListener {

    /**
     * Вызывается, когда пользователь кликает на дату в DailyCalendarView.
     * @param newDate Новая выбранная дата.
     */
    void onDateChanged(Calendar newDate);

    /**
     * Запрашивает у DailyFragment текущую выбранную дату.
     * @return Текущая выбранная дата.
     */
    Calendar getCurrentSelectedDate();
}