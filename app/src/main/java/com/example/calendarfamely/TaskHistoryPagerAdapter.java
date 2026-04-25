package com.example.calendarfamely;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class TaskHistoryPagerAdapter extends FragmentStateAdapter {

    // Принимаем Activity в конструкторе
    public TaskHistoryPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        // В зависимости от позиции, возвращаем нужный Фрагмент
        switch (position) {
            case 0:
                // Таб "Задачи Мне" (Создадим в Этапе 3)
                return new MyTasksHistoryFragment();
            case 1:
                // Таб "Задачи От меня" (Создадим в Этапе 3)
                return new AssignedTasksHistoryFragment();
            default:
                return new MyTasksHistoryFragment(); // По умолчанию
        }
    }

    @Override
    public int getItemCount() {
        // У нас всего два таба
        return 2;
    }
}