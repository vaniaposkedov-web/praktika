package com.example.calendarfamely.events.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy; // Импорт стратегии
import com.example.calendarfamely.R;
import com.google.android.material.imageview.ShapeableImageView;
import java.util.List;

public class PhotoThumbnailAdapter extends RecyclerView.Adapter<PhotoThumbnailAdapter.PhotoViewHolder> {

    public interface OnPhotoClickListener {
        void onPhotoClick(String imageUrl);
    }

    private final List<String> imageUrls;
    private final OnPhotoClickListener listener;

    public PhotoThumbnailAdapter(List<String> imageUrls, OnPhotoClickListener listener) {
        this.imageUrls = imageUrls;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PhotoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_photo_thumbnail, parent, false);
        return new PhotoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PhotoViewHolder holder, int position) {
        String url = imageUrls.get(position);

        // ▼▼▼ ИЗМЕНЕНИЕ: Оптимизированная загрузка ▼▼▼
        Glide.with(holder.itemView.getContext())
                .load(url)
                .diskCacheStrategy(DiskCacheStrategy.ALL) // Используем общий кэш с календарем
                .centerCrop()
                .into(holder.imageView);
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

        holder.itemView.setOnClickListener(v -> listener.onPhotoClick(url));
    }

    @Override
    public int getItemCount() {
        return imageUrls.size();
    }

    static class PhotoViewHolder extends RecyclerView.ViewHolder {
        ShapeableImageView imageView;
        public PhotoViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.photo_thumbnail);
        }
    }
}