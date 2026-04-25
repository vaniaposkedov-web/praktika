package com.example.calendarfamely.events.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.R;
import java.util.Calendar;

public class MonthAdapter extends RecyclerView.Adapter<MonthAdapter.MonthViewHolder> {

    private final Context context;
    private final String[] months;
    private final OnMonthClickListener onMonthClickListener;
    private int selectedMonth;
    private final int currentMonthInCurrentYear;
    private final int currentYear;
    private int displayedYear;


    public interface OnMonthClickListener {
        void onMonthClick(int monthIndex);
    }

    public MonthAdapter(Context context, OnMonthClickListener listener) {
        this.context = context;
        this.months = new String[]{"Янв", "Фев", "Мар", "Апр", "Май", "Июн", "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек"};
        this.onMonthClickListener = listener;
        Calendar today = Calendar.getInstance();
        this.currentYear = today.get(Calendar.YEAR);
        this.currentMonthInCurrentYear = today.get(Calendar.MONTH);
        this.displayedYear = this.currentYear;
        this.selectedMonth = this.currentMonthInCurrentYear;
    }

    public void setDate(int year, int month) {
        this.displayedYear = year;
        this.selectedMonth = month;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MonthViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.month_item, parent, false);
        return new MonthViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MonthViewHolder holder, int position) {
        holder.monthTextView.setText(months[position]);
        holder.itemView.setOnClickListener(v -> onMonthClickListener.onMonthClick(position));

        boolean isCurrentMonth = (position == currentMonthInCurrentYear) && (displayedYear == currentYear);
        boolean isSelectedMonth = (position == selectedMonth);

        if (isCurrentMonth) {
            holder.monthTextView.setBackgroundResource(R.drawable.circle_today);
            holder.monthTextView.setTextColor(ContextCompat.getColor(context, R.color.tab_color_events));
        } else if (isSelectedMonth) {
            // Предполагается, что у вас есть drawable для выделения
            holder.monthTextView.setBackgroundResource(R.drawable.circle_white);
            holder.monthTextView.setTextColor(ContextCompat.getColor(context, android.R.color.white));
        }
        else {
            holder.monthTextView.setBackgroundResource(R.drawable.rounded_background);
            holder.monthTextView.setTextColor(ContextCompat.getColor(context, android.R.color.white));
        }
    }

    @Override
    public int getItemCount() {
        return months.length;
    }

    static class MonthViewHolder extends RecyclerView.ViewHolder {
        TextView monthTextView;

        public MonthViewHolder(@NonNull View itemView) {
            super(itemView);
            monthTextView = itemView.findViewById(R.id.month_text);
        }
    }
}