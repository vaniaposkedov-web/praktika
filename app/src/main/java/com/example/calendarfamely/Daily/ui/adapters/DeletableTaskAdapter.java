package com.example.calendarfamely.Daily.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.R;
import java.util.ArrayList;
import java.util.List;

public class DeletableTaskAdapter extends RecyclerView.Adapter<DeletableTaskAdapter.ViewHolder> {

    private final List<Task> tasks = new ArrayList<>();
    private final OnTaskDeleteListener listener;

    public interface OnTaskDeleteListener {
        void onTaskDeleted(Task task);
    }

    public DeletableTaskAdapter(OnTaskDeleteListener listener) {
        this.listener = listener;
    }

    public void updateTasks(List<Task> newTasks) {
        tasks.clear();
        if (newTasks != null) {
            tasks.addAll(newTasks);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_deletable_task, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Task task = tasks.get(position);
        holder.bind(task, listener);
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView titleText, timeText;
        ImageView deleteButton;

        ViewHolder(View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.tv_task_title);
            timeText = itemView.findViewById(R.id.tv_task_time);
            deleteButton = itemView.findViewById(R.id.iv_delete_task);
        }

        void bind(final Task task, final OnTaskDeleteListener listener) {
            titleText.setText(task.getTitle());
            timeText.setText(task.getTime());
            deleteButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskDeleted(task);
                }
            });
        }
    }
}