package com.example.calendarfamely.Daily.ui.adapters; // (Проверь свой пакет)

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.calendarfamely.Daily.ui.fragments.DailyMonthFragment;

/**
 * Адаптер для ViewPager2, который управляет DailyMonthFragment'ами.
 */
public class DailyMonthPagerAdapter extends FragmentStateAdapter {

    // Мы будем показывать "бесконечный" скролл
    // (на самом деле 200 лет, по 100 в каждую сторону)
    public static final int MAX_PAGES = 2400;
    public static final int START_POSITION = MAX_PAGES / 2;

    /**
     * @param fragment Родительский фрагмент (DailyFragment)
     */
    public DailyMonthPagerAdapter(@NonNull Fragment fragment) {
        super(fragment);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        // 'position' - это абсолютная позиция (0...2399)
        // 'START_POSITION' - это "сегодня" (1200)
        //
        // Если position = 1200, offset = 0 (Текущий месяц)
        // Если position = 1201, offset = +1 (Следующий месяц)
        // Если position = 1199, offset = -1 (Предыдущий месяц)

        int monthOffset = position - START_POSITION;
        return DailyMonthFragment.newInstance(monthOffset);
    }

    @Override
    public int getItemCount() {
        return MAX_PAGES; // "Бесконечный" скролл
    }
}