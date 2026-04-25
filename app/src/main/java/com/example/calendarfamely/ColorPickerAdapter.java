package com.example.calendarfamely;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ColorPickerAdapter extends RecyclerView.Adapter<ColorPickerAdapter.ColorViewHolder> {

    private final List<Integer> colors;
    private final OnColorSelectedListener listener;
    private int currentlySelectedColor;

    public interface OnColorSelectedListener {
        void onColorSelected(int color);
    }

    public ColorPickerAdapter(List<Integer> colors, int currentlySelectedColor, OnColorSelectedListener listener) {
        this.colors = colors;
        this.currentlySelectedColor = currentlySelectedColor;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ColorViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_color_dot, parent, false);
        return new ColorViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ColorViewHolder holder, int position) {
        int color = colors.get(position);
        holder.colorView.setCardBackgroundColor(color);
        holder.itemView.setOnClickListener(v -> listener.onColorSelected(color));

        // Показываем или скрываем галочку
        if (color == currentlySelectedColor) {
            holder.checkMark.setVisibility(View.VISIBLE);
        } else {
            holder.checkMark.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return colors.size();
    }

    static class ColorViewHolder extends RecyclerView.ViewHolder {
        CardView colorView;
        ImageView checkMark;

        public ColorViewHolder(@NonNull View itemView) {
            super(itemView);
            colorView = itemView.findViewById(R.id.card_color_dot);
            checkMark = itemView.findViewById(R.id.iv_checkmark);
        }
    }
}