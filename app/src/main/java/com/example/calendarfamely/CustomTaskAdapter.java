package com.example.calendarfamely; // Убедитесь, что пакет указан верно

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

public class CustomTaskAdapter extends ListAdapter<CustomTask, CustomTaskAdapter.TaskViewHolder> {

    public CustomTaskAdapter() {
        super(DIFF_CALLBACK);
    }

    // DiffUtil - механизм, который находит разницу между старым и новым списком.
    // Это основа для автоматических анимаций.
    private static final DiffUtil.ItemCallback<CustomTask> DIFF_CALLBACK = new DiffUtil.ItemCallback<CustomTask>() {
        @Override
        public boolean areItemsTheSame(@NonNull CustomTask oldItem, @NonNull CustomTask newItem) {
            return oldItem.getId().equals(newItem.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull CustomTask oldItem, @NonNull CustomTask newItem) {
            return oldItem.equals(newItem);
        }
    };

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_custom_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        CustomTask task = getItem(position);
        holder.bind(task);
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        private final TextView titleTextView;
        private final TextView timeTextView;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.tv_task_title);
            timeTextView = itemView.findViewById(R.id.tv_task_time);
        }

        public void bind(CustomTask task) {
            titleTextView.setText(task.getTitle());
            timeTextView.setText(task.getFormattedTime());
        }
    }
}