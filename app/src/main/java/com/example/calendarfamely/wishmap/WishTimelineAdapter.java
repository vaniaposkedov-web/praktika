package com.example.calendarfamely.wishmap;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.R;
import com.google.android.material.card.MaterialCardView;
import java.util.List;

public class WishTimelineAdapter extends RecyclerView.Adapter<WishTimelineAdapter.ViewHolder> {

    // Простая модель для адаптера
    public static class TimelineItem {
        String date;
        String title;
        boolean isCompleted;
        public TimelineItem(String date, String title, boolean isCompleted) {
            this.date = date;
            this.title = title;
            this.isCompleted = isCompleted;
        }
    }

    private List<TimelineItem> items;
    private Context context;

    public WishTimelineAdapter(Context context, List<TimelineItem> items) {
        this.context = context;
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_wish_timeline, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TimelineItem item = items.get(position);
        int colorDaily = ContextCompat.getColor(context, R.color.tab_color_daily);
        int colorGrey = 0xFFE0E0E0; // Светло-серый

        holder.tvDate.setText(item.date);
        holder.tvTitle.setText(item.title);

        // --- ЛОГИКА ОТРИСОВКИ ЛИНИЙ ---
        // Верхняя линия: скрыта для первого элемента
        if (position == 0) {
            holder.lineTop.setVisibility(View.INVISIBLE);
        } else {
            holder.lineTop.setVisibility(View.VISIBLE);
            // Если текущий выполнен, то линия сверху цветная
            holder.lineTop.setBackgroundColor(item.isCompleted ? colorDaily : colorGrey);
        }

        // Нижняя линия: скрыта для последнего элемента
        if (position == items.size() - 1) {
            holder.lineBottom.setVisibility(View.INVISIBLE);
        } else {
            holder.lineBottom.setVisibility(View.VISIBLE);
            // Линия снизу цветная, только если СЛЕДУЮЩИЙ элемент тоже выполнен (путь пройден)
            // Либо можно красить, если текущий выполнен. Сделаем так:
            // Если текущий выполнен, линия вниз тоже цветная (как пройденный этап)
            holder.lineBottom.setBackgroundColor(item.isCompleted ? colorDaily : colorGrey);
        }

        // --- ИКОНКА ---
        if (item.isCompleted) {
            holder.ivStatus.setImageResource(R.drawable.ic_check_circle);
            holder.ivStatus.setColorFilter(colorDaily);
        } else {
            holder.ivStatus.setImageResource(R.drawable.ic_check_circle); // Или ic_circle_outline
            holder.ivStatus.setColorFilter(colorGrey);
        }

        // Можно слегка приглушить текст невыполненных задач
        holder.cardContent.setAlpha(item.isCompleted ? 1.0f : 0.7f);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        View lineTop, lineBottom;
        ImageView ivStatus;
        TextView tvDate, tvTitle;
        MaterialCardView cardContent;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            lineTop = itemView.findViewById(R.id.line_top);
            lineBottom = itemView.findViewById(R.id.line_bottom);
            ivStatus = itemView.findViewById(R.id.iv_status_icon);
            tvDate = itemView.findViewById(R.id.tv_date);
            tvTitle = itemView.findViewById(R.id.tv_title);
            cardContent = itemView.findViewById(R.id.card_content);
        }
    }
}