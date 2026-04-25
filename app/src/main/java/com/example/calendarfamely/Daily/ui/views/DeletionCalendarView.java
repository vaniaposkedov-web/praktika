package com.example.calendarfamely.Daily.ui.views;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.bumptech.glide.Glide;
import com.example.calendarfamely.R;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class DeletionCalendarView extends LinearLayout {

    private static final String TAG = "DeletionCalendarView";
    private static final String STORAGE_PATH_BASE = "gs://schoolproject-730ec.firebasestorage.app/daily_photo/";

    private final Calendar displayedDate = Calendar.getInstance();
    private final Calendar today = Calendar.getInstance();
    private TextView monthYearText;
    private GridLayout calendarGrid;
    private ImageView monthBackgroundImage;
    private final Set<String> multiSelectedDates = new HashSet<>();
    private Set<String> taskDates = new HashSet<>();
    private boolean isClickable = false;
    private boolean isSingleSelectionMode = false;

    private static final String[] MONTHS = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };
    private static final String[] WEEK_DAYS = {"пн", "вт", "ср", "чт", "пт", "сб", "вс"};

    // ViewHolder адаптирован под daily_calendar_day_layout.xml
    private static class DeletionViewHolder {
        final FrameLayout dayView;
        final ImageView todayBackground;
        // eventBackground и eventBackgroundToday есть в разметке, но для задач мы красим dayView
        final ImageView selectionOverlay;
        final TextView dayNumber;

        DeletionViewHolder(View view) {
            dayView = (FrameLayout) view;
            todayBackground = view.findViewById(R.id.today_background);
            selectionOverlay = view.findViewById(R.id.selection_overlay);
            dayNumber = view.findViewById(R.id.day_number);

            // Скрываем лишнее, если оно есть в разметке
            View markerProd = view.findViewById(R.id.marker_production);
            if (markerProd != null) markerProd.setVisibility(View.GONE);

            View markerAcad = view.findViewById(R.id.marker_academic);
            if (markerAcad != null) markerAcad.setVisibility(View.GONE);

            View catContainer = view.findViewById(R.id.category_marker_container);
            if (catContainer != null) catContainer.setVisibility(View.GONE);
        }
    }

    public interface OnSelectionChangedListener {
        void onSelectionChanged(Set<String> selectedDates);
    }
    private OnSelectionChangedListener onSelectionChangedListener;

    public void setOnSelectionChangedListener(OnSelectionChangedListener listener) {
        this.onSelectionChangedListener = listener;
    }

    public DeletionCalendarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public void setSingleSelectionMode(boolean isSingle) {
        this.isSingleSelectionMode = isSingle;
        clearSelection();
    }

    public void setDatesClickable(boolean clickable) {
        this.isClickable = clickable;
    }

    public void setTaskDates(Set<String> dates) {
        this.taskDates = dates;
        updateCalendar();
    }

    public void setSelectedDates(Set<String> dates) {
        multiSelectedDates.clear();
        if (dates != null) {
            multiSelectedDates.addAll(dates);
        }
        updateCalendar();
    }

    public void clearSelection() {
        multiSelectedDates.clear();
        updateCalendar();
        if (onSelectionChangedListener != null) {
            onSelectionChangedListener.onSelectionChanged(multiSelectedDates);
        }
    }

    private void init() {
        setOrientation(VERTICAL);

        DisplayMetrics displayMetrics = new DisplayMetrics();
        WindowManager windowManager = (WindowManager) getContext().getSystemService(Context.WINDOW_SERVICE);
        windowManager.getDefaultDisplay().getMetrics(displayMetrics);
        float density = displayMetrics.density;

        int buttonIconSizePx = (int) (36 * density);
        int buttonHitAreaPx = (int) (50 * density);
        int padding2dp = (int) (2 * density);
        int padding12dp = (int) (12 * density);
        int monthBaseTextSizeSp = 18;
        int headerHeightPx = (int) (60 * density);
        int buttonsContainerWidth = (int) (120 * density);

        CardView headerCard = new CardView(getContext());
        headerCard.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        headerCard.setCardElevation(4f);
        headerCard.setRadius(16f);
        headerCard.setClipToOutline(true);

        monthBackgroundImage = new ImageView(getContext());
        monthBackgroundImage.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, headerHeightPx));
        monthBackgroundImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        headerCard.addView(monthBackgroundImage);

        FrameLayout controlsLayout = new FrameLayout(getContext());
        controlsLayout.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, headerHeightPx));
        controlsLayout.setPadding(padding2dp, padding2dp, padding2dp, padding2dp);

        CardView textCard = new CardView(getContext());
        textCard.setRadius(12f * density);
        textCard.setCardBackgroundColor(Color.WHITE);
        textCard.setCardElevation(2f);

        FrameLayout.LayoutParams textCardParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
        );
        textCardParams.gravity = Gravity.START | Gravity.BOTTOM;
        textCardParams.setMargins(padding12dp, 0, buttonsContainerWidth, padding12dp);
        textCard.setLayoutParams(textCardParams);

        monthYearText = new TextView(getContext());
        monthYearText.setText(getMonthYearString());
        monthYearText.setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM);
        monthYearText.setAutoSizeTextTypeUniformWithConfiguration(
                (int) (12 * density),
                (int) (monthBaseTextSizeSp * density),
                (int) (1 * density),
                TypedValue.COMPLEX_UNIT_PX);
        monthYearText.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        monthYearText.setTextColor(getResources().getColor(R.color.tab_color_daily));
        monthYearText.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
        monthYearText.setPadding(padding12dp, padding2dp, padding12dp, padding2dp);
        monthYearText.setSingleLine(true);
        textCard.addView(monthYearText);

        controlsLayout.addView(textCard);

        LinearLayout buttonsContainer = new LinearLayout(getContext());
        buttonsContainer.setOrientation(HORIZONTAL);
        buttonsContainer.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout.LayoutParams buttonsParams = new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        buttonsParams.gravity = Gravity.END | Gravity.TOP;
        buttonsParams.setMargins(0, padding12dp, padding12dp, 0);
        buttonsContainer.setLayoutParams(buttonsParams);

        ImageView prevButton = createArrowButton(R.drawable.ic_chevron_left, true, buttonIconSizePx, buttonHitAreaPx);
        ImageView nextButton = createArrowButton(R.drawable.ic_chevron_right, false, buttonIconSizePx, buttonHitAreaPx);

        prevButton.setOnClickListener(v -> navigateMonth(-1));
        nextButton.setOnClickListener(v -> navigateMonth(1));

        buttonsContainer.addView(prevButton);
        buttonsContainer.addView(nextButton);
        controlsLayout.addView(buttonsContainer);

        headerCard.addView(controlsLayout);
        addView(headerCard);

        GridLayout weekGrid = new GridLayout(getContext());
        weekGrid.setColumnCount(7);
        weekGrid.setRowCount(1);
        int dayTextSizeSp = (int) (14 + (displayMetrics.widthPixels / 1000f) * 1f);
        weekGrid.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, (int) (40 * density)));

        int weekendColor = ContextCompat.getColor(getContext(), R.color.calendar_weekend_red);
        int defaultHeaderColor = Color.LTGRAY;

        for (int i = 0; i < WEEK_DAYS.length; i++) {
            String day = WEEK_DAYS[i];
            TextView tv = createDayHeaderTextView(day, dayTextSizeSp);
            if (i == 5 || i == 6) {
                tv.setTextColor(weekendColor);
            } else {
                tv.setTextColor(defaultHeaderColor);
            }
            weekGrid.addView(tv);
        }
        addView(weekGrid);

        calendarGrid = new GridLayout(getContext());
        calendarGrid.setColumnCount(7);
        calendarGrid.setRowCount(6);
        // Отключаем обрезку для теней/эффектов
        calendarGrid.setClipChildren(false);
        calendarGrid.setClipToPadding(false);
        addView(calendarGrid);

        updateCalendar();
    }

    private void navigateMonth(int amount) {
        displayedDate.add(Calendar.MONTH, amount);
        monthYearText.setText(getMonthYearString());
        updateCalendar();
    }

    private String getMonthYearString() {
        int month = displayedDate.get(Calendar.MONTH);
        int year = displayedDate.get(Calendar.YEAR);
        return MONTHS[month] + " " + year;
    }

    public void updateCalendar() {
        calendarGrid.removeAllViews();
        updateMonthImage();
        Calendar calendar = (Calendar) displayedDate.clone();
        calendar.set(Calendar.DAY_OF_MONTH, 1);

        int firstDayOfWeekRaw = calendar.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY;
        if (firstDayOfWeekRaw < 0) firstDayOfWeekRaw += 7;

        final int firstDayOfWeek = firstDayOfWeekRaw;
        final int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);

        final Map<Integer, DeletionViewHolder> dayToCell = new HashMap<>();

        // Пустые ячейки
        for (int i = 0; i < firstDayOfWeek; i++) {
            calendarGrid.addView(createDayCell("").dayView);
        }

        // Дни месяца
        for (int day = 1; day <= daysInMonth; day++) {
            final String fullDate = getFullDateForDay(day);
            boolean hasTask = taskDates.contains(fullDate);

            DeletionViewHolder holder = createDayCell(String.valueOf(day));

            holder.dayView.setOnClickListener(v -> {
                if (isClickable) {
                    if (hasTask) {
                        if (isSingleSelectionMode) {
                            multiSelectedDates.clear();
                            multiSelectedDates.add(fullDate);
                        } else {
                            if (multiSelectedDates.contains(fullDate)) {
                                multiSelectedDates.remove(fullDate);
                            } else {
                                multiSelectedDates.add(fullDate);
                            }
                        }
                        redrawDayCells(firstDayOfWeek, daysInMonth, dayToCell);

                        if (onSelectionChangedListener != null) {
                            onSelectionChangedListener.onSelectionChanged(multiSelectedDates);
                        }
                    } else {
                        Toast.makeText(getContext(), "На эту дату нет задач", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(getContext(), "Сначала выберите режим удаления", Toast.LENGTH_SHORT).show();
                }
            });

            calendarGrid.addView(holder.dayView);
            dayToCell.put(day, holder);
        }
        redrawDayCells(firstDayOfWeek, daysInMonth, dayToCell);
    }

    private void redrawDayCells(int firstDayOfWeek, int daysInMonth, Map<Integer, DeletionViewHolder> dayToCell) {
        if (getContext() == null) return;

        int taskColor = ContextCompat.getColor(getContext(), R.color.tab_color_events);
        int weekendColor = ContextCompat.getColor(getContext(), R.color.calendar_weekend_red);

        // 1. Сброс
        for (DeletionViewHolder holder : dayToCell.values()) {
            holder.dayView.setBackground(null);
            holder.todayBackground.setVisibility(View.GONE);
            holder.selectionOverlay.setVisibility(View.GONE);
            holder.todayBackground.setImageResource(0);
        }

        // 2. Логика полос задач (Stripes)
        for (int row = 0; row < 6; row++) {
            List<Integer> taskInRow = new ArrayList<>();
            for (int col = 0; col < 7; col++) {
                int pos = row * 7 + col;
                int day = pos - firstDayOfWeek + 1;
                if (day >= 1 && day <= daysInMonth && taskDates.contains(getFullDateForDay(day))) {
                    taskInRow.add(day);
                }
            }

            if (taskInRow.isEmpty()) continue;
            List<List<Integer>> rowGroups = groupConsecutiveDays(taskInRow);

            for (List<Integer> group : rowGroups) {
                // Используем _padded ресурсы, которые мы создали ранее
                if (group.size() == 1) {
                    DeletionViewHolder holder = dayToCell.get(group.get(0));
                    if (holder != null) {
                        holder.dayView.setBackgroundResource(R.drawable.daily_task_single_padded);
                        holder.dayView.getBackground().mutate().setColorFilter(taskColor, PorterDuff.Mode.SRC_IN);
                    }
                } else {
                    DeletionViewHolder holderLeft = dayToCell.get(group.get(0));
                    if (holderLeft != null) {
                        holderLeft.dayView.setBackgroundResource(R.drawable.daily_task_left_padded);
                        holderLeft.dayView.getBackground().mutate().setColorFilter(taskColor, PorterDuff.Mode.SRC_IN);
                    }

                    DeletionViewHolder holderRight = dayToCell.get(group.get(group.size() - 1));
                    if (holderRight != null) {
                        holderRight.dayView.setBackgroundResource(R.drawable.daily_task_right_padded);
                        holderRight.dayView.getBackground().mutate().setColorFilter(taskColor, PorterDuff.Mode.SRC_IN);
                    }

                    for (int i = 1; i < group.size() - 1; i++) {
                        DeletionViewHolder holderMiddle = dayToCell.get(group.get(i));
                        if (holderMiddle != null) {
                            holderMiddle.dayView.setBackgroundResource(R.drawable.daily_task_middle_padded);
                            holderMiddle.dayView.getBackground().mutate().setColorFilter(taskColor, PorterDuff.Mode.SRC_IN);
                        }
                    }
                }
            }
        }

        // 3. Слои "Сегодня" и "Выбрано" (Матрешка)
        for (int day = 1; day <= daysInMonth; day++) {
            DeletionViewHolder holder = dayToCell.get(day);
            if (holder == null) {
                int gridIndex = firstDayOfWeek + day - 1;
                if (gridIndex < calendarGrid.getChildCount()) {
                    calendarGrid.getChildAt(gridIndex).setVisibility(View.INVISIBLE);
                }
                continue;
            }

            holder.dayView.setVisibility(View.VISIBLE);
            String dateKey = getFullDateForDay(day);

            boolean isToday = (day == today.get(Calendar.DAY_OF_MONTH) &&
                    displayedDate.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
                    displayedDate.get(Calendar.YEAR) == today.get(Calendar.YEAR));
            boolean isSelected = multiSelectedDates.contains(dateKey);
            boolean hasTask = taskDates.contains(dateKey);

            int gridPosition = firstDayOfWeek + day - 1;
            int dayOfWeekColumn = gridPosition % 7;
            boolean isWeekend = (dayOfWeekColumn == 5 || dayOfWeekColumn == 6);

            // Слой "Сегодня" - теперь это ImageView внутри, а не фон родителя
            if (isToday) {
                holder.todayBackground.setImageResource(R.drawable.circle_today_daily);
                holder.todayBackground.setVisibility(View.VISIBLE);
            }

            // Слой "Выбрано"
            if (isSelected) {
                holder.selectionOverlay.setVisibility(View.VISIBLE);
            }

            // Цвет текста
            if (isToday) {
                // Для "Сегодня" всегда белый текст (так как фон синий)
                holder.dayNumber.setTextColor(Color.WHITE);
            } else if (isWeekend && hasTask) {
                holder.dayNumber.setTextColor(weekendColor);
            } else if (isWeekend && !hasTask) {
                holder.dayNumber.setTextColor(weekendColor);
            } else if (!hasTask) {
                holder.dayNumber.setTextColor(ContextCompat.getColor(getContext(), R.color.text_dark_gray));
            } else {
                holder.dayNumber.setTextColor(Color.WHITE);
            }
        }
    }

    private List<List<Integer>> groupConsecutiveDays(List<Integer> days) {
        List<List<Integer>> groups = new ArrayList<>();
        if (days.isEmpty()) return groups;
        List<Integer> currentGroup = new ArrayList<>();
        currentGroup.add(days.get(0));
        for (int i = 1; i < days.size(); i++) {
            if (days.get(i) == days.get(i - 1) + 1) {
                currentGroup.add(days.get(i));
            } else {
                groups.add(currentGroup);
                currentGroup = new ArrayList<>();
                currentGroup.add(days.get(i));
            }
        }
        groups.add(currentGroup);
        return groups;
    }

    private DeletionViewHolder createDayCell(String text) {
        // --- ВАЖНОЕ ИЗМЕНЕНИЕ: Используем нашу новую разметку ---
        LayoutInflater inflater = LayoutInflater.from(getContext());
        FrameLayout cell = (FrameLayout) inflater.inflate(R.layout.daily_calendar_day_layout, calendarGrid, false);

        // Отключаем обрезку
        cell.setClipChildren(false);
        cell.setClipToPadding(false);

        DeletionViewHolder holder = new DeletionViewHolder(cell);

        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f));

        // --- ВАЖНО: Height = WRAP_CONTENT, SquareFrameLayout сам сделает квадрат ---
        params.width = 0;
        params.height = GridLayout.LayoutParams.WRAP_CONTENT;
        cell.setLayoutParams(params);

        holder.dayNumber.setText(text);

        if (text.isEmpty()) {
            cell.setVisibility(View.INVISIBLE);
        }

        return holder;
    }

    // (createDayHeaderTextView и createArrowButton остаются без изменений)
    private TextView createDayHeaderTextView(String text, int textSizeSp) {
        float density = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
        if (textSizeSp > 0) tv.setTextSize(textSizeSp);

        // Шапка не обязана быть SquareFrameLayout, может иметь фиксированную высоту
        int minHeightPx = (int) (40 * density);
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f), GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f));
        params.width = 0;
        params.height = minHeightPx;
        tv.setLayoutParams(params);
        return tv;
    }

    private ImageView createArrowButton(int drawableResId, boolean isLeft, int iconSize, int hitAreaSize) {
        ImageView button = new ImageView(getContext());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(hitAreaSize, hitAreaSize);
        float density = getResources().getDisplayMetrics().density;
        if (isLeft) {
            params.setMargins(0, 0, (int)(4 * density), 0);
        } else {
            params.setMargins((int)(4 * density), 0, 0, 0);
        }
        button.setLayoutParams(params);
        button.setImageResource(drawableResId);
        button.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        button.setPadding( (hitAreaSize - iconSize) / 2, (hitAreaSize - iconSize) / 2, (hitAreaSize - iconSize) / 2, (hitAreaSize - iconSize) / 2);
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private String getFullDateForDay(int day) {
        return String.format(Locale.US, "%d-%02d-%02d", displayedDate.get(Calendar.YEAR), displayedDate.get(Calendar.MONTH) + 1, day);
    }

    private int getFallbackDrawableForMonth(int monthIndex) {
        switch (monthIndex) {
            case Calendar.JANUARY: return R.drawable.daily_january;
            case Calendar.FEBRUARY: return R.drawable.daily_february;
            case Calendar.MARCH: return R.drawable.daily_march;
            case Calendar.APRIL: return R.drawable.daily_april;
            case Calendar.MAY: return R.drawable.daily_may;
            case Calendar.JUNE: return R.drawable.daily_june;
            case Calendar.JULY: return R.drawable.daily_july;
            case Calendar.AUGUST: return R.drawable.daily_august;
            case Calendar.SEPTEMBER: return R.drawable.daily_september;
            case Calendar.OCTOBER: return R.drawable.daily_october;
            case Calendar.NOVEMBER: return R.drawable.daily_november;
            case Calendar.DECEMBER: return R.drawable.daily_december;
            default: return R.drawable.daily_placeholder;
        }
    }

    private void updateMonthImage() {
        if (monthBackgroundImage == null || getContext() == null) return;
        int monthIndex = displayedDate.get(Calendar.MONTH);
        String monthFileName = "month_" + (monthIndex + 1) + ".png";
        String fullStoragePath = STORAGE_PATH_BASE + monthFileName;
        try {
            StorageReference ref = FirebaseStorage.getInstance().getReferenceFromUrl(fullStoragePath);
            Glide.with(getContext().getApplicationContext())
                    .load(ref)
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.daily_placeholder)
                    .error(getFallbackDrawableForMonth(monthIndex))
                    .into(monthBackgroundImage);
        } catch (Exception e) {
            Log.e(TAG, "Ошибка: " + fullStoragePath, e);
            monthBackgroundImage.setImageResource(getFallbackDrawableForMonth(monthIndex));
        }
    }
}