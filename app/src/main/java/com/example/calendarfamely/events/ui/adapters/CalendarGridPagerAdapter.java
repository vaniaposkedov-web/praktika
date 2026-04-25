package com.example.calendarfamely.events.ui.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import com.example.calendarfamely.events.ui.CalendarGridFragment;
import java.util.Calendar;

public class CalendarGridPagerAdapter extends FragmentStateAdapter {

    public static final int START_POSITION = Integer.MAX_VALUE / 2;

    public CalendarGridPagerAdapter(@NonNull Fragment fragment) {
        super(fragment);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.MONTH, position - START_POSITION);
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        return CalendarGridFragment.newInstance(year, month);
    }

    @Override
    public int getItemCount() {
        return Integer.MAX_VALUE;
    }
}