package com.example.calendarfamely.events.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.calendarfamely.R;
import com.google.android.material.imageview.ShapeableImageView;
import java.util.List;

public class PhotosAdapter extends RecyclerView.Adapter<PhotosAdapter.PhotoViewHolder> {

    // Интерфейс для обработки клика
    public interface OnPhotoClickListener {
        void onPhotoClick(String imageUrl);
    }

    private final List<String> imageUrls;
    private final Context context;
    private final OnPhotoClickListener listener; // Экземпляр listener

    public PhotosAdapter(Context context, List<String> imageUrls, OnPhotoClickListener listener) {
        this.context = context;
        this.imageUrls = imageUrls;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PhotoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_photo, parent, false);
        return new PhotoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PhotoViewHolder holder, int position) {
        String url = imageUrls.get(position);

        Glide.with(context)
                .load(url)
                // Важно: используем DiskCacheStrategy.ALL, чтобы Glide брал
                // картинку из того же кэша, куда её положил preload() во фрагменте.
                .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                .centerCrop()
                .into(holder.imageView);

        // Устанавливаем обработчик клика
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPhotoClick(url);
            }
        });
    }

    @Override
    public int getItemCount() {
        return imageUrls.size();
    }

    static class PhotoViewHolder extends RecyclerView.ViewHolder {
        ShapeableImageView imageView;
        public PhotoViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.photo_image_view);
        }
    }
}