package com.example.calendarfamely;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.calendarfamely.Daily.ui.fragments.DailyFragment;
import com.example.calendarfamely.events.ui.EventFragment;

import java.util.ArrayList;
import java.util.List;

public class ViewPagerAdapter extends FragmentStateAdapter {
    private final List<Fragment> fragments = new ArrayList<>();

    public ViewPagerAdapter(FragmentActivity fa) {
        super(fa);
        fragments.add(new EventFragment());
        fragments.add(new DailyFragment());
        fragments.add(new ProfileFragment());
    }

    public void addFragment(Fragment fragment) {
        fragments.add(fragment);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return fragments.get(position);
    }

    @Override
    public int getItemCount() {
        return fragments.size();
    }
}
