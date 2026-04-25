package com.example.calendarfamely.events.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.calendarfamely.R;
import java.util.List;
import java.util.Random;

public class WidgetAdapter extends RecyclerView.Adapter<WidgetAdapter.WidgetViewHolder> {

    // Интерфейс для обработки нажатий
    public interface OnWidgetClickListener {
        void onWidgetClick(int position);
    }

    private final List<WidgetItem> widgetItems;
    private final OnWidgetClickListener listener;
    private final Random random = new Random(); // Генератор случайных чисел

    public WidgetAdapter(List<WidgetItem> widgetItems, OnWidgetClickListener listener) {
        this.widgetItems = widgetItems;
        this.listener = listener;
    }

    @NonNull
    @Override
    public WidgetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_widget, parent, false);
        return new WidgetViewHolder(view, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull WidgetViewHolder holder, int position) {
        WidgetItem item = widgetItems.get(position);

        holder.icon.setImageResource(item.getIconResId());
        holder.text.setText(item.getText());

        // ▼▼▼ НОВАЯ ЛОГИКА ДЛЯ "ЖИВОГО" ВИДЖЕТА ▼▼▼
        List<String> urls = item.getPhotoUrls();

        if (urls != null && !urls.isEmpty()) {
            // Если есть фото, выбираем случайное
            String randomUrl = urls.get(random.nextInt(urls.size()));

            Glide.with(holder.itemView.getContext())
                    .load(randomUrl)
                    .centerCrop()
                    .diskCacheStrategy(DiskCacheStrategy.ALL) // Используем кэш
                    .placeholder(item.getBackgroundImageResId()) // Пока грузится, показываем статику
                    .error(item.getBackgroundImageResId())
                    .into(holder.backgroundImage);
        } else {
            // Если фото нет, ставим статичную картинку (как раньше)
            holder.backgroundImage.setImageResource(item.getBackgroundImageResId());
        }
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
    }

    @Override
    public int getItemCount() {
        return widgetItems.size();
    }

    static class WidgetViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView text;
        ImageView backgroundImage;

        public WidgetViewHolder(@NonNull View itemView, OnWidgetClickListener listener) {
            super(itemView);
            icon = itemView.findViewById(R.id.widget_icon);
            text = itemView.findViewById(R.id.widget_text);
            backgroundImage = itemView.findViewById(R.id.widget_background_image);

            // Устанавливаем слушатель на всю карточку
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onWidgetClick(position);
                    }
                }
            });
        }
    }
}