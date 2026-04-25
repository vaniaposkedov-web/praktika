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
import java.util.Set;

public class SelectedDatesAdapter extends RecyclerView.Adapter<SelectedDatesAdapter.ViewHolder> {

    private final List<String> selectedDates = new ArrayList<>();
    private final OnDateRemovedListener listener;

    public interface OnDateRemovedListener {
        void onDateRemoved(String date);
    }

    public SelectedDatesAdapter(OnDateRemovedListener listener) {
        this.listener = listener;
    }

    public void updateDates(Set<String> dates) {
        selectedDates.clear();
        selectedDates.addAll(dates);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_selected_date, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String date = selectedDates.get(position);
        holder.dateText.setText(date);
        holder.removeButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDateRemoved(date);
            }
        });
    }

    @Override
    public int getItemCount() {
        return selectedDates.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView dateText;
        ImageView removeButton;

        ViewHolder(View itemView) {
            super(itemView);
            dateText = itemView.findViewById(R.id.tv_selected_date);
            removeButton = itemView.findViewById(R.id.iv_remove_date);
        }
    }
}