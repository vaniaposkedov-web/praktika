package com.example.calendarfamely;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

public class TaskHistoryActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private ImageView ivExit;
    private TaskHistoryPagerAdapter pagerAdapter;

    // Названия для наших табов
    private final String[] tabTitles = new String[]{"Задачи Мне", "Задачи От меня"};


    
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_history);

        // 1. Находим View
        ivExit = findViewById(R.id.iv_exit);
        viewPager = findViewById(R.id.task_history_view_pager);
        tabLayout = findViewById(R.id.task_history_tab_layout);

        // 2. Настраиваем слушатель кнопки "Назад"
        ivExit.setOnClickListener(v -> finish());

        // 3. Создаем и устанавливаем Адаптер для ViewPager
        pagerAdapter = new TaskHistoryPagerAdapter(this);
        viewPager.setAdapter(pagerAdapter);

        // 4. Связываем TabLayout и ViewPager
        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> tab.setText(tabTitles[position])
        ).attach();

        // ▼▼▼ ДИЗАЙН ТАБОВ: Исправленная логика ▼▼▼

        // Убираем стандартную нижнюю полоску-индикатор
        tabLayout.setSelectedTabIndicator(null);

        // Устанавливаем цвета текста (этот метод есть у TabLayout)
        tabLayout.setTabTextColors(androidx.core.content.ContextCompat.getColorStateList(this, R.color.selector_tab_text_color));

        // Применяем фон и отступы к самим вкладкам.
        // TabLayout хранит вкладки внутри контейнера SlidingTabStrip (первый ребенок).
        if (tabLayout.getChildCount() > 0) {
            android.view.ViewGroup slidingTabStrip = (android.view.ViewGroup) tabLayout.getChildAt(0);

            // Проходимся по всем дочерним элементам (самим табам)
            for (int i = 0; i < slidingTabStrip.getChildCount(); i++) {
                android.view.View tabView = slidingTabStrip.getChildAt(i);

                // Устанавливаем наш селектор фона (с анимацией fade)
                tabView.setBackground(androidx.core.content.ContextCompat.getDrawable(this, R.drawable.selector_tab_task_history));

                // Устанавливаем отступы: Слева и Справа по 4dp
                android.view.ViewGroup.MarginLayoutParams params = (android.view.ViewGroup.MarginLayoutParams) tabView.getLayoutParams();
                int margin = (int) (4 * getResources().getDisplayMetrics().density);
                params.setMargins(margin, 0, margin, 0);
                tabView.requestLayout();
            }
        }
        // ▲▲▲ КОНЕЦ НАСТРОЙКИ ДИЗАЙНА ▲▲▲
    }}