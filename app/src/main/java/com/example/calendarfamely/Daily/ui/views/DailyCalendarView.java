package com.example.calendarfamely.Daily.ui.views;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.calendarfamely.R;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class DailyCalendarView extends LinearLayout {

    // --- Поля данных ---
    private Calendar displayedDate = Calendar.getInstance();
    private Calendar selectedDate = Calendar.getInstance();
    private Calendar today = Calendar.getInstance();

    private Set<String> taskDates = new HashSet<>();
    private Set<String> incompleteSubGoalDates = new HashSet<>();
    private Set<String> completedSubGoalDates = new HashSet<>();

    private Map<String, List<Boolean>> mainGoalsMap = new HashMap<>();

    // --- Поля View ---
    private GridLayout calendarGrid;
    private final List<TextView> weekDayHeaders = new ArrayList<>();
    private final List<DailyViewHolder> dayViewHolders = new ArrayList<>();
    private int otherMonthColor;

    // --- Поля Анимации ---
    private Handler animationHandler = new Handler(Looper.getMainLooper());
    private List<ImageView> visibleSubGoalStars = new ArrayList<>();
    private Animation subGoalAnimation;

    // --- Константы ---
    private boolean highlightWeekends = true;
    private static final String[] WEEK_DAYS = {"пн", "вт", "ср", "чт", "пт", "сб", "вс"};

    // --- ViewHolder ---
    private static class DailyViewHolder {
        final FrameLayout dayView;
        final ImageView todayBackground;
        final ImageView eventBackground;
        final ImageView eventBackgroundToday;
        final ImageView selectionOverlay;
        final TextView dayNumber;
        final ImageView markerProduction;
        final ImageView markerAcademic;
        final ImageView ivCategoryMarker;
        final FrameLayout categoryMarkerContainer;

        // ЕДИНЫЙ СПИСОК СНИЗУ
        LinearLayout bottomStarsContainer;

        DailyViewHolder(View view) {
            dayView = (FrameLayout) view;
            todayBackground = view.findViewById(R.id.today_background);
            eventBackground = view.findViewById(R.id.event_background);
            eventBackgroundToday = view.findViewById(R.id.event_background_today);
            selectionOverlay = view.findViewById(R.id.selection_overlay);
            dayNumber = view.findViewById(R.id.day_number);
            markerProduction = view.findViewById(R.id.marker_production);
            markerAcademic = view.findViewById(R.id.marker_academic);
            ivCategoryMarker = view.findViewById(R.id.iv_category_marker);
            categoryMarkerContainer = view.findViewById(R.id.category_marker_container);
        }
    }

    public interface OnDateSelectedListener {
        void onDateSelected(Calendar date);
    }
    private OnDateSelectedListener onDateSelectedListener;
    public void setOnDateSelectedListener(OnDateSelectedListener listener) {
        this.onDateSelectedListener = listener;
    }

    public void setDate(Calendar dateToDisplay, Calendar currentlySelectedDate) {
        if (dateToDisplay != null) {
            this.displayedDate = (Calendar) dateToDisplay.clone();
        } else {
            this.displayedDate = Calendar.getInstance();
        }
        if (currentlySelectedDate != null) {
            this.selectedDate = (Calendar) currentlySelectedDate.clone();
        } else {
            this.selectedDate = null;
        }
    }

    public void clearCalendar() {
        if (dayViewHolders.isEmpty()) return;
        for (int i = 0; i < 42; i++) {
            resetHolder(dayViewHolders.get(i));
        }
    }

    public void setEventDates(Set<String> dates) {
        this.taskDates = (dates != null) ? dates : new HashSet<>();
    }

    public void setWishMapData(Map<String, List<Boolean>> mainGoals,
                               Set<String> incompleteDates,
                               Set<String> completedDates) {
        int currentYear = displayedDate.get(Calendar.YEAR);
        int currentMonth = displayedDate.get(Calendar.MONTH);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        this.mainGoalsMap.clear();

        if (mainGoals != null) {
            for (Map.Entry<String, List<Boolean>> entry : mainGoals.entrySet()) {
                String dateStr = entry.getKey();
                try {
                    Calendar goalCal = Calendar.getInstance();
                    goalCal.setTime(sdf.parse(dateStr));
                    if (goalCal.get(Calendar.YEAR) == currentYear &&
                            goalCal.get(Calendar.MONTH) == currentMonth) {
                        this.mainGoalsMap.put(sdf.format(goalCal.getTime()), entry.getValue());
                    }
                } catch (Exception e) { e.printStackTrace(); }
            }
        }

        this.incompleteSubGoalDates.clear();
        if (incompleteDates != null) {
            for (String date : incompleteDates) {
                try {
                    Calendar c = Calendar.getInstance();
                    c.setTime(sdf.parse(date));
                    if (c.get(Calendar.YEAR) == currentYear && c.get(Calendar.MONTH) == currentMonth) {
                        this.incompleteSubGoalDates.add(sdf.format(c.getTime()));
                    }
                } catch (Exception e) {}
            }
        }
        this.completedSubGoalDates.clear();
        if (completedDates != null) {
            for (String date : completedDates) {
                try {
                    Calendar c = Calendar.getInstance();
                    c.setTime(sdf.parse(date));
                    if (c.get(Calendar.YEAR) == currentYear && c.get(Calendar.MONTH) == currentMonth) {
                        this.completedSubGoalDates.add(sdf.format(c.getTime()));
                    }
                } catch (Exception e) {}
            }
        }
    }

    public DailyCalendarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);

        otherMonthColor = ContextCompat.getColor(getContext(), R.color.calendar_other_month);
        subGoalAnimation = AnimationUtils.loadAnimation(getContext(), R.anim.rotate_360);

        DisplayMetrics displayMetrics = new DisplayMetrics();
        WindowManager windowManager = (WindowManager) getContext().getSystemService(Context.WINDOW_SERVICE);
        windowManager.getDefaultDisplay().getMetrics(displayMetrics);
        float density = displayMetrics.density;
        int screenWidthPx = displayMetrics.widthPixels;
        int dayTextSizeSp = adjustTextSizeBasedOnResolution(screenWidthPx, 14, 1f);

        GridLayout weekGrid = new GridLayout(getContext());
        weekGrid.setColumnCount(7);
        weekGrid.setRowCount(1);
        weekGrid.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, (int) (40 * density)));

        for (String day : WEEK_DAYS) {
            TextView tv = createDayTextView(day, dayTextSizeSp);
            weekGrid.addView(tv);
            weekDayHeaders.add(tv);
        }
        addView(weekGrid);
        updateHeaderColors();

        calendarGrid = new GridLayout(getContext());
        calendarGrid.setColumnCount(7);
        calendarGrid.setRowCount(6);
        calendarGrid.setClipChildren(false);
        calendarGrid.setClipToPadding(false);
        addView(calendarGrid);

        LayoutInflater inflater = LayoutInflater.from(getContext());

        for (int i = 0; i < 42; i++) {
            FrameLayout cell = (FrameLayout) inflater.inflate(R.layout.daily_calendar_day_layout, calendarGrid, false);
            cell.setClipChildren(false);
            cell.setClipToPadding(false);
            int row = i / 7;
            int col = i % 7;
            int dayCellHeight = (int) (42 * density);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(row, GridLayout.FILL, 1f),
                    GridLayout.spec(col, GridLayout.FILL, 1f));
            params.width = 0;
            params.height = dayCellHeight;
            cell.setLayoutParams(params);

            DailyViewHolder holder = new DailyViewHolder(cell);
            addStarsToHolder(holder, cell, density);
            calendarGrid.addView(cell);
            dayViewHolders.add(holder);
        }
    }

    private void addStarsToHolder(DailyViewHolder holder, FrameLayout cell, float density) {
        LinearLayout bottomStarsContainer = new LinearLayout(getContext());
        bottomStarsContainer.setOrientation(LinearLayout.HORIZONTAL);
        bottomStarsContainer.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        bottomStarsContainer.setBackgroundColor(Color.TRANSPARENT);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.gravity = Gravity.BOTTOM;
        params.setMargins(0, 0, 0, (int)(2 * density));

        bottomStarsContainer.setLayoutParams(params);
        bottomStarsContainer.setTranslationZ(200f);

        cell.addView(bottomStarsContainer);
        holder.dayNumber.bringToFront();

        holder.bottomStarsContainer = bottomStarsContainer;

        holder.markerProduction.setVisibility(View.GONE);
        holder.markerAcademic.setVisibility(View.GONE);
        holder.categoryMarkerContainer.setVisibility(View.GONE);
    }

    private void resetHolder(DailyViewHolder holder) {
        holder.dayView.setVisibility(View.GONE);
        holder.dayView.setOnClickListener(null);
        holder.dayView.setBackground(null);
        holder.dayView.setTranslationZ(0f);
        holder.todayBackground.setVisibility(View.GONE);
        holder.eventBackground.setVisibility(View.GONE);
        holder.eventBackgroundToday.setVisibility(View.GONE);
        holder.selectionOverlay.setVisibility(View.GONE);
        holder.todayBackground.setImageResource(0);

        if (holder.bottomStarsContainer != null) {
            holder.bottomStarsContainer.removeAllViews();
            holder.bottomStarsContainer.setVisibility(View.GONE);
        }
    }

    private void updateHeaderColors() {
        if (getContext() == null || weekDayHeaders.size() != 7) return;
        int defaultColor = Color.LTGRAY;
        int weekendColor = ContextCompat.getColor(getContext(), R.color.calendar_weekend_red);
        for (int i = 0; i < weekDayHeaders.size(); i++) {
            TextView dayText = weekDayHeaders.get(i);
            boolean isWeekendHeader = (i == 5 || i == 6);
            if (isWeekendHeader && highlightWeekends) {
                dayText.setTextColor(weekendColor);
            } else {
                dayText.setTextColor(defaultColor);
            }
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animationHandler.removeCallbacks(animationRunnable);
        animationHandler.post(animationRunnable);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        animationHandler.removeCallbacks(animationRunnable);
    }

    private final Runnable animationRunnable = new Runnable() {
        @Override
        public void run() {
            if (!visibleSubGoalStars.isEmpty()) {
                List<ImageView> currentSubStars = new ArrayList<>(visibleSubGoalStars);
                for (ImageView star : currentSubStars) {
                    View parentStarCell = (View) star.getParent();
                    if (parentStarCell != null) parentStarCell.setTranslationZ(40f);
                    if (star.getAnimation() == null) {
                        star.startAnimation(subGoalAnimation);
                    }
                }
            }
            animationHandler.postDelayed(this, 2000);
        }
    };

    public void updateCalendar() {
        animationHandler.removeCallbacks(animationRunnable);

        if (dayViewHolders.isEmpty() || getContext() == null) return;

        visibleSubGoalStars.clear();

        Calendar cal = (Calendar) displayedDate.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.setFirstDayOfWeek(Calendar.MONDAY);
        int firstDayOfWeek = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7;
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        int taskColor = ContextCompat.getColor(getContext(), R.color.tab_color_events);
        boolean hideSixthRow = (firstDayOfWeek + daysInMonth <= 35);

        Calendar dayIterator = (Calendar) displayedDate.clone();
        dayIterator.set(Calendar.DAY_OF_MONTH, 1);
        dayIterator.setFirstDayOfWeek(Calendar.MONDAY);
        dayIterator.add(Calendar.DAY_OF_MONTH, -firstDayOfWeek);

        for (int i = 0; i < 42; i++) {
            DailyViewHolder holder = dayViewHolders.get(i);
            resetHolder(holder);

            if (hideSixthRow && i >= 35) {
                dayIterator.add(Calendar.DAY_OF_MONTH, 1);
                continue;
            }

            holder.dayView.setVisibility(View.VISIBLE);

            final int day = dayIterator.get(Calendar.DAY_OF_MONTH);
            final int month = dayIterator.get(Calendar.MONTH);
            final int year = dayIterator.get(Calendar.YEAR);
            final Calendar finalCal = (Calendar) dayIterator.clone();

            holder.dayNumber.setText(String.valueOf(day));

            if (month == displayedDate.get(Calendar.MONTH) && year == displayedDate.get(Calendar.YEAR)) {
                String dateKey = String.format(Locale.US, "%d-%02d-%02d", year, month + 1, day);

                boolean isToday = (day == today.get(Calendar.DAY_OF_MONTH) &&
                        month == today.get(Calendar.MONTH) &&
                        year == today.get(Calendar.YEAR));

                boolean isSelected = (selectedDate != null &&
                        day == selectedDate.get(Calendar.DAY_OF_MONTH) &&
                        month == selectedDate.get(Calendar.MONTH) &&
                        year == selectedDate.get(Calendar.YEAR));

                // --- ЛОГИКА ПРИОРИТЕТОВ (ОТОБРАЖЕНИЕ ТОЛЬКО ОДНОЙ ЗВЕЗДЫ) ---
                List<Boolean> mainGoals = mainGoalsMap.get(dateKey);
                boolean hasMainGoal = (mainGoals != null && !mainGoals.isEmpty());
                boolean hasIncompleteSubGoal = incompleteSubGoalDates.contains(dateKey);
                boolean hasCompletedSubGoal = completedSubGoalDates.contains(dateKey);

                boolean hasAnyGoals = hasMainGoal || hasIncompleteSubGoal || hasCompletedSubGoal;

                if (hasAnyGoals && holder.bottomStarsContainer != null) {
                    holder.bottomStarsContainer.setVisibility(View.VISIBLE);
                    holder.bottomStarsContainer.bringToFront();
                    holder.bottomStarsContainer.removeAllViews(); // Очищаем контейнер перед добавлением

                    int density = (int) getResources().getDisplayMetrics().density;
                    int margin = (int) (1 * density);

                    // ИСПОЛЬЗУЕМ ELSE IF ДЛЯ ВЫБОРА ТОЛЬКО ОДНОГО ВАРИАНТА

                    // 1. ЕСТЬ ГЛАВНАЯ ЦЕЛЬ (Рисуем большую звезду)
                    if (hasMainGoal) {
                        int mainStarSize = (int) (24 * density);
                        Boolean isCompleted = mainGoals.get(0);

                        ImageView star = createStarViewWithBackground(mainStarSize, isCompleted, density);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(mainStarSize, mainStarSize);
                        lp.setMargins(margin, 0, margin, 0);
                        star.setLayoutParams(lp);
                        holder.bottomStarsContainer.addView(star);
                    }
                    // 2. ИНАЧЕ, ЕСЛИ ЕСТЬ АКТИВНАЯ ПОДЦЕЛЬ (Рисуем желтую)
                    else if (hasIncompleteSubGoal) {
                        int subStarSize = (int) (19 * density);

                        ImageView yellowStar = new ImageView(getContext());
                        yellowStar.setImageResource(R.drawable.ic_star_small);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(subStarSize, subStarSize);
                        lp.setMargins(margin, 0, margin, 0);
                        lp.gravity = Gravity.CENTER_VERTICAL;
                        yellowStar.setLayoutParams(lp);
                        holder.bottomStarsContainer.addView(yellowStar);
                        visibleSubGoalStars.add(yellowStar);
                    }
                    // 3. ИНАЧЕ, ЕСЛИ ЕСТЬ ВЫПОЛНЕННАЯ ПОДЦЕЛЬ (Рисуем серую)
                    else if (hasCompletedSubGoal) {
                        int subStarSize = (int) (19 * density);

                        ImageView grayStar = new ImageView(getContext());
                        grayStar.setImageResource(R.drawable.ic_star_outline);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(subStarSize, subStarSize);
                        lp.setMargins(margin, 0, margin, 0);
                        lp.gravity = Gravity.CENTER_VERTICAL;
                        grayStar.setLayoutParams(lp);
                        holder.bottomStarsContainer.addView(grayStar);
                    }
                }

                // --- ФОНЫ ---
                int dayTextColor = Color.WHITE;

                if (isToday) {
                    holder.todayBackground.setImageResource(R.drawable.circle_today_daily);
                    holder.todayBackground.setVisibility(View.VISIBLE);
                    holder.dayNumber.setTextColor(ContextCompat.getColor(getContext(), R.color.white));
                } else if (isSelected) {
                    // Если есть ХОТЯ БЫ ОДНА цель, ставим обрезанный фон
                    if (hasAnyGoals) {
                        holder.selectionOverlay.setImageResource(R.drawable.selection_outline_clipped);
                    } else {
                        holder.selectionOverlay.setImageResource(R.drawable.selection_outline);
                    }

                    holder.selectionOverlay.setVisibility(View.VISIBLE);
                    holder.selectionOverlay.setTranslationZ(0f);
                    holder.dayNumber.setTextColor(Color.WHITE);
                } else {
                    int dayOfWeekColumn = i % 7;
                    boolean isWeekend = (dayOfWeekColumn == 5 || dayOfWeekColumn == 6);
                    if (highlightWeekends && isWeekend) {
                        dayTextColor = ContextCompat.getColor(getContext(), R.color.calendar_weekend_red);
                    }
                    holder.dayNumber.setTextColor(dayTextColor);
                }

                holder.dayView.setOnClickListener(v -> {
                    this.selectedDate = finalCal;
                    updateSelectionStatesOnly();
                    if (onDateSelectedListener != null) {
                        onDateSelectedListener.onDateSelected(finalCal);
                    }
                });

            } else {
                holder.dayNumber.setTextColor(otherMonthColor);
                holder.dayView.setOnClickListener(null);
            }
            dayIterator.add(Calendar.DAY_OF_MONTH, 1);
        }

        applyTaskBackgrounds(firstDayOfWeek, daysInMonth, taskColor);
        animationHandler.post(animationRunnable);
    }

    private ImageView createStarViewWithBackground(int size, boolean isCompleted, float density) {
        ImageView star = new ImageView(getContext());
        star.setImageResource(R.drawable.ic_star);

        int padding = (int)(3 * density);
        star.setPadding(padding, padding, padding, padding);

        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(6 * density);

        if (isCompleted) {
            background.setColor(Color.parseColor("#FFD700"));
            star.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        } else {
            background.setColor(Color.parseColor("#4DFFC107"));
            star.setColorFilter(Color.parseColor("#FFC107"), PorterDuff.Mode.SRC_IN);
            background.setStroke((int)(1*density), Color.parseColor("#FFC107"));
        }

        star.setBackground(background);
        return star;
    }

    public void updateSelectionStatesOnly() {
        Calendar cal = (Calendar) displayedDate.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.setFirstDayOfWeek(Calendar.MONDAY);
        int firstDayOfWeek = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7;

        Calendar dayIterator = (Calendar) displayedDate.clone();
        dayIterator.set(Calendar.DAY_OF_MONTH, 1);
        dayIterator.setFirstDayOfWeek(Calendar.MONDAY);
        dayIterator.add(Calendar.DAY_OF_MONTH, -firstDayOfWeek);

        for (int i = 0; i < 42; i++) {
            DailyViewHolder holder = dayViewHolders.get(i);
            if (holder.dayView.getVisibility() == View.VISIBLE) {

                String dateKey = String.format(Locale.US, "%d-%02d-%02d",
                        dayIterator.get(Calendar.YEAR),
                        dayIterator.get(Calendar.MONTH) + 1,
                        dayIterator.get(Calendar.DAY_OF_MONTH));

                boolean isSelected = (selectedDate != null &&
                        dayIterator.get(Calendar.DAY_OF_MONTH) == selectedDate.get(Calendar.DAY_OF_MONTH) &&
                        dayIterator.get(Calendar.MONTH) == selectedDate.get(Calendar.MONTH) &&
                        dayIterator.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR));

                if (isSelected) {
                    List<Boolean> mainGoals = mainGoalsMap.get(dateKey);
                    boolean hasMain = (mainGoals != null && !mainGoals.isEmpty());
                    boolean hasIncomplete = incompleteSubGoalDates.contains(dateKey);
                    boolean hasCompleted = completedSubGoalDates.contains(dateKey);
                    boolean hasAny = hasMain || hasIncomplete || hasCompleted;

                    if (hasAny) {
                        holder.selectionOverlay.setImageResource(R.drawable.selection_outline_clipped);
                    } else {
                        holder.selectionOverlay.setImageResource(R.drawable.selection_outline);
                    }
                    holder.selectionOverlay.setVisibility(View.VISIBLE);
                } else {
                    holder.selectionOverlay.setVisibility(View.GONE);
                }

                holder.selectionOverlay.setTranslationZ(0f);
                if (holder.bottomStarsContainer != null && holder.bottomStarsContainer.getVisibility() == View.VISIBLE) {
                    holder.bottomStarsContainer.bringToFront();
                }
            }
            dayIterator.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    private void applyTaskBackgrounds(int firstDayOfWeek, int daysInMonth, int taskColor) {
        for (int row = 0; row < 6; row++) {
            List<Integer> taskInRow = new ArrayList<>();
            for (int col = 0; col < 7; col++) {
                int pos = row * 7 + col;
                int day = pos - firstDayOfWeek + 1;
                if (day >= 1 && day <= daysInMonth) {
                    String fullDate = getFullDateForDay(day);
                    if (taskDates.contains(fullDate)) {
                        taskInRow.add(day);
                    }
                }
            }
            List<List<Integer>> rowGroups = new ArrayList<>();
            List<Integer> group = new ArrayList<>();
            int prev = -1;
            for (int d : taskInRow) {
                if (prev == -1 || d == prev + 1) {
                    group.add(d);
                    prev = d;
                } else {
                    rowGroups.add(group);
                    group = new ArrayList<>();
                    group.add(d);
                    prev = d;
                }
            }
            if (!group.isEmpty()) rowGroups.add(group);

            for (List<Integer> g : rowGroups) {
                int size = g.size();
                if (size == 1) {
                    int holderIndex = firstDayOfWeek + g.get(0) - 1;
                    if (holderIndex >= 0 && holderIndex < dayViewHolders.size()) {
                        DailyViewHolder holder = dayViewHolders.get(holderIndex);
                        holder.dayView.setBackgroundResource(R.drawable.daily_task_single_padded);
                        holder.dayView.getBackground().mutate().setColorFilter(taskColor, PorterDuff.Mode.SRC_IN);
                    }
                } else {
                    for (int i = 0; i < size; i++) {
                        int holderIndex = firstDayOfWeek + g.get(i) - 1;
                        if (holderIndex < 0 || holderIndex >= dayViewHolders.size()) continue;
                        DailyViewHolder holder = dayViewHolders.get(holderIndex);

                        if (i == 0) holder.dayView.setBackgroundResource(R.drawable.daily_task_left_padded);
                        else if (i == size - 1) holder.dayView.setBackgroundResource(R.drawable.daily_task_right_padded);
                        else holder.dayView.setBackgroundResource(R.drawable.daily_task_middle_padded);

                        holder.dayView.getBackground().mutate().setColorFilter(taskColor, PorterDuff.Mode.SRC_IN);
                    }
                }
            }
        }
    }

    private int adjustTextSizeBasedOnResolution(int screenWidthPx, int baseSizeSp, float scaleFactor) {
        return (int) (baseSizeSp + (screenWidthPx / 1000f) * scaleFactor);
    }

    private TextView createDayTextView(String text, int textSizeSp) {
        float density = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        int paddingPx = (int) (8 * density);
        tv.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);
        tv.setTextColor(Color.WHITE);
        tv.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
        if (textSizeSp > 0) tv.setTextSize(textSizeSp);

        int minSizePx = (int) (40 * density);
        tv.setMinWidth(minSizePx);
        tv.setMinHeight(minSizePx);
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f)
        );
        params.width = 0;
        params.height = minSizePx;
        tv.setLayoutParams(params);
        return tv;
    }

    public String getFullDateForDay(int day) {
        return String.format(Locale.US, "%d-%02d-%02d",
                displayedDate.get(Calendar.YEAR),
                displayedDate.get(Calendar.MONTH) + 1,
                day);
    }

    public String getSelectedFullDate() {
        if (selectedDate == null) return null;
        return String.format(Locale.US, "%d-%02d-%02d",
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH) + 1,
                selectedDate.get(Calendar.DAY_OF_MONTH));
    }

    public ImageView findSubGoalStarForDate(String dateKey) {
        for (DailyViewHolder holder : dayViewHolders) {
            if (holder.dayView.getVisibility() != View.VISIBLE) continue;
            String dayStr = holder.dayNumber.getText().toString();
            if (dayStr.isEmpty() || holder.dayNumber.getTextColors().getDefaultColor() == otherMonthColor) continue;
            try {
                int day = Integer.parseInt(dayStr);
                String currentKey = getFullDateForDay(day);
                if (dateKey.equals(currentKey)) {
                    if (holder.bottomStarsContainer != null && holder.bottomStarsContainer.getChildCount() > 0) {
                        for(int i=0; i<holder.bottomStarsContainer.getChildCount(); i++){
                            View v = holder.bottomStarsContainer.getChildAt(i);
                            if(v instanceof ImageView && v.getBackground() == null) return (ImageView) v;
                        }
                    }
                }
            } catch (NumberFormatException e) { }
        }
        return null;
    }

    public ImageView findMainGoalStarForDate(String dateKey) {
        for (DailyViewHolder holder : dayViewHolders) {
            if (holder.dayView.getVisibility() != View.VISIBLE) continue;
            String dayStr = holder.dayNumber.getText().toString();
            if (dayStr.isEmpty() || holder.dayNumber.getTextColors().getDefaultColor() == otherMonthColor) continue;
            try {
                int day = Integer.parseInt(dayStr);
                String currentKey = getFullDateForDay(day);
                if (dateKey.equals(currentKey)) {
                    if (holder.bottomStarsContainer != null && holder.bottomStarsContainer.getChildCount() > 0) {
                        View v = holder.bottomStarsContainer.getChildAt(0);
                        if(v instanceof ImageView) return (ImageView) v;
                    }
                }
            } catch (NumberFormatException e) { }
        }
        return null;
    }
}