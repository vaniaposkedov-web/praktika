package com.example.calendarfamely.events.ui.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.R;
import java.util.Calendar;
import java.util.List;
// ▼▼▼ ДОБАВЛЕНЫ ИМПОРТЫ ▼▼▼
import com.example.calendarfamely.events.ui.view.CustomCalendarView;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
// ▲▲▲ КОНЕЦ ▲▲▲

public class YearAdapter extends RecyclerView.Adapter<YearAdapter.ViewHolder> {
    private final List<Integer> years;
    private final MiniMonthAdapter.OnMonthClickListener monthClickListener;
    private final int currentYear;

    // ▼▼▼ НОВЫЕ ПОЛЯ ДЛЯ ХРАНЕНИЯ ДАННЫХ ▼▼▼
    private Map<String, Set<CustomCalendarView.CalendarMarker>> markers = new HashMap<>();
    private boolean academicEnabled = false;
    // ▲▲▲ КОНЕЦ ▲▲▲

    public YearAdapter(List<Integer> years, MiniMonthAdapter.OnMonthClickListener listener) {
        this.years = years;
        this.monthClickListener = listener;
        // Get current year once
        this.currentYear = Calendar.getInstance().get(Calendar.YEAR);
    }

    // ▼▼▼ НОВЫЙ МЕТОД: Обновление данных и перерисовка ▼▼▼
    public void updateData(Map<String, Set<CustomCalendarView.CalendarMarker>> markers, boolean academicEnabled) {
        this.markers = (markers != null) ? markers : new HashMap<>();
        this.academicEnabled = academicEnabled;
        notifyDataSetChanged(); // Сообщаем адаптеру, что данные изменились
    }
    // ▲▲▲ КОНЕЦ ▲▲▲

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.year_list_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        int year = years.get(position);
        holder.yearTextView.setText(String.valueOf(year));

        // Check if the year being displayed is the current year
        if (year == currentYear) {
            holder.yearTextView.setBackgroundResource(R.drawable.current_item_background);
            holder.yearTextView.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.tab_color_events));
        } else {
            holder.yearTextView.setBackground(null); // No background for other years
            holder.yearTextView.setTextColor(Color.WHITE);
        }

        // Setup for the inner RecyclerView of months
        holder.monthsRecyclerView.setLayoutManager(new GridLayoutManager(holder.itemView.getContext(), 3));
        holder.monthsRecyclerView.setHasFixedSize(true);

        // ▼▼▼ ИСПРАВЛЕНИЕ ОШИБКИ (бывшая строка 51) ▼▼▼
        // Теперь мы передаем маркеры и флаг в конструктор
        MiniMonthAdapter miniMonthAdapter = new MiniMonthAdapter(year, monthClickListener, markers, academicEnabled);
        // ▲▲▲ КОНЕЦ ИСПРАВЛЕНИЯ ▲▲▲

        holder.monthsRecyclerView.setAdapter(miniMonthAdapter);
    }

    @Override
    public int getItemCount() { return years.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView yearTextView;
        RecyclerView monthsRecyclerView;
        ViewHolder(View itemView) {
            super(itemView);
            yearTextView = itemView.findViewById(R.id.year_text_view);
            monthsRecyclerView = itemView.findViewById(R.id.months_recycler_view);
        }
    }
}