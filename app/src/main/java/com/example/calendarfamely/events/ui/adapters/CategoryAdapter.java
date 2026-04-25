package com.example.calendarfamely.events.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.calendarfamely.R;

public class CategoryAdapter extends ArrayAdapter<String> {

    private final String[] categories;

    public CategoryAdapter(@NonNull Context context, String[] categories) {
        super(context, R.layout.dropdown_item_with_icon, categories);
        this.categories = categories;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        return createView(position, convertView, parent);
    }

    @Override
    public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        return createView(position, convertView, parent);
    }

    private View createView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.dropdown_item_with_icon, parent, false);
        }

        ImageView icon = convertView.findViewById(R.id.iv_category_icon);
        TextView name = convertView.findViewById(R.id.tv_category_name);

        String category = categories[position];
        name.setText(category);

        switch (category) {
            case "Спорт":
                icon.setImageResource(R.drawable.ic_football);
                break;
            case "Хобби":
                icon.setImageResource(R.drawable.ic_shape);
                break;
            case "Учеба":
                icon.setImageResource(R.drawable.ic_study);
                break;
            case "Группа":
                icon.setImageResource(R.drawable.ic_family);
                break;
        }

        return convertView;
    }
}