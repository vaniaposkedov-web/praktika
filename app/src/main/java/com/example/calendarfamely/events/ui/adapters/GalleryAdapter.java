package com.example.calendarfamely.events.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.R;
import com.example.calendarfamely.events.model.Event;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class GalleryAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_EVENT = 1;

    public interface OnPhotoClickListener {
        void onPhotoClicked(String imageUrl);
    }

    private final List<Object> items; // Список теперь содержит и String (даты), и Event (события)
    private final OnPhotoClickListener listener;

    public GalleryAdapter(List<Object> items, OnPhotoClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        if (items.get(position) instanceof String) {
            return TYPE_HEADER;
        } else {
            return TYPE_EVENT;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_gallery_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_gallery_event, parent, false);
            return new EventViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (getItemViewType(position) == TYPE_HEADER) {
            HeaderViewHolder headerHolder = (HeaderViewHolder) holder;
            String dateStr = (String) items.get(position);
            headerHolder.dateTextView.setText(formatDate(dateStr));
        } else {
            EventViewHolder eventHolder = (EventViewHolder) holder;
            Event event = (Event) items.get(position);

            eventHolder.eventNameTextView.setText("Событие: " + event.getName());

            PhotoThumbnailAdapter photoAdapter = new PhotoThumbnailAdapter(event.getImageUrls(), listener::onPhotoClicked);
            eventHolder.photosRecyclerView.setLayoutManager(new LinearLayoutManager(holder.itemView.getContext(), LinearLayoutManager.HORIZONTAL, false));
            eventHolder.photosRecyclerView.setAdapter(photoAdapter);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String formatDate(String dateStr) {
        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat outputFormat = new SimpleDateFormat("d MMMM yyyy", new Locale("ru"));
        try {
            Date date = inputFormat.parse(dateStr);
            return outputFormat.format(date);
        } catch (ParseException e) {
            e.printStackTrace();
            return dateStr;
        }
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView dateTextView;
        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            dateTextView = itemView.findViewById(R.id.header_date_text_view);
        }
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        TextView eventNameTextView;
        RecyclerView photosRecyclerView;
        public EventViewHolder(@NonNull View itemView) {
            super(itemView);
            eventNameTextView = itemView.findViewById(R.id.event_name_text_view);
            photosRecyclerView = itemView.findViewById(R.id.photos_recycler_view);
        }
    }
}