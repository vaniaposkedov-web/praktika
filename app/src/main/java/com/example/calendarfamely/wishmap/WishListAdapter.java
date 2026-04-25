package com.example.calendarfamely.wishmap;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarfamely.R;
import com.google.android.material.card.MaterialCardView;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class WishListAdapter extends RecyclerView.Adapter<WishListAdapter.ViewHolder> {

    public interface OnWishActionListener {
        void onCardClicked(WishMapModel wishMap, View cardView);
        void onActiveToggleClicked(WishMapModel wishMap, int position);
    }

    private List<WishMapModel> items = new ArrayList<>();
    private final OnWishActionListener listener;
    private Context context;

    private long lastClickTime = 0;
    private static final long CLICK_DEBOUNCE_DELAY = 300;

    private final Set<String> pendingUpdates = new HashSet<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // Храним аниматоры, чтобы останавливать их при переиспользовании ячеек
    private final Map<Integer, ObjectAnimator> activeAnimators = new HashMap<>();

    public WishListAdapter(OnWishActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<WishMapModel> newItems) {
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() { return items.size(); }
            @Override
            public int getNewListSize() { return newItems.size(); }
            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                String oldId = items.get(oldItemPosition).getId();
                String newId = newItems.get(newItemPosition).getId();
                return oldId != null && oldId.equals(newId);
            }
            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                WishMapModel oldItem = items.get(oldItemPosition);
                WishMapModel newItem = newItems.get(newItemPosition);

                boolean isPending = pendingUpdates.contains(newItem.getId());
                if (isPending) return true;

                boolean subGoalsChanged = !Objects.equals(oldItem.getSubGoals(), newItem.getSubGoals());

                return oldItem.isActive() == newItem.isActive() &&
                        oldItem.isMainGoalCompleted() == newItem.isMainGoalCompleted() && // Важная проверка
                        oldItem.getMainGoalText().equals(newItem.getMainGoalText()) &&
                        !subGoalsChanged;
            }
        });

        this.items = new ArrayList<>(newItems);
        diffResult.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_wish_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, @SuppressLint("RecyclerView") int position) {
        WishMapModel item = items.get(position);

        if (item.getId() != null) {
            ViewCompat.setTransitionName(holder.cardRoot, "wish_card_" + item.getId());
        }

        holder.tvTitle.setText(item.getMainGoalText());

        // 1. Настройка звезд (Прогресс)
        setupStars(holder, item);

        // 2. Очистка старых анимаций перед настройкой
        stopAnimation(holder);

        // 3. Логика 3-х состояний
        if (item.isMainGoalCompleted()) {
            // --- СОСТОЯНИЕ 3: ВЫПОЛНЕНО ---
            setupCompletedState(holder, item);
        } else {
            // --- СОСТОЯНИЕ 1 и 2: АКТИВНО / НЕАКТИВНО ---
            setupNextGoalText(holder, item); // Показываем следующую цель
            updateVisualState(holder, item.isActive()); // Красим в зеленый или серый
        }

        // Клик по карточке
        holder.cardRoot.setOnClickListener(v -> {
            if (isClickBlocked()) return;
            listener.onCardClicked(item, holder.cardRoot);
        });

        // Клик по кнопке активности
        holder.btnToggleActive.setOnClickListener(v -> {
            // Не даем переключать активность, если цель уже выполнена (опционально)
            if (item.isMainGoalCompleted()) return;

            if (isClickBlocked()) return;

            if (item.getId() != null) {
                pendingUpdates.add(item.getId());
                mainHandler.postDelayed(() -> pendingUpdates.remove(item.getId()), 2000);
            }

            boolean newState = !item.isActive();
            item.setActive(newState);
            updateVisualState(holder, newState);

            v.animate()
                    .scaleX(0.8f).scaleY(0.8f)
                    .setDuration(100)
                    .withEndAction(() -> {
                        v.animate()
                                .scaleX(1.1f).scaleY(1.1f)
                                .setInterpolator(new OvershootInterpolator())
                                .setDuration(150)
                                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                                .start();
                    }).start();

            listener.onActiveToggleClicked(item, position);
        });
    }

    // --- ЛОГИКА ВЫПОЛНЕННОГО СОСТОЯНИЯ ---
    private void setupCompletedState(ViewHolder holder, WishMapModel item) {
        int goldColor = Color.parseColor("#FFD700"); // Золотой
        int whiteColor = Color.WHITE;

        // Фон и стили
        holder.cardRoot.setCardBackgroundColor(whiteColor);
        holder.cardRoot.setStrokeColor(goldColor);
        holder.cardRoot.setStrokeWidth((int) (3 * context.getResources().getDisplayMetrics().density)); // Жирнее обводка

        holder.contentContainer.setAlpha(1.0f);
        holder.ivChevron.setAlpha(1.0f);
        holder.ivChevron.setColorFilter(goldColor);

        // Кнопка слева превращается в золотую звезду/галочку
        holder.btnToggleActive.setCardBackgroundColor(goldColor);
        holder.ivPowerIcon.setImageResource(R.drawable.ic_star); // Или кубок
        holder.ivPowerIcon.setColorFilter(Color.WHITE);

        // Текст "Цель закрыта"
        holder.tvNextSubgoal.setText("Цель закрыта! Нажмите, чтобы забрать награду");
        holder.tvNextSubgoal.setTextColor(goldColor);
        holder.tvNextSubgoal.setTypeface(null, android.graphics.Typeface.BOLD);

        // --- ПУЛЬСАЦИЯ ОБВОДКИ ---
        ObjectAnimator pulseAnimator = ObjectAnimator.ofArgb(
                holder.cardRoot,
                "strokeColor",
                goldColor,
                Color.parseColor("#FFF8E1") // Светло-золотой/бежевый
        );
        pulseAnimator.setDuration(1000);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.start();

        activeAnimators.put(holder.hashCode(), pulseAnimator);
    }

    private void stopAnimation(ViewHolder holder) {
        ObjectAnimator animator = activeAnimators.remove(holder.hashCode());
        if (animator != null) {
            animator.cancel();
            // Сброс цвета обводки к дефолтному, чтобы не застрял
            holder.cardRoot.setStrokeColor(Color.TRANSPARENT);
        }
    }

    // При откреплении View от окна обязательно останавливаем анимацию
    @Override
    public void onViewDetachedFromWindow(@NonNull ViewHolder holder) {
        super.onViewDetachedFromWindow(holder);
        stopAnimation(holder);
    }

    private void setupStars(ViewHolder holder, WishMapModel item) {
        holder.llStarsContainer.removeAllViews();
        List<Map<String, Object>> subGoals = item.getSubGoals();

        if (subGoals != null && !subGoals.isEmpty()) {
            List<Map<String, Object>> sortedSubGoals = new ArrayList<>(subGoals);
            sortSubGoalsByDate(sortedSubGoals);

            int starSize = (int) (18 * context.getResources().getDisplayMetrics().density);
            int marginEnd = (int) (4 * context.getResources().getDisplayMetrics().density);

            // Если цель выполнена целиком, все звезды золотые
            int activeColor = item.isMainGoalCompleted()
                    ? Color.parseColor("#FFD700")
                    : ContextCompat.getColor(context, R.color.tab_color_daily);

            int inactiveColor = Color.parseColor("#E0E0E0");

            for (Map<String, Object> goal : sortedSubGoals) {
                ImageView star = new ImageView(context);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(starSize, starSize);
                params.setMargins(0, 0, marginEnd, 0);
                star.setLayoutParams(params);
                star.setImageResource(R.drawable.ic_star_small);

                boolean isCompleted = goal.containsKey("completed") && (Boolean) goal.get("completed");

                // Если главная цель выполнена, подцели тоже считаем визуально "горящими"
                if (isCompleted || item.isMainGoalCompleted()) {
                    star.setColorFilter(activeColor);
                    star.setAlpha(1.0f);
                } else {
                    star.setColorFilter(inactiveColor);
                    star.setAlpha(1.0f);
                }

                holder.llStarsContainer.addView(star);
            }
        }
    }

    private void setupNextGoalText(ViewHolder holder, WishMapModel item) {
        // Сброс стиля текста (на случай если переиспользуется после Completed State)
        holder.tvNextSubgoal.setTextColor(Color.parseColor("#757575"));
        holder.tvNextSubgoal.setTypeface(null, android.graphics.Typeface.NORMAL);

        List<Map<String, Object>> subGoals = item.getSubGoals();
        String nextGoalText;

        if (subGoals != null && !subGoals.isEmpty()) {
            List<Map<String, Object>> sortedSubGoals = new ArrayList<>(subGoals);
            sortSubGoalsByDate(sortedSubGoals);

            Map<String, Object> nextGoal = null;
            for (Map<String, Object> goal : sortedSubGoals) {
                boolean isCompleted = goal.containsKey("completed") && (Boolean) goal.get("completed");
                if (!isCompleted) {
                    nextGoal = goal;
                    break;
                }
            }

            if (nextGoal != null) {
                String dateStr = (String) nextGoal.get("date");
                String formattedDate = formatDateForDisplay(dateStr);
                nextGoalText = "Следующая цель " + formattedDate;
            } else {
                String mainDate = formatDateForDisplay(item.getMainGoalDate());
                nextGoalText = "Финал: " + mainDate;
            }
        } else {
            String mainDate = formatDateForDisplay(item.getMainGoalDate());
            nextGoalText = "Срок до " + mainDate;
        }

        holder.tvNextSubgoal.setText(nextGoalText);
    }

    private void sortSubGoalsByDate(List<Map<String, Object>> list) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Collections.sort(list, (o1, o2) -> {
            String d1 = (String) o1.get("date");
            String d2 = (String) o2.get("date");
            if (d1 == null) return -1;
            if (d2 == null) return 1;
            try {
                return Objects.requireNonNull(sdf.parse(d1)).compareTo(sdf.parse(d2));
            } catch (ParseException e) {
                return 0;
            }
        });
    }

    private String formatDateForDisplay(String dateStr) {
        if (dateStr == null) return "";
        SimpleDateFormat serverFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat displayFormat = new SimpleDateFormat("d MMMM", new Locale("ru"));
        try {
            Date date = serverFormat.parse(dateStr);
            return displayFormat.format(Objects.requireNonNull(date));
        } catch (ParseException e) {
            return dateStr;
        }
    }

    private void updateVisualState(ViewHolder holder, boolean isActive) {
        int colorActive = ContextCompat.getColor(context, R.color.primary_green);
        int colorInactive = Color.parseColor("#B0BEC5");
        int bgActive = Color.WHITE;
        int bgInactive = Color.parseColor("#F5F7FA");

        // Убираем обводку, если она осталась от анимации, устанавливаем стандартную для активного состояния
        holder.cardRoot.setStrokeColor(isActive ? colorActive : Color.TRANSPARENT);

        if (isActive) {
            holder.cardRoot.setCardBackgroundColor(bgActive);
            holder.cardRoot.setStrokeWidth((int) (2 * context.getResources().getDisplayMetrics().density));

            holder.btnToggleActive.setCardBackgroundColor(colorActive);
            holder.ivPowerIcon.setImageResource(R.drawable.ic_check);
            holder.ivPowerIcon.setColorFilter(Color.WHITE);

            holder.contentContainer.setAlpha(1.0f);
            holder.ivChevron.setAlpha(0.3f);
            holder.ivChevron.setColorFilter(Color.BLACK); // Возвращаем черный цвет
        } else {
            holder.cardRoot.setCardBackgroundColor(bgInactive);
            holder.cardRoot.setStrokeWidth(0);

            holder.btnToggleActive.setCardBackgroundColor(colorInactive);
            holder.ivPowerIcon.setImageResource(R.drawable.ic_plus);
            holder.ivPowerIcon.setColorFilter(Color.WHITE);

            holder.contentContainer.setAlpha(0.5f);
            holder.ivChevron.setAlpha(0.1f);
            holder.ivChevron.setColorFilter(Color.BLACK);
        }
    }

    private boolean isClickBlocked() {
        long currentTime = SystemClock.elapsedRealtime();
        if (currentTime - lastClickTime < CLICK_DEBOUNCE_DELAY) {
            return true;
        }
        lastClickTime = currentTime;
        return false;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardRoot;
        CardView btnToggleActive;
        ImageView ivPowerIcon, ivChevron;
        TextView tvTitle, tvNextSubgoal;
        LinearLayout contentContainer, llStarsContainer;

        ViewHolder(View itemView) {
            super(itemView);
            cardRoot = itemView.findViewById(R.id.card_root);
            btnToggleActive = itemView.findViewById(R.id.btn_toggle_active);
            ivPowerIcon = itemView.findViewById(R.id.iv_power_icon);
            tvTitle = itemView.findViewById(R.id.tv_card_title);
            tvNextSubgoal = itemView.findViewById(R.id.tv_next_subgoal);
            contentContainer = itemView.findViewById(R.id.content_container);
            llStarsContainer = itemView.findViewById(R.id.ll_stars_container);
            ivChevron = itemView.findViewById(R.id.iv_chevron);
        }
    }
}