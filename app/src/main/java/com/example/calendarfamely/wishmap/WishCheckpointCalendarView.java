package com.example.calendarfamely.wishmap;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.calendarfamely.R;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class WishCheckpointCalendarView extends LinearLayout {

    private GridLayout calendarGrid;
    private final Set<String> selectedCheckpoints = new HashSet<>();
    private Set<String> confirmedDates = new HashSet<>();
    private boolean isInteractionLocked = false;

    // Переменные для хранения даты главной цели
    private int mainGoalDay = -1;
    private int mainGoalMonth = -1;
    private int mainGoalYear = -1;

    private Calendar displayedDate = Calendar.getInstance();
    private TextView monthYearText;
    private static final String[] MONTHS = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };
    private static final String[] WEEK_DAYS = {"ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС"};
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    private GestureDetector gestureDetector;
    private static final int SWIPE_MIN_DISTANCE = 100;
    private static final int SWIPE_THRESHOLD_VELOCITY = 100;
    private boolean isAnimatingMonthChange = false;

    public interface OnCheckpointSelectedListener {
        void onCheckpointSelected(String dateKey, boolean isSelected);
    }
    private OnCheckpointSelectedListener checkpointSelectedListener;

    public WishCheckpointCalendarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }
    public WishCheckpointCalendarView(Context context) {
        super(context);
        init();
    }

    public void setConfirmedDates(Set<String> confirmedDates) {
        this.confirmedDates = confirmedDates;
        this.selectedCheckpoints.addAll(confirmedDates);
        updateCalendar();
    }

    public void setInteractionLocked(boolean locked) {
        this.isInteractionLocked = locked;
    }

    public void forceSetStarState(String dateKey, boolean showStar) {
        if (showStar) {
            selectedCheckpoints.add(dateKey);
        } else {
            selectedCheckpoints.remove(dateKey);
        }
        updateCalendar();
    }

    public void changeMonth(int direction) {
        if (isAnimatingMonthChange) return;
        isAnimatingMonthChange = true;

        calendarGrid.animate()
                .alpha(0f)
                .setDuration(150)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        displayedDate.add(Calendar.MONTH, direction);
                        monthYearText.setText(getMonthYearString());
                        updateCalendar();

                        calendarGrid.animate()
                                .alpha(1f)
                                .setDuration(150)
                                .setListener(new AnimatorListenerAdapter() {
                                    @Override
                                    public void onAnimationEnd(Animator animation) {
                                        isAnimatingMonthChange = false;
                                    }
                                });
                    }
                });
    }

    private void init() {
        setOrientation(VERTICAL);
        this.setClipChildren(false);
        gestureDetector = new GestureDetector(getContext(), new SwipeGestureListener());

        monthYearText = new TextView(getContext());
        monthYearText.setText(getMonthYearString());
        monthYearText.setTextSize(18);
        monthYearText.setGravity(Gravity.CENTER);
        monthYearText.setTextColor(Color.WHITE);
        monthYearText.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
        monthYearText.setPadding(0, 0, 0, 24);
        addView(monthYearText);

        DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        float density = displayMetrics.density;
        GridLayout weekGrid = new GridLayout(getContext());
        weekGrid.setColumnCount(7);
        weekGrid.setRowCount(1);
        weekGrid.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, (int) (40 * density)));
        for (String day : WEEK_DAYS) {
            TextView tv = createDayTextView(day, 14);
            tv.setTextColor(Color.WHITE);
            weekGrid.addView(tv);
        }
        addView(weekGrid);

        calendarGrid = new GridLayout(getContext());
        calendarGrid.setColumnCount(7);
        calendarGrid.setRowCount(6);
        calendarGrid.setClipChildren(false);
        calendarGrid.setOnTouchListener((v, event) -> {
            boolean gestureHandled = gestureDetector.onTouchEvent(event);
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                return true;
            }
            return gestureHandled || event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL;
        });

        addView(calendarGrid);
        updateCalendar();
    }

    // --- ОСНОВНОЙ МЕТОД ОТРИСОВКИ ---
    private void updateCalendar() {
        calendarGrid.removeAllViews();

        Calendar calendar = (Calendar) displayedDate.clone();
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        calendar.setFirstDayOfWeek(Calendar.MONDAY);
        int firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY;
        if (firstDayOfWeek < 0) firstDayOfWeek += 7;

        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        Calendar today = Calendar.getInstance();
        today.setTimeInMillis(System.currentTimeMillis());

        // Добавляем пустые ячейки в начале месяца
        for (int i = 0; i < firstDayOfWeek; i++) {
            calendarGrid.addView(createEmptyCell());
        }

        // Заполняем дни
        for (int day = 1; day <= daysInMonth; day++) {
            final int finalDay = day;
            FrameLayout cell = createDayCell(String.valueOf(day), 14);

            cell.setTag(finalDay);

            // Создаем календарь для конкретной ячейки
            Calendar dateCal = (Calendar) displayedDate.clone();
            dateCal.set(Calendar.DAY_OF_MONTH, finalDay);

            String dateKey = String.format(Locale.US, "%d-%02d-%02d",
                    dateCal.get(Calendar.YEAR),
                    dateCal.get(Calendar.MONTH) + 1,
                    finalDay);

            // 1. Проверка на прошедшее время
            boolean isPast = dateCal.before(today)
                    && !(dateCal.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                    && dateCal.get(Calendar.MONTH) == today.get(Calendar.MONTH)
                    && dateCal.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH));

            // 2. Проверка: Является ли день "после" главной цели
            boolean isAfterMainGoal = false;
            if (mainGoalYear != -1) {
                if (dateCal.get(Calendar.YEAR) > mainGoalYear) {
                    isAfterMainGoal = true;
                } else if (dateCal.get(Calendar.YEAR) == mainGoalYear) {
                    if (dateCal.get(Calendar.MONTH) > mainGoalMonth) {
                        isAfterMainGoal = true;
                    } else if (dateCal.get(Calendar.MONTH) == mainGoalMonth) {
                        if (dateCal.get(Calendar.DAY_OF_MONTH) > mainGoalDay) {
                            isAfterMainGoal = true;
                        }
                    }
                }
            }

            boolean isToday = displayedDate.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                    displayedDate.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
                    day == today.get(Calendar.DAY_OF_MONTH);

            boolean isMainGoal = (finalDay == mainGoalDay &&
                    displayedDate.get(Calendar.MONTH) == mainGoalMonth &&
                    displayedDate.get(Calendar.YEAR) == mainGoalYear);

            TextView dayText = (TextView) cell.getChildAt(0);
            ImageView starImage = (ImageView) cell.getChildAt(1);
            ImageView checkpointStar = (ImageView) cell.getChildAt(2);

            dayText.setVisibility(View.VISIBLE);
            starImage.setVisibility(View.GONE);
            checkpointStar.setVisibility(View.GONE);
            cell.setBackground(null);

            // --- ЛОГИКА ЦВЕТА ТЕКСТА ---
            // Если дата прошла ИЛИ дата позже главной цели -> серый цвет
            if (isPast || isAfterMainGoal) {
                dayText.setTextColor(Color.GRAY);
            } else {
                dayText.setTextColor(Color.WHITE);
            }

            // Подсветка "Сегодня"
            if (isToday) {
                int eventColor = ContextCompat.getColor(getContext(), R.color.tab_color_events);
                float cornerRadius = 10f * getResources().getDisplayMetrics().density;
                int inset = (int) (2 * getResources().getDisplayMetrics().density);
                cell.setBackground(createTodayBackgroundWithInset(eventColor, cornerRadius, inset));
            }

            // Иконка главной цели
            if (isMainGoal) {
                starImage.setVisibility(View.VISIBLE);
                // Если это главная цель, текст всегда белый, даже если логика выше сделала его серым (на всякий случай)
                dayText.setTextColor(Color.WHITE);
            }

            // Иконка выбранной подцели
            if (selectedCheckpoints.contains(dateKey) && !isMainGoal) {
                checkpointStar.setVisibility(View.VISIBLE);
            }

            calendarGrid.addView(cell);
        }
    }

    private FrameLayout createDayCell(String text, int textSizeSp) {
        float density = getResources().getDisplayMetrics().density;
        int minSizePx = (int) (40 * density);

        FrameLayout cell = new FrameLayout(getContext());
        cell.setClipChildren(false);

        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f)
        );
        params.width = 0;
        params.height = minSizePx;
        cell.setLayoutParams(params);

        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
        if (textSizeSp > 0) {
            tv.setTextSize(textSizeSp);
        }
        FrameLayout.LayoutParams tvParams = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        tvParams.gravity = Gravity.CENTER;
        tv.setLayoutParams(tvParams);
        cell.addView(tv);

        // Большая звезда (главная цель)
        ImageView star = new ImageView(getContext());
        star.setImageResource(R.drawable.ic_star);
        int starImageSize = (int) (45 * density);
        FrameLayout.LayoutParams starParams = new FrameLayout.LayoutParams(starImageSize, starImageSize);
        starParams.gravity = Gravity.CENTER;
        starParams.setMargins(0, (int)(-2 * density), 0, 0);
        star.setLayoutParams(starParams);
        star.setScaleType(ImageView.ScaleType.FIT_CENTER);
        star.setVisibility(View.GONE);
        cell.addView(star);

        // Маленькая звезда (чекпоинт)
        ImageView checkpoint = new ImageView(getContext());
        checkpoint.setImageResource(R.drawable.ic_star_small);
        int checkpointSize = (int) (16 * density);
        FrameLayout.LayoutParams checkpointParams = new FrameLayout.LayoutParams(checkpointSize, checkpointSize);
        checkpointParams.gravity = Gravity.TOP | Gravity.START;
        int checkpointMargin = (int) (4 * density);
        checkpointParams.setMargins(checkpointMargin, checkpointMargin, 0, 0);
        checkpoint.setLayoutParams(checkpointParams);
        checkpoint.setRotation(40);
        checkpoint.setVisibility(View.GONE);
        cell.addView(checkpoint);

        return cell;
    }

    public void setOnCheckpointSelectedListener(OnCheckpointSelectedListener listener) {
        this.checkpointSelectedListener = listener;
    }

    private TextView createDayTextView(String text, int textSizeSp) {
        float density = getResources().getDisplayMetrics().density;
        int minSizePx = (int) (40 * density);
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        int paddingPx = (int) (8 * density);
        tv.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);
        tv.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
        if (textSizeSp > 0) {
            tv.setTextSize(textSizeSp);
        }
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f)
        );
        params.width = 0;
        params.height = minSizePx;
        tv.setLayoutParams(params);
        return tv;
    }

    private View createEmptyCell() {
        View empty = new View(getContext());
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f)
        );
        params.width = 0;
        params.height = (int) (40 * getResources().getDisplayMetrics().density);
        empty.setLayoutParams(params);
        return empty;
    }

    public void setStarOnDate(String fullDate) {
        try {
            Calendar goalDate = Calendar.getInstance();
            goalDate.setTime(dateFormat.parse(fullDate));
            mainGoalDay = goalDate.get(Calendar.DAY_OF_MONTH);
            mainGoalMonth = goalDate.get(Calendar.MONTH);
            mainGoalYear = goalDate.get(Calendar.YEAR);
            displayedDate.setTime(goalDate.getTime());
            updateCalendar();
        } catch (Exception e) {
            Log.e("WishCheckpointCalendarView", "Error parsing date: " + fullDate, e);
        }
    }

    private String getMonthYearString() {
        int month = displayedDate.get(Calendar.MONTH);
        int year = displayedDate.get(Calendar.YEAR);
        return MONTHS[month] + " " + year;
    }

    private Drawable createTodayBackgroundWithInset(int color, float cornerRadius, int horizontalInset) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(color);
        shape.setCornerRadius(cornerRadius);
        return new InsetDrawable(shape, horizontalInset, 0, horizontalInset, 0);
    }

    private class SwipeGestureListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDown(MotionEvent e) { return true; }

        @Override
        public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
            if (e1 == null || e2 == null) return false;
            float diffX = e2.getX() - e1.getX();
            float diffY = e2.getY() - e1.getY();
            if (Math.abs(diffX) > Math.abs(diffY)) {
                getParent().requestDisallowInterceptTouchEvent(true);
            } else {
                getParent().requestDisallowInterceptTouchEvent(false);
            }
            return true;
        }

        @Override
        public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
            if (e1 == null || e2 == null) return false;
            if (isAnimatingMonthChange) return true;
            float diffX = e2.getX() - e1.getX();
            float diffY = e2.getY() - e1.getY();
            if (Math.abs(diffX) > Math.abs(diffY) && Math.abs(diffX) > SWIPE_MIN_DISTANCE && Math.abs(velocityX) > SWIPE_THRESHOLD_VELOCITY) {
                if (diffX > 0) {
                    changeMonth(-1);
                } else {
                    changeMonth(1);
                }
                return true;
            }
            return false;
        }

        @Override
        public boolean onSingleTapUp(MotionEvent e) {
            for (int i = 0; i < calendarGrid.getChildCount(); i++) {
                View child = calendarGrid.getChildAt(i);
                if (child instanceof FrameLayout && child.getVisibility() == View.VISIBLE) {
                    int[] location = new int[2];
                    child.getLocationOnScreen(location);
                    int left = location[0];
                    int top = location[1];
                    int right = left + child.getWidth();
                    int bottom = top + child.getHeight();
                    if (e.getRawX() >= left && e.getRawX() <= right && e.getRawY() >= top && e.getRawY() <= bottom) {
                        if (child.getTag() != null) {
                            handleDayClick((Integer) child.getTag());
                            return true;
                        }
                    }
                }
            }
            return true;
        }
    }

    // --- ОБРАБОТКА НАЖАТИЯ ---
    private void handleDayClick(int finalDay) {
        if (isAnimatingMonthChange) return;

        Calendar dateCal = (Calendar) displayedDate.clone();
        dateCal.set(Calendar.DAY_OF_MONTH, finalDay);
        Calendar today = Calendar.getInstance();
        today.setTimeInMillis(System.currentTimeMillis());

        // 1. Проверка на прошедшее
        boolean isPast = dateCal.before(today)
                && !(dateCal.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                && dateCal.get(Calendar.MONTH) == today.get(Calendar.MONTH)
                && dateCal.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH));

        if(isPast) return;

        // 2. Проверка: Блокировка клика, если дата позже главной цели
        if (mainGoalYear != -1) {
            boolean isAfterMainGoal = false;
            if (dateCal.get(Calendar.YEAR) > mainGoalYear) {
                isAfterMainGoal = true;
            } else if (dateCal.get(Calendar.YEAR) == mainGoalYear) {
                if (dateCal.get(Calendar.MONTH) > mainGoalMonth) {
                    isAfterMainGoal = true;
                } else if (dateCal.get(Calendar.MONTH) == mainGoalMonth) {
                    if (dateCal.get(Calendar.DAY_OF_MONTH) > mainGoalDay) {
                        isAfterMainGoal = true;
                    }
                }
            }

            if (isAfterMainGoal) {
                // Опционально: можно показать сообщение пользователю
                // Toast.makeText(getContext(), "Нельзя ставить подцель позже главной цели", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        if (isInteractionLocked) {
            if (getContext() != null) {
                Toast.makeText(getContext(), R.string.checkpoint_error_fill_first, Toast.LENGTH_SHORT).show();
            }
            return;
        }

        String dateKey = String.format(Locale.US, "%d-%02d-%02d",
                displayedDate.get(Calendar.YEAR),
                displayedDate.get(Calendar.MONTH) + 1,
                finalDay);

        if (confirmedDates.contains(dateKey)) {
            return;
        }

        boolean isMainGoal = (finalDay == mainGoalDay &&
                displayedDate.get(Calendar.MONTH) == mainGoalMonth &&
                displayedDate.get(Calendar.YEAR) == mainGoalYear);

        if (!isMainGoal) {
            boolean isCurrentlySelected = selectedCheckpoints.contains(dateKey);
            if (isCurrentlySelected) {
                selectedCheckpoints.remove(dateKey);
            } else {
                selectedCheckpoints.add(dateKey);
            }
            updateCalendar();

            if (checkpointSelectedListener != null) {
                checkpointSelectedListener.onCheckpointSelected(dateKey, !isCurrentlySelected);
            }
        }
    }
}