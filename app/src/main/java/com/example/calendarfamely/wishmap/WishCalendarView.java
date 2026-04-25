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
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.calendarfamely.R;

import java.util.Calendar;

public class WishCalendarView extends LinearLayout {
    private Calendar displayedDate = Calendar.getInstance();
    private TextView monthYearText;
    private GridLayout calendarGrid;
    private int selectedDay = -1;
    private static final String[] MONTHS = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };
    private static final String[] WEEK_DAYS = {"ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС"};

    private GestureDetector gestureDetector;
    private static final int SWIPE_MIN_DISTANCE = 100;
    private static final int SWIPE_THRESHOLD_VELOCITY = 100;

    private boolean isAnimatingMonthChange = false;

    public interface OnDateSelectedListener {
        void onDateSelected(int dayOfMonth);
    }

    private OnDateSelectedListener onDateSelectedListener;

    public void setOnDateSelectedListener(OnDateSelectedListener listener) {
        this.onDateSelectedListener = listener;
    }

    public WishCalendarView(Context context) {
        super(context);
        init();
    }

    public WishCalendarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        this.setClipChildren(false);

        gestureDetector = new GestureDetector(getContext(), new SwipeGestureListener());

        DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        float density = displayMetrics.density;

        // Header
        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        // Добавляем отступ снизу для заголовка
        header.setPadding(0, 0, 0, (int)(16 * density));

        // --- ИСПРАВЛЕНИЕ 2: УДАЛЕНЫ КНОПКИ prevButton И nextButton ---
        // Оставляем только текст месяца

        monthYearText = new TextView(getContext());
        monthYearText.setText(getMonthYearString());
        monthYearText.setTextSize(18);
        monthYearText.setGravity(Gravity.CENTER);
        monthYearText.setTextColor(Color.WHITE);
        monthYearText.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        monthYearText.setLayoutParams(params);

        header.addView(monthYearText);
        addView(header);
        // -------------------------------------------------------------

        // Week days Grid
        GridLayout weekGrid = new GridLayout(getContext());
        weekGrid.setColumnCount(7);
        weekGrid.setRowCount(1);
        weekGrid.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, (int) (40 * density)));
        for (String day : WEEK_DAYS) {
            TextView tv = createDayTextView(day, 14);
            tv.setTextColor(Color.LTGRAY);
            weekGrid.addView(tv);
        }
        addView(weekGrid);

        // Calendar Grid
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

    // --- Сделали метод PUBLIC, чтобы вызывать из Фрагмента ---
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

    private String getMonthYearString() {
        int month = displayedDate.get(Calendar.MONTH);
        int year = displayedDate.get(Calendar.YEAR);
        return MONTHS[month] + " " + year;
    }

    public void updateCalendar() {
        calendarGrid.removeAllViews();

        Calendar calendar = (Calendar) displayedDate.clone();
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        calendar.setFirstDayOfWeek(Calendar.MONDAY);
        int firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY;
        if (firstDayOfWeek < 0) firstDayOfWeek += 7;
        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);

        for (int i = 0; i < firstDayOfWeek; i++) {
            calendarGrid.addView(createEmptyCell());
        }

        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        Calendar now = Calendar.getInstance();

        for (int day = 1; day <= daysInMonth; day++) {
            final int finalDay = day;
            FrameLayout cell = createDayCell(String.valueOf(day), 14);
            cell.setTag(finalDay);

            Calendar dateCal = (Calendar) displayedDate.clone();
            dateCal.set(Calendar.DAY_OF_MONTH, day);
            dateCal.set(Calendar.HOUR_OF_DAY, 0);
            dateCal.set(Calendar.MINUTE, 0);
            dateCal.set(Calendar.SECOND, 0);
            dateCal.set(Calendar.MILLISECOND, 0);

            boolean isSelected = (day == selectedDay);
            boolean isToday = (day == now.get(Calendar.DAY_OF_MONTH)
                    && displayedDate.get(Calendar.MONTH) == now.get(Calendar.MONTH)
                    && displayedDate.get(Calendar.YEAR) == now.get(Calendar.YEAR));
            boolean isPast = dateCal.before(today);

            TextView dayText = (TextView) cell.getChildAt(0);
            ImageView starImage = (ImageView) cell.getChildAt(1);

            dayText.setVisibility(View.VISIBLE);
            starImage.setVisibility(View.GONE);
            cell.setBackground(null);

            if (isPast) {
                dayText.setTextColor(Color.GRAY);
            } else {
                dayText.setTextColor(Color.WHITE);
            }

            if (isToday) {
                int eventColor = ContextCompat.getColor(getContext(), R.color.tab_color_events);
                float cornerRadius = 10f * getResources().getDisplayMetrics().density;
                int inset = (int) (2 * getResources().getDisplayMetrics().density);
                cell.setBackground(createTodayBackgroundWithInset(eventColor, cornerRadius, inset));
            }

            if (isSelected) {
                starImage.setVisibility(View.VISIBLE);
            }

            calendarGrid.addView(cell);
        }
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

        return cell;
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

    public String getSelectedFullDate() {
        if (selectedDay == -1) {
            return null;
        }
        return String.format("%d-%02d-%02d", displayedDate.get(Calendar.YEAR), displayedDate.get(Calendar.MONTH) + 1, selectedDay);
    }

    public void clearSelection() {
        selectedDay = -1;
        updateCalendar();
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
        public boolean onDown(MotionEvent e) {
            return true;
        }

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

    private void handleDayClick(int finalDay) {
        if (isAnimatingMonthChange) return;

        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        Calendar dateCal = (Calendar) displayedDate.clone();
        dateCal.set(Calendar.DAY_OF_MONTH, finalDay);
        dateCal.set(Calendar.HOUR_OF_DAY, 0);
        dateCal.set(Calendar.MINUTE, 0);
        dateCal.set(Calendar.SECOND, 0);
        dateCal.set(Calendar.MILLISECOND, 0);

        if (!dateCal.after(today)) {
            return;
        }

        if (selectedDay == finalDay) {
            selectedDay = -1;
        } else {
            selectedDay = finalDay;
        }

        updateCalendar();

        if (onDateSelectedListener != null) {
            onDateSelectedListener.onDateSelected(selectedDay);
        }
    }
}