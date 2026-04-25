package com.example.calendarfamely;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.events.model.Event;
import com.google.android.material.card.MaterialCardView;
import java.util.List;

public class GroupTemplatesAdapter extends RecyclerView.Adapter<GroupTemplatesAdapter.ViewHolder> {

    private final List<Event> templates;
    private final OnTemplateInteractionListener listener;
    private int selectedPosition = -1;

    public interface OnTemplateInteractionListener {
        void onTemplateSelected(Event template);
        void onTemplateDeleted(Event template);
    }

    public GroupTemplatesAdapter(List<Event> templates, OnTemplateInteractionListener listener) {
        this.templates = templates;
        this.listener = listener;
    }

    public void clearSelection() {
        int previous = selectedPosition;
        selectedPosition = -1;
        if (previous != -1) notifyItemChanged(previous);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_schedule_template, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Event event = templates.get(position);

        holder.tvTime.setText(event.getTime());
        holder.tvTitle.setText(event.getName());

        if (event.getDescription() != null && !event.getDescription().isEmpty()) {
            holder.tvDesc.setVisibility(View.VISIBLE);
            holder.tvDesc.setText(event.getDescription());
        } else {
            holder.tvDesc.setVisibility(View.GONE);
        }

        // --- ДИЗАЙН ВЫДЕЛЕНИЯ ---
        if (selectedPosition == position) {
            // Выбрано: Синяя обводка, голубоватый фон
            holder.cardRoot.setStrokeColor(holder.itemView.getContext().getResources().getColor(R.color.tab_color_profile));
            holder.cardRoot.setStrokeWidth(6); // Жирная рамка
            holder.cardRoot.setCardBackgroundColor(Color.parseColor("#F0F4FF")); // Очень светлый голубой
            holder.cardRoot.setCardElevation(8f); // Поднимаем выше
        } else {
            // Не выбрано: Белый фон, без обводки
            holder.cardRoot.setStrokeColor(Color.TRANSPARENT);
            holder.cardRoot.setStrokeWidth(0);
            holder.cardRoot.setCardBackgroundColor(Color.WHITE);
            holder.cardRoot.setCardElevation(2f);
        }

        holder.itemView.setOnClickListener(v -> {
            int currentPosition = holder.getAdapterPosition();
            if (currentPosition == RecyclerView.NO_POSITION) return;

            if (selectedPosition == currentPosition) {
                selectedPosition = -1;
                notifyItemChanged(currentPosition);
                listener.onTemplateSelected(null);
            } else {
                int previousSelected = selectedPosition;
                selectedPosition = currentPosition;
                if (previousSelected != -1) notifyItemChanged(previousSelected);
                notifyItemChanged(selectedPosition);
                listener.onTemplateSelected(event);
            }
        });

        holder.btnDelete.setOnClickListener(v -> listener.onTemplateDeleted(event));
    }

    @Override
    public int getItemCount() {
        return templates.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime, tvTitle, tvDesc;
        ImageView btnDelete;
        MaterialCardView cardRoot;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tv_template_time);
            tvTitle = itemView.findViewById(R.id.tv_template_title);
            tvDesc = itemView.findViewById(R.id.tv_template_desc);
            btnDelete = itemView.findViewById(R.id.btn_delete_template);
            cardRoot = itemView.findViewById(R.id.card_template_root);
        }
    }
}