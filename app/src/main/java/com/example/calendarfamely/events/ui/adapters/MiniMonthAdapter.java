// (В MiniMonthAdapter.java)

package com.example.calendarfamely.events.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.R;
// ▼▼▼ НОВЫЙ ИМПОРТ ▼▼▼
import com.example.calendarfamely.events.ui.view.CustomCalendarView;
import com.example.calendarfamely.events.ui.view.MiniMonthView;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
// ▲▲▲ КОНЕЦ ▲▲▲

public class MiniMonthAdapter extends RecyclerView.Adapter<MiniMonthAdapter.ViewHolder> {
    private int year;
    private final OnMonthClickListener listener;
    private final int currentYear;
    private final int currentMonth;

    // ▼▼▼ НОВЫЕ ПОЛЯ ДЛЯ ХРАНЕНИЯ ДАННЫХ ▼▼▼
    private Map<String, Set<CustomCalendarView.CalendarMarker>> markers;
    private boolean academicEnabled;
    // ▲▲▲ КОНЕЦ ▲▲▲

    public interface OnMonthClickListener {
        void onMiniMonthClick(int month);
    }

    // ▼▼▼ ИЗМЕНЕНИЕ: Конструктор теперь принимает маркеры и флаг ▼▼▼
    public MiniMonthAdapter(int year, OnMonthClickListener listener, Map<String, Set<CustomCalendarView.CalendarMarker>> markers, boolean academicEnabled) {
        this.year = year;
        this.listener = listener;
        this.markers = (markers != null) ? markers : new HashMap<>();
        this.academicEnabled = academicEnabled;
        // Получаем текущую дату один раз
        Calendar today = Calendar.getInstance();
        this.currentYear = today.get(Calendar.YEAR);
        this.currentMonth = today.get(Calendar.MONTH);
    }

    // ▼▼▼ ИЗМЕНЕНИЕ: Старый 'setYear' заменен на 'updateData' ▼▼▼
    public void updateData(int year, Map<String, Set<CustomCalendarView.CalendarMarker>> markers, boolean academicEnabled) {
        this.year = year;
        this.markers = (markers != null) ? markers : new HashMap<>();
        this.academicEnabled = academicEnabled;
        notifyDataSetChanged();
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.mini_month_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        // ▼▼▼ ИЗМЕНЕНИЕ: Передаем все данные в MiniMonthView ▼▼▼
        // position - это месяц (0-11)
        holder.miniMonthView.setDate(year, position, markers, academicEnabled);
        holder.itemView.setOnClickListener(v -> listener.onMiniMonthClick(position));

        // Проверяем, является ли отображаемый месяц текущим месяцем текущего года
        if (year == currentYear && position == currentMonth) {
            holder.itemView.setBackgroundResource(R.drawable.current_item_background);
            holder.miniMonthView.setCurrent(true); // Говорим View использовать выделенные цвета
        } else {
            holder.itemView.setBackground(null); // Убираем фон для остальных месяцев
            holder.miniMonthView.setCurrent(false); // Говорим View использовать цвета по умолчанию
        }
    }

    @Override
    public int getItemCount() { return 12; }

    static class ViewHolder extends RecyclerView.ViewHolder {
        MiniMonthView miniMonthView;
        ViewHolder(View itemView) {
            super(itemView);
            miniMonthView = itemView.findViewById(R.id.mini_month_view);
        }
    }
}