package com.example.calendarfamely.events.ui.adapters;

import android.annotation.SuppressLint;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;

import com.example.calendarfamely.R;
import com.example.calendarfamely.events.model.Event;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class EventAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final String TAG = "EventAdapter";

    private static final int TYPE_PERSONAL_EVENT = 0;
    private static final int TYPE_GROUP_EVENT = 1;
    private static final int TYPE_SCHEDULE = 2;

    public interface OnEventInteractionListener {
        void onEventDeleted();
        void onEventUpdated();
        void showEditEventDialog(Event event);
        void onAddPhotoClicked(Event event);
        void onPhotoClicked(String imageUrl);
    }

    private final List<Event> events = new ArrayList<>();
    private final OnEventInteractionListener mListener;
    private final boolean isGroupTab;
    private RecyclerView recyclerView;
    private Animation scaleAnimation;

    public EventAdapter(OnEventInteractionListener listener, boolean isGroupTab) {
        this.mListener = listener;
        this.isGroupTab = isGroupTab;
    }

    @Override
    public int getItemViewType(int position) {
        Event event = events.get(position);
        if (isGroupTab) {
            if ("group_schedule".equals(event.getType())) {
                return TYPE_SCHEDULE;
            }
            return TYPE_GROUP_EVENT;
        }
        return TYPE_PERSONAL_EVENT;
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        this.recyclerView = recyclerView;
        scaleAnimation = AnimationUtils.loadAnimation(recyclerView.getContext(), R.anim.button_scale);
    }

    @SuppressLint("NotifyDataSetChanged")
    public void updateEvents(List<Event> newEvents) {
        this.events.clear();
        if (newEvents != null) {
            this.events.addAll(newEvents);
        }
        notifyDataSetChanged();
    }

    /**
     * НОВЫЙ МЕТОД: Добавляет фото в список локально и обновляет карточку.
     * Вызывайте его в Activity после успешной загрузки фото.
     */
    public void addPhotoLocal(String eventId, String newPhotoUrl) {
        for (int i = 0; i < events.size(); i++) {
            Event event = events.get(i);
            if (event.getId() != null && event.getId().equals(eventId)) {
                // Инициализируем список, если он пуст
                if (event.getImageUrls() == null) {
                    event.setImageUrls(new ArrayList<>());
                }
                // Добавляем URL
                event.getImageUrls().add(newPhotoUrl);

                // Уведомляем адаптер об изменении только ЭТОГО элемента
                notifyItemChanged(i);
                return;
            }
        }
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());

        if (viewType == TYPE_SCHEDULE) {
            View view = inflater.inflate(R.layout.item_group_schedule_card, parent, false);
            return new ScheduleViewHolder(view);
        } else if (viewType == TYPE_GROUP_EVENT) {
            View view = inflater.inflate(R.layout.item_group_event_card, parent, false);
            return new GroupEventViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.item_event, parent, false);
            return new PersonalEventViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Event event = events.get(position);

        if (holder instanceof ScheduleViewHolder) {
            ((ScheduleViewHolder) holder).bind(event);
        } else if (holder instanceof GroupEventViewHolder) {
            ((GroupEventViewHolder) holder).bind(event, mListener);
        } else if (holder instanceof PersonalEventViewHolder) {
            ((PersonalEventViewHolder) holder).bind(event, mListener, scaleAnimation, recyclerView);
        }
    }

    // =========================================================================
    // 1. ViewHolder для РАСПИСАНИЯ
    // =========================================================================
    static class ScheduleViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime, tvTitle, tvDesc;
        View indicator;

        public ScheduleViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tv_schedule_time);
            tvTitle = itemView.findViewById(R.id.tv_schedule_title);
            tvDesc = itemView.findViewById(R.id.tv_schedule_desc);
            indicator = itemView.findViewById(R.id.view_indicator);
        }

        void bind(Event event) {
            tvTime.setText(event.getTime());
            tvTitle.setText(event.getName());
            if (event.getDescription() != null && !event.getDescription().isEmpty()) {
                tvDesc.setVisibility(View.VISIBLE);
                tvDesc.setText(event.getDescription());
            } else {
                tvDesc.setVisibility(View.GONE);
            }
            itemView.setOnClickListener(null);
        }
    }

    // =========================================================================
    // 2. ViewHolder для ГРУППОВЫХ СОБЫТИЙ (ОБНОВЛЕННЫЙ)
    // =========================================================================
    static class GroupEventViewHolder extends RecyclerView.ViewHolder {
        TextView tvGroupName, tvTime, tvTitle, tvDesc;
        View btnAddPhoto;
        View btnAddPhotoContainer;
        RecyclerView rvPhotos;
        MaterialCardView cardView;
        View groupIndicator;

        public GroupEventViewHolder(@NonNull View itemView) {
            super(itemView);
            tvGroupName = itemView.findViewById(R.id.tv_group_name);
            tvTime = itemView.findViewById(R.id.tv_event_time);
            tvTitle = itemView.findViewById(R.id.tv_event_title);
            tvDesc = itemView.findViewById(R.id.tv_event_desc);

            btnAddPhoto = itemView.findViewById(R.id.btn_add_photo);
            btnAddPhotoContainer = itemView.findViewById(R.id.btn_add_photo_container);
            rvPhotos = itemView.findViewById(R.id.rv_event_photos_group);
            groupIndicator = itemView.findViewById(R.id.view_group_indicator);
            cardView = (MaterialCardView) itemView;
        }

        void bind(Event event, OnEventInteractionListener listener) {
            tvTitle.setText(event.getName());
            tvTime.setText(event.getTime());

            // Описание
            if (event.getDescription() != null && !event.getDescription().isEmpty()) {
                tvDesc.setVisibility(View.VISIBLE);
                tvDesc.setText(event.getDescription());
            } else {
                tvDesc.setVisibility(View.GONE);
            }

            // Группа
            if (event.getGroupName() != null && !event.getGroupName().isEmpty()) {
                tvGroupName.setText(event.getGroupName());
                tvGroupName.setVisibility(View.VISIBLE);
            } else {
                tvGroupName.setVisibility(View.GONE);
            }

            // ЦВЕТА
            try {
                cardView.setCardBackgroundColor(ContextCompat.getColor(itemView.getContext(), R.color.tab_color_profile));
            } catch (Exception e) {
                cardView.setCardBackgroundColor(android.graphics.Color.parseColor("#2D2D2D"));
            }

            int groupColor = event.getGroupColor();
            if (groupColor == 0) {
                groupColor = ContextCompat.getColor(itemView.getContext(), R.color.tab_color_events);
            }
            if (groupIndicator != null) {
                groupIndicator.setBackgroundColor(groupColor);
            }

            // Кнопка добавить фото
            if (btnAddPhotoContainer != null) {
                btnAddPhotoContainer.setOnClickListener(v -> listener.onAddPhotoClicked(event));
            }

            // === ЛОГИКА АДАПТИВНОСТИ СПИСКА ФОТО ===
            List<String> imageUrls = event.getImageUrls();
            if (rvPhotos != null) {
                if (imageUrls != null && !imageUrls.isEmpty()) {
                    // 1. Показываем список
                    rvPhotos.setVisibility(View.VISIBLE);

                    // 2. Создаем или обновляем адаптер
                    PhotosAdapter photosAdapter = new PhotosAdapter(itemView.getContext(), imageUrls, imageUrl -> {
                        listener.onPhotoClicked(imageUrl);
                    });

                    rvPhotos.setLayoutManager(new LinearLayoutManager(itemView.getContext(), LinearLayoutManager.HORIZONTAL, false));
                    rvPhotos.setAdapter(photosAdapter);

                    // 3. Фикс вложенного скролла
                    rvPhotos.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
                        @Override
                        public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
                            int action = e.getAction();
                            if (action == MotionEvent.ACTION_DOWN) {
                                rv.getParent().requestDisallowInterceptTouchEvent(true);
                            }
                            return false;
                        }
                        @Override
                        public void onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {}
                        @Override
                        public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {}
                    });

                } else {
                    // Скрываем список, если фото нет.
                    // Это и есть адаптивность: блок исчезает, карточка уменьшается.
                    rvPhotos.setVisibility(View.GONE);
                }
            }
            itemView.setOnClickListener(null);
        }
    }

    // =========================================================================
    // 3. ViewHolder для ЛИЧНОГО СОБЫТИЯ (Без изменений)
    // =========================================================================
    static class PersonalEventViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvTime, tvDescription, tvCategoryName;
        MaterialCardView btnEditContainer, btnAddImageContainer, btnDeleteContainer, descriptionCard;
        LinearLayout animatedContainer, buttonsContainer;
        ShapeableImageView colorStrip;
        ImageView ivCategoryIcon, ivExpandIcon;
        RecyclerView photosRecyclerView;
        Button btnEdit, btnAddImage, btnDelete;

        public PersonalEventViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_event_name);
            tvTime = itemView.findViewById(R.id.tv_event_time);
            tvCategoryName = itemView.findViewById(R.id.tv_category_name);
            tvDescription = itemView.findViewById(R.id.tv_event_description);
            animatedContainer = itemView.findViewById(R.id.animated_container);
            descriptionCard = itemView.findViewById(R.id.description_card);
            photosRecyclerView = itemView.findViewById(R.id.photos_recycler_view);
            buttonsContainer = itemView.findViewById(R.id.buttons_container);
            btnEditContainer = itemView.findViewById(R.id.btn_edit_container);
            btnAddImageContainer = itemView.findViewById(R.id.btn_add_image_container);
            btnDeleteContainer = itemView.findViewById(R.id.btn_delete_container);
            btnEdit = itemView.findViewById(R.id.btn_edit_event);
            btnAddImage = itemView.findViewById(R.id.btn_add_image);
            btnDelete = itemView.findViewById(R.id.btn_delete_event);
            colorStrip = itemView.findViewById(R.id.color_strip);
            ivCategoryIcon = itemView.findViewById(R.id.iv_category_icon);
            ivExpandIcon = itemView.findViewById(R.id.iv_expand_icon);
        }

        void bind(final Event event, final OnEventInteractionListener mListener, final Animation scaleAnimation, final RecyclerView recyclerView) {
            tvName.setText(event.getName());
            tvCategoryName.setText(event.getCategory());
            tvTime.setText(event.getTime() != null && !event.getTime().isEmpty() ? event.getTime() : "Весь день");
            tvDescription.setText(event.getDescription());
            descriptionCard.setVisibility(event.getDescription() != null && !event.getDescription().isEmpty() ? View.VISIBLE : View.GONE);

            int eventColor = event.getEventColor();
            if (eventColor == 0) {
                eventColor = ContextCompat.getColor(itemView.getContext(), R.color.white);
            }
            colorStrip.setBackgroundColor(eventColor);

            setCategoryIcon(ivCategoryIcon, event.getCategory());

            List<String> imageUrls = event.getImageUrls();
            if (imageUrls != null && !imageUrls.isEmpty()) {
                photosRecyclerView.setVisibility(View.VISIBLE);
                PhotosAdapter.OnPhotoClickListener photoClickListener = imageUrl -> {
                    if (mListener != null) {
                        mListener.onPhotoClicked(imageUrl);
                    }
                };
                PhotosAdapter photosAdapter = new PhotosAdapter(itemView.getContext(), imageUrls, photoClickListener);
                photosRecyclerView.setLayoutManager(new LinearLayoutManager(itemView.getContext(), LinearLayoutManager.HORIZONTAL, false));
                photosRecyclerView.setAdapter(photosAdapter);

                photosRecyclerView.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
                    @Override
                    public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
                        int action = e.getAction();
                        switch (action) {
                            case MotionEvent.ACTION_DOWN:
                                rv.getParent().requestDisallowInterceptTouchEvent(true);
                                break;
                            case MotionEvent.ACTION_UP:
                            case MotionEvent.ACTION_CANCEL:
                                rv.getParent().requestDisallowInterceptTouchEvent(false);
                                break;
                        }
                        return false;
                    }
                    @Override
                    public void onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {}
                    @Override
                    public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {}
                });

            } else {
                photosRecyclerView.setVisibility(View.GONE);
            }

            animatedContainer.setVisibility(event.isExpanded() ? View.VISIBLE : View.GONE);
            ivExpandIcon.setRotation(event.isExpanded() ? 180f : 0f);

            View.OnClickListener expandClickListener = v -> {
                event.setExpanded(!event.isExpanded());
                toggleDescription(this, recyclerView, event.isExpanded());
            };

            itemView.setOnClickListener(expandClickListener);
            ivExpandIcon.setOnClickListener(expandClickListener);

            btnEditContainer.setOnClickListener(v -> {
                v.startAnimation(scaleAnimation);
                mListener.showEditEventDialog(event);
            });
            btnAddImageContainer.setOnClickListener(v -> {
                v.startAnimation(scaleAnimation);
                mListener.onAddPhotoClicked(event);
            });
            btnDeleteContainer.setOnClickListener(v -> {
                v.startAnimation(scaleAnimation);
                showDeleteDialog(this, event, mListener);
            });

            makeButtonTextUniform(this);
        }

        private void makeButtonTextUniform(PersonalEventViewHolder holder) {
            holder.buttonsContainer.post(() -> {
                Button btnEdit = holder.btnEdit;
                Button btnAdd = holder.btnAddImage;
                Button btnDelete = holder.btnDelete;

                if (btnEdit == null || btnAdd == null || btnDelete == null) return;

                float editSize = btnEdit.getTextSize();
                float addSize = btnAdd.getTextSize();
                float deleteSize = btnDelete.getTextSize();
                float minSize = Math.min(editSize, Math.min(addSize, deleteSize));

                TextViewCompat.setAutoSizeTextTypeWithDefaults(btnEdit, TextViewCompat.AUTO_SIZE_TEXT_TYPE_NONE);
                TextViewCompat.setAutoSizeTextTypeWithDefaults(btnAdd, TextViewCompat.AUTO_SIZE_TEXT_TYPE_NONE);
                TextViewCompat.setAutoSizeTextTypeWithDefaults(btnDelete, TextViewCompat.AUTO_SIZE_TEXT_TYPE_NONE);

                btnEdit.setTextSize(TypedValue.COMPLEX_UNIT_PX, minSize);
                btnAdd.setTextSize(TypedValue.COMPLEX_UNIT_PX, minSize);
                btnDelete.setTextSize(TypedValue.COMPLEX_UNIT_PX, minSize);
            });
        }

        private void setCategoryIcon(ImageView imageView, String category) {
            if (category == null) {
                imageView.setImageResource(R.drawable.ic_shape);
                return;
            }
            switch (category) {
                case "Спорт": imageView.setImageResource(R.drawable.ic_football); break;
                case "Хобби": imageView.setImageResource(R.drawable.ic_shape); break;
                case "Учеба": imageView.setImageResource(R.drawable.ic_study); break;
                case "Группа": imageView.setImageResource(R.drawable.ic_family); break;
                default: imageView.setImageResource(R.drawable.ic_shape); break;
            }
        }

        private void toggleDescription(PersonalEventViewHolder holder, RecyclerView recyclerView, boolean isExpanded) {
            TransitionManager.beginDelayedTransition((ViewGroup) recyclerView.getParent(), new AutoTransition().setDuration(300));
            holder.animatedContainer.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
            holder.ivExpandIcon.animate().rotation(isExpanded ? 180f : 0f).setDuration(300).start();
            if (isExpanded) {
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    final Rect rect = new Rect(0, 0, holder.itemView.getWidth(), holder.itemView.getHeight());
                    holder.itemView.requestRectangleOnScreen(rect, false);
                }, 350);
            }
        }

        private void showDeleteDialog(PersonalEventViewHolder holder, Event event, OnEventInteractionListener mListener) {
            new AlertDialog.Builder(holder.itemView.getContext())
                    .setTitle("Удаление события")
                    .setMessage("Вы уверены, что хотите удалить \"" + event.getName() + "\"?")
                    .setPositiveButton("Да", (d, which) -> {
                        FirebaseFirestore db = FirebaseFirestore.getInstance();
                        db.collection("event_family").document(event.getId()).delete()
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(holder.itemView.getContext(), "Событие удалено", Toast.LENGTH_SHORT).show();
                                    if (mListener != null) {
                                        mListener.onEventDeleted();
                                    }
                                })
                                .addOnFailureListener(e -> Toast.makeText(holder.itemView.getContext(), "Ошибка удаления", Toast.LENGTH_SHORT).show());
                    })
                    .setNegativeButton("Нет", null)
                    .show();
        }
    }
}