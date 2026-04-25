package com.example.calendarfamely.events.ui.adapters;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.example.calendarfamely.R;
import com.example.calendarfamely.UserActivityLogger;
import com.example.calendarfamely.events.model.HistoryLogItem;
import com.example.calendarfamely.events.ui.FullScreenImageFragment;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class HistoryLogAdapter extends RecyclerView.Adapter<HistoryLogAdapter.LogViewHolder> {

    private final List<HistoryLogItem> logItems;
    private final Context context;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM, HH:mm", new Locale("ru"));
    private RecyclerView recyclerView;

    public HistoryLogAdapter(Context context, List<HistoryLogItem> logItems) {
        this.context = context;
        this.logItems = logItems;
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        this.recyclerView = recyclerView;
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_child_history_log, parent, false);
        return new LogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        holder.bind(logItems.get(position), dateFormat, context, this);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty()) {
            for (Object payload : payloads) {
                if (payload.equals("PAYLOAD_EXPAND")) {
                    HistoryLogItem item = logItems.get(position);
                    holder.updateExpansionState(item);
                }
            }
        } else {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    @Override
    public int getItemCount() {
        return logItems.size();
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardRoot;
        View viewColorStrip;
        ImageView ivLogIcon;
        ImageView ivExpandArrow;
        TextView tvLogDescription;
        LinearLayout llEventDetails;
        TextView tvEventDate;
        TextView tvLogTimestamp;
        RecyclerView rvPhotos;

        public LogViewHolder(@NonNull View itemView) {
            super(itemView);
            cardRoot = itemView.findViewById(R.id.card_root);
            viewColorStrip = itemView.findViewById(R.id.view_color_strip);
            ivLogIcon = itemView.findViewById(R.id.iv_log_icon);
            ivExpandArrow = itemView.findViewById(R.id.iv_expand_arrow);
            tvLogDescription = itemView.findViewById(R.id.tv_log_description);
            llEventDetails = itemView.findViewById(R.id.ll_event_details);
            tvEventDate = itemView.findViewById(R.id.tv_event_date);
            tvLogTimestamp = itemView.findViewById(R.id.tv_log_timestamp);
            rvPhotos = itemView.findViewById(R.id.rv_photos);
        }

        void bind(HistoryLogItem item, SimpleDateFormat dateFormat, Context context, HistoryLogAdapter adapter) {
            int defaultColor = ContextCompat.getColor(context, R.color.tab_color_events);
            int dailyColor = ContextCompat.getColor(context, R.color.tab_color_daily);

            // Определяем цвет карточки
            int activeColor;
            if ("wish".equals(item.getLogType())) {
                activeColor = dailyColor; // Для карты желаний используем цвет ежедневника (бирюзовый)
            } else if (item.getEventColor() != 0) {
                activeColor = item.getEventColor();
            } else {
                activeColor = defaultColor;
            }

            cardRoot.setCardBackgroundColor(activeColor);
            viewColorStrip.setBackgroundColor(Color.parseColor("#22000000"));
            ivLogIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
            ivExpandArrow.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
            tvLogDescription.setTextColor(Color.WHITE);
            tvEventDate.setTextColor(Color.WHITE);
            tvLogTimestamp.setTextColor(Color.WHITE);

            tvLogDescription.setText(item.getDescription());

            if (item.getTimestamp() != null) {
                tvLogTimestamp.setText(dateFormat.format(item.getTimestamp().toDate()));
            } else {
                tvLogTimestamp.setText("Только что");
            }

            // Настройка Иконки
            if (UserActivityLogger.LOG_TYPE_DAILY.equals(item.getLogType())) {
                ivLogIcon.setImageResource(R.drawable.ic_add_task);
            } else if ("wish".equals(item.getLogType())) {
                ivLogIcon.setImageResource(R.drawable.ic_star); // Звездочка для желаний
            } else {
                ivLogIcon.setImageResource(R.drawable.ic_calendar);
            }

            if (item.getEventDate() != null) {
                llEventDetails.setVisibility(View.VISIBLE);
                tvEventDate.setText(item.getEventDate());
            } else {
                llEventDetails.setVisibility(View.GONE);
            }

            List<String> images = item.getCombinedImages();
            boolean hasImages = !images.isEmpty();

            if (hasImages) {
                ivExpandArrow.setVisibility(View.VISIBLE);

                HistoryPhotoAdapter photoAdapter = new HistoryPhotoAdapter(context, images);
                rvPhotos.setAdapter(photoAdapter);
                if (rvPhotos.getLayoutManager() == null) {
                    rvPhotos.setLayoutManager(new LinearLayoutManager(context, RecyclerView.HORIZONTAL, false));
                }

                updateExpansionState(item);

                cardRoot.setOnClickListener(v -> {
                    item.setExpanded(!item.isExpanded());
                    if (adapter.recyclerView != null) {
                        TransitionManager.beginDelayedTransition(adapter.recyclerView, new AutoTransition().setDuration(200));
                    }
                    updateExpansionState(item);
                });

            } else {
                ivExpandArrow.setVisibility(View.GONE);
                rvPhotos.setVisibility(View.GONE);
                cardRoot.setOnClickListener(null);
                cardRoot.setClickable(false);
            }
        }

        void updateExpansionState(HistoryLogItem item) {
            if (item.isExpanded()) {
                rvPhotos.setVisibility(View.VISIBLE);
                ivExpandArrow.setRotation(180f);
            } else {
                rvPhotos.setVisibility(View.GONE);
                ivExpandArrow.setRotation(0f);
            }
        }
    }

    static class HistoryPhotoAdapter extends RecyclerView.Adapter<HistoryPhotoAdapter.PhotoViewHolder> {
        private final Context context;
        private final List<String> imageUrls;

        public HistoryPhotoAdapter(Context context, List<String> imageUrls) {
            this.context = context;
            this.imageUrls = imageUrls;
        }

        @NonNull
        @Override
        public PhotoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_history_photo, parent, false);
            return new PhotoViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PhotoViewHolder holder, int position) {
            String url = imageUrls.get(position);
            Glide.with(context)
                    .load(url)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .transform(new CenterCrop(), new RoundedCorners(16))
                    .into(holder.imageView);

            holder.imageView.setOnClickListener(v -> {
                if (context instanceof FragmentActivity) {
                    FullScreenImageFragment.newInstance(url)
                            .show(((FragmentActivity) context).getSupportFragmentManager(), "full_screen_log_image");
                }
            });
        }

        @Override
        public int getItemCount() {
            return imageUrls.size();
        }

        static class PhotoViewHolder extends RecyclerView.ViewHolder {
            ImageView imageView;
            public PhotoViewHolder(@NonNull View itemView) {
                super(itemView);
                imageView = (ImageView) itemView;
            }
        }
    }
}