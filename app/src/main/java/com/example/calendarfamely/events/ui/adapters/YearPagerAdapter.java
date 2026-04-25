package com.example.calendarfamely.events.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.R;
// ▼▼▼ ДОБАВЛЕНЫ ИМПОРТЫ ▼▼▼
import com.example.calendarfamely.events.ui.view.CustomCalendarView;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
// ▲▲▲ КОНЕЦ ▲▲▲

public class YearPagerAdapter extends RecyclerView.Adapter<YearPagerAdapter.YearViewHolder> {

    private final Context context;
    private final MiniMonthAdapter.OnMonthClickListener monthClickListener;
    public static final int START_YEAR = 1970; // Начальный год для отсчета

    // ▼▼▼ НОВЫЕ ПОЛЯ ДЛЯ ХРАНЕНИЯ ДАННЫХ ▼▼▼
    private Map<String, Set<CustomCalendarView.CalendarMarker>> markers = new HashMap<>();
    private boolean academicEnabled = false;
    // ▲▲▲ КОНЕЦ ▲▲▲

    public YearPagerAdapter(Context context, MiniMonthAdapter.OnMonthClickListener monthClickListener) {
        this.context = context;
        this.monthClickListener = monthClickListener;
    }

    // ▼▼▼ НОВЫЙ МЕТОД: Обновление данных и перерисовка ▼▼▼
    public void updateData(Map<String, Set<CustomCalendarView.CalendarMarker>> markers, boolean academicEnabled) {
        this.markers = (markers != null) ? markers : new HashMap<>();
        this.academicEnabled = academicEnabled;
        notifyDataSetChanged(); // Сообщаем адаптеру, что данные изменились
    }
    // ▲▲▲ КОНЕЦ ▲▲▲

    @NonNull
    @Override
    public YearViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.year_page_item, parent, false);
        return new YearViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull YearViewHolder holder, int position) {
        int year = START_YEAR + position;
        // ▼▼▼ ИЗМЕНЕНИЕ: Передаем маркеры и флаг в ViewHolder ▼▼▼
        holder.bind(year, monthClickListener, markers, academicEnabled);
    }

    @Override
    public int getItemCount() {
        // Устанавливаем 200 лет, что эквивалентно "бесконечному" скроллу (1970 - 2170)
        return 200;
    }

    static class YearViewHolder extends RecyclerView.ViewHolder {
        RecyclerView miniMonthsRecyclerView;
        MiniMonthAdapter miniMonthAdapter;

        public YearViewHolder(@NonNull View itemView) {
            super(itemView);
            miniMonthsRecyclerView = itemView.findViewById(R.id.mini_months_recycler_view_item);

            miniMonthsRecyclerView.setLayoutManager(new GridLayoutManager(itemView.getContext(), 3));

            // ▼▼▼ ВОТ ЭТА СТРОКА УБИРАЕТ СКРОЛЛ ▼▼▼
            miniMonthsRecyclerView.setNestedScrollingEnabled(false);
        }

        // ▼▼▼ ИЗМЕНЕНИЕ: Сигнатура метода bind изменилась ▼▼▼
        void bind(int year, MiniMonthAdapter.OnMonthClickListener listener, Map<String, Set<CustomCalendarView.CalendarMarker>> markers, boolean academicEnabled) {
            if (miniMonthAdapter == null) {
                // ▼▼▼ ИЗМЕНЕНИЕ: Передаем данные в конструктор адаптера ▼▼▼
                //
                //  *** ВОТ ЗДЕСЬ ИСПРАВЛЕНИЕ ОШИБКИ (бывшая строка 51) ***
                //
                miniMonthAdapter = new MiniMonthAdapter(year, listener, markers, academicEnabled);
                miniMonthsRecyclerView.setAdapter(miniMonthAdapter);
            } else {
                // ▼▼▼ ИЗМЕНЕНИЕ: Обновляем данные в существующем адаптере ▼▼▼
                miniMonthAdapter.updateData(year, markers, academicEnabled);
            }
        }
    }
}