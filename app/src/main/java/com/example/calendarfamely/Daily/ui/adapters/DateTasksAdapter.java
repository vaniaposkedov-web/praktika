package com.example.calendarfamely.Daily.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.R;
import java.util.ArrayList;
import java.util.List;

public class DateTasksAdapter extends RecyclerView.Adapter<DateTasksAdapter.ViewHolder> {

    private List<Task> tasks = new ArrayList<>();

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
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.daily_task_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Task task = tasks.get(position);
        holder.titleText.setText(task.getTitle());
        holder.timeText.setText(task.getTime());
        if (holder.ivSettings != null) {
            holder.ivSettings.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView titleText;
        TextView timeText;
        View ivSettings;

        public ViewHolder(View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.task_title);
            timeText = itemView.findViewById(R.id.task_time);
            ivSettings = itemView.findViewById(R.id.iv_settings_task);
        }
    }
}