package com.example.calendarfamely;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.events.model.Event;
import java.util.List;

public class GroupScheduleAdapter extends RecyclerView.Adapter<GroupScheduleAdapter.ViewHolder> {

    private List<Event> events;
    private final OnItemDeleteListener deleteListener;
    private boolean isEditMode = false;

    public interface OnItemDeleteListener {
        void onDeleteClick(Event event);
    }

    public GroupScheduleAdapter(List<Event> events, OnItemDeleteListener deleteListener) {
        this.events = events;
        this.deleteListener = deleteListener;
    }

    public void setEditMode(boolean isEditMode) {
        this.isEditMode = isEditMode;
        notifyDataSetChanged();
    }

    public void updateEvents(List<Event> newEvents) {
        this.events = newEvents;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group_schedule_event, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Event event = events.get(position);

        holder.tvTime.setText(event.getTime());
        holder.tvTitle.setText(event.getName());

        if (event.getDescription() != null && !event.getDescription().isEmpty()) {
            holder.tvDesc.setVisibility(View.VISIBLE);
            holder.tvDesc.setText(event.getDescription());
        } else {
            holder.tvDesc.setVisibility(View.GONE);
        }

        // Логика видимости кнопки удаления
        if (isEditMode) {
            holder.btnDeleteContainer.setVisibility(View.VISIBLE);
            holder.btnDeleteContainer.setOnClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onDeleteClick(event);
                }
            });
        } else {
            holder.btnDeleteContainer.setVisibility(View.GONE);
            holder.btnDeleteContainer.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return events != null ? events.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime, tvTitle, tvDesc;
        View btnDeleteContainer;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tv_schedule_time);
            tvTitle = itemView.findViewById(R.id.tv_schedule_title);
            tvDesc = itemView.findViewById(R.id.tv_schedule_desc);
            btnDeleteContainer = itemView.findViewById(R.id.btn_delete_container);
        }
    }
}