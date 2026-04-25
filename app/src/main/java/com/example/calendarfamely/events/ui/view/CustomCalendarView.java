package com.example.calendarfamely.events.ui.view;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import com.example.calendarfamely.R;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class CustomCalendarView extends LinearLayout {

    // (Класс CalendarMarker без изменений)
    public static class CalendarMarker {
        public String type;
        public int color;
        public String category; // 'category' для "event", icon name для "task"

        public CalendarMarker(String type, int color, @Nullable String category) {
            this.type = type;
            this.color = color;
            this.category = category;
        }

        public CalendarMarker(String type, int color) {
            this(type, color, null);
        }
    }


    // --- ИЗМЕНЕНИЕ: DayViewHolder ---
    private static class DayViewHolder {
        final FrameLayout dayView;
        final ImageView todayBackground;
        final ImageView eventBackground;
        final ImageView eventBackgroundToday;
        final ImageView selectionOverlay;
        final TextView dayNumber;
        final ImageView markerProduction;
        final ImageView markerAcademic;
        // Заменены 'ivCategoryMarker' и 'categoryMarkerContainer'
        final LinearLayout markerContainerLayout;

        DayViewHolder(View view) {
            dayView = (FrameLayout) view;
            todayBackground = view.findViewById(R.id.today_background);
            eventBackground = view.findViewById(R.id.event_background);
            eventBackgroundToday = view.findViewById(R.id.event_background_today);
            selectionOverlay = view.findViewById(R.id.selection_overlay);
            dayNumber = view.findViewById(R.id.day_number);
            markerProduction = view.findViewById(R.id.marker_production);
            markerAcademic = view.findViewById(R.id.marker_academic);
            // Используем ID из НОВОГО layout (calendar_day_layout_events.xml)
            markerContainerLayout = view.findViewById(R.id.marker_container_layout);
        }
    }
    // --- КОНЕЦ ИЗМЕНЕНИЯ ---

    private Calendar displayedDate = Calendar.getInstance();
    private final Calendar today = Calendar.getInstance();
    private GridLayout calendarGrid;
    private Calendar selectedDate;
    private OnDateSelectedListener onDateSelectedListener;
    private Map<String, Set<CalendarMarker>> eventDateMarkers = new HashMap<>();
    private int otherMonthColor;
    private static final String[] WEEK_DAYS = {"пн", "вт", "ср", "чт", "пт", "сб", "вс"};
    private final List<DayViewHolder> dayViewHolders = new ArrayList<>();
    private final List<TextView> weekDayHeaders = new ArrayList<>();

    // --- НОВОЕ ПОЛЕ: LayoutInflater ---
    private final LayoutInflater inflater;

    public interface OnDateSelectedListener {
        void onDateSelected(Calendar date);
    }

    public void setOnDateSelectedListener(OnDateSelectedListener listener) {
        this.onDateSelectedListener = listener;
    }

    public void setEventDateTypes(Map<String, Set<CalendarMarker>> markers) {
        this.eventDateMarkers = markers;
        updateCalendar();
    }

    public void setDate(Calendar dateToDisplay, Calendar currentlySelectedDate) {
        this.displayedDate = (Calendar) dateToDisplay.clone();
        this.selectedDate = (Calendar) currentlySelectedDate.clone();
        updateCalendar();
    }

    public CustomCalendarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        // --- ИЗМЕНЕНИЕ: Инициализируем inflater ---
        this.inflater = LayoutInflater.from(context);
        init();
        selectedDate = Calendar.getInstance();
    }

    private void init() {
        setOrientation(VERTICAL);
        setClipChildren(false);

        otherMonthColor = Color.parseColor("#ababab");

        // 1. Шапка дней недели
        GridLayout weekHeaderGrid = new GridLayout(getContext());
        weekHeaderGrid.setColumnCount(7);

        for (String day : WEEK_DAYS) {
            TextView dayText = new TextView(getContext());
            dayText.setText(day);
            dayText.setGravity(Gravity.CENTER);
            dayText.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
            GridLayout.LayoutParams param = new GridLayout.LayoutParams();
            param.width = 0;
            param.height = GridLayout.LayoutParams.WRAP_CONTENT;
            param.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            param.setMargins(0, 0, 0, dpToPx(8));
            dayText.setLayoutParams(param);
            weekHeaderGrid.addView(dayText);
            weekDayHeaders.add(dayText);
        }
        addView(weekHeaderGrid);

        // 2. Сетка календаря
        calendarGrid = new GridLayout(getContext());
        calendarGrid.setColumnCount(7);
        calendarGrid.setRowCount(6);
        calendarGrid.setClipChildren(false);
        addView(calendarGrid);

        // --- ВАЖНОЕ ИЗМЕНЕНИЕ ---
        // Мы больше не считаем высоту руками!
        // SquareFrameLayout сделает это за нас.

        for (int i = 0; i < 42; i++) {
            // Инфлейтим нашу новую разметку с SquareFrameLayout
            // (Приведение типов можно убрать или заменить на View, если ругается)
            View dayView = inflater.inflate(R.layout.calendar_day_layout_events, calendarGrid, false);

            GridLayout.LayoutParams param = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f),
                    GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f)
            );

            // Ширина = 0 + вес 1 (растянуть поровну)
            param.width = 0;
            // Высота = WRAP_CONTENT (SquareFrameLayout сам возьмет высоту равную ширине)
            param.height = GridLayout.LayoutParams.WRAP_CONTENT;

            dayView.setLayoutParams(param);

            calendarGrid.addView(dayView);
            dayViewHolders.add(new DayViewHolder(dayView));
        }

        updateHeaderColors();
        updateCalendar();
    }
    private void updateHeaderColors() {
        if (getContext() == null || weekDayHeaders.size() != 7) {
            return;
        }

        int defaultColor = Color.WHITE;
        int weekendColor = ContextCompat.getColor(getContext(), R.color.calendar_weekend_red);

        for (int i = 0; i < weekDayHeaders.size(); i++) {
            TextView dayText = weekDayHeaders.get(i);
            boolean isWeekendHeader = (i == 5 || i == 6); // 5 = сб, 6 = вс

            if (isWeekendHeader) {
                dayText.setTextColor(weekendColor);
            } else {
                dayText.setTextColor(defaultColor);
            }
        }
    }

    // --- ИЗМЕНЕНИЕ: resetHolder() ---
    private void resetHolder(DayViewHolder holder) {
        holder.dayView.setVisibility(View.GONE);
        holder.dayView.setOnClickListener(null);
        holder.dayView.setBackground(null);

        holder.todayBackground.setVisibility(View.GONE);
        holder.eventBackground.setVisibility(View.GONE);
        holder.eventBackgroundToday.setVisibility(View.GONE);
        holder.selectionOverlay.setVisibility(View.GONE);

        holder.markerProduction.setVisibility(View.GONE);
        holder.markerAcademic.setVisibility(View.GONE);

        // Очищаем и скрываем новый контейнер
        if (holder.markerContainerLayout != null) {
            holder.markerContainerLayout.removeAllViews();
            holder.markerContainerLayout.setVisibility(View.GONE);
        }

        holder.dayNumber.setTextColor(Color.WHITE);
    }
    // --- КОНЕЦ ИЗМЕНЕНИЯ ---




    private void updateCalendar() {
        if (dayViewHolders.isEmpty() || getContext() == null) {
            return;
        }

        Calendar cal = (Calendar) displayedDate.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.setFirstDayOfWeek(Calendar.MONDAY);
        int firstDayOfWeek = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7;

        Calendar dayIterator = (Calendar) displayedDate.clone();
        dayIterator.set(Calendar.DAY_OF_MONTH, 1);
        dayIterator.setFirstDayOfWeek(Calendar.MONDAY);
        dayIterator.add(Calendar.DAY_OF_MONTH, -firstDayOfWeek);

        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        boolean hideSixthRow = (firstDayOfWeek + daysInMonth <= 35);

        for (int i = 0; i < 42; i++) {
            DayViewHolder holder = dayViewHolders.get(i);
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

            boolean isThisMonth = (month == displayedDate.get(Calendar.MONTH) && year == displayedDate.get(Calendar.YEAR));

            if (isThisMonth) {
                String dateKey = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, day);
                boolean isToday = isSameDay(cal, today, day);
                boolean isSelected = selectedDate != null && isSameDay(cal, selectedDate, day);
                int dayOfWeekColumn = i % 7;
                boolean isWeekend = (dayOfWeekColumn == 5 || dayOfWeekColumn == 6);

                int customDateColor = 0;
                int eventBkgColor = 0;

                // --- ЛОГИКА МАРКЕРОВ ---
                if (eventDateMarkers.containsKey(dateKey)) {
                    Set<CalendarMarker> markers = eventDateMarkers.get(dateKey);
                    if (markers != null && !markers.isEmpty()) {

                        List<CalendarMarker> iconsToDisplay = new ArrayList<>();

                        for (CalendarMarker marker : markers) {
                            if ("date_color".equals(marker.type)) customDateColor = marker.color;
                            if (marker.type.startsWith("production_")) holder.markerProduction.setVisibility(View.VISIBLE);
                            if (marker.type.startsWith("academic_")) holder.markerAcademic.setVisibility(View.VISIBLE);
                            if ("firebase_event".equals(marker.type) && marker.color != 0) eventBkgColor = marker.color;

                            // Собираем все 3 типа иконок
                            if ("event_personal".equals(marker.type) ||
                                    "event_group".equals(marker.type) ||
                                    "task".equals(marker.type)) {
                                iconsToDisplay.add(marker);
                            }
                        }

                        // Сортировка для порядка: Личное -> Группа -> Задачи
                        java.util.Collections.sort(iconsToDisplay, (m1, m2) -> {
                            int p1 = getMarkerPriority(m1.type);
                            int p2 = getMarkerPriority(m2.type);
                            return Integer.compare(p1, p2);
                        });

                        // Адаптация размера
                        int markerSizeDp = (iconsToDisplay.size() >= 3) ? 12 : 15;
                        int markerSizePx = dpToPx(markerSizeDp);
                        int marginPx = dpToPx(1);

                        if (!iconsToDisplay.isEmpty() && holder.markerContainerLayout != null) {
                            holder.markerContainerLayout.setVisibility(View.VISIBLE);
                            holder.markerContainerLayout.removeAllViews();
                            for (CalendarMarker iconMarker : iconsToDisplay) {
                                View markerView = createMarkerView(iconMarker, holder.markerContainerLayout, markerSizePx, marginPx);
                                holder.markerContainerLayout.addView(markerView);
                            }
                        } else if (holder.markerContainerLayout != null) {
                            holder.markerContainerLayout.setVisibility(View.GONE);
                        }
                    }
                }
                // --- КОНЕЦ ЛОГИКИ МАРКЕРОВ ---

                if (isToday) {
                    holder.todayBackground.setVisibility(View.VISIBLE);
                }

                if (eventBkgColor != 0) {
                    if (isToday) {
                        holder.eventBackgroundToday.setImageResource(R.drawable.calendar_day_shape);
                        Drawable drawable = holder.eventBackgroundToday.getDrawable().mutate();
                        drawable.setColorFilter(eventBkgColor, PorterDuff.Mode.SRC_IN);
                        holder.eventBackgroundToday.setImageDrawable(drawable);
                        holder.eventBackgroundToday.setVisibility(View.VISIBLE);
                    } else {
                        holder.eventBackground.setImageResource(R.drawable.event_background_shape);
                        Drawable drawable = holder.eventBackground.getDrawable().mutate();
                        drawable.setColorFilter(eventBkgColor, PorterDuff.Mode.SRC_IN);
                        holder.eventBackground.setImageDrawable(drawable);
                        holder.eventBackground.setVisibility(View.VISIBLE);
                    }
                }

                if (isSelected) {
                    holder.selectionOverlay.setVisibility(View.VISIBLE);
                }

                if (isToday) {
                    holder.dayNumber.setTextColor(ContextCompat.getColor(getContext(), R.color.tab_color_events));
                } else if (isWeekend) {
                    holder.dayNumber.setTextColor(ContextCompat.getColor(getContext(), R.color.calendar_weekend_red));
                } else if (customDateColor != 0) {
                    holder.dayNumber.setTextColor(customDateColor);
                } else {
                    holder.dayNumber.setTextColor(Color.WHITE);
                }

                holder.dayView.setOnClickListener(v -> {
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
    }

    // Вспомогательный метод для сортировки (добавь его в CustomCalendarView)
    private int getMarkerPriority(String type) {
        if ("event_personal".equals(type)) return 1;
        if ("event_group".equals(type)) return 2;
        if ("task".equals(type)) return 3;
        return 99;
    }
    // --- ОБНОВЛЕННЫЙ МЕТОД CREATE MARKER VIEW ---
    // Теперь принимает размеры, чтобы переопределить XML
// --------------------------------------------------------------------------------------
    // Вставь этот метод в CustomCalendarView.java ВМЕСТО старого createMarkerView
    // --------------------------------------------------------------------------------------

    private View createMarkerView(CalendarMarker marker, ViewGroup parent, int sizePx, int marginPx) {
        View view = inflater.inflate(R.layout.calendar_marker_icon_layout, parent, false);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizePx, sizePx);
        params.setMargins(marginPx, 0, marginPx, 0);
        view.setLayoutParams(params);

        ImageView background = view.findViewById(R.id.marker_background);
        ImageView icon = view.findViewById(R.id.marker_icon);

        int padding = (int)(sizePx * 0.08f);
        icon.setPadding(padding, padding, padding, padding);

        // Общая логика фона
        background.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);

        if ("event_personal".equals(marker.type)) {
            // Личное событие: иконка категории
            int iconRes = getCategoryIconRes(marker.category);
            icon.setImageResource(iconRes);
            icon.clearColorFilter();

        } else if ("event_group".equals(marker.type)) {
            // 1. Устанавливаем твою новую иконку для групп
            icon.setImageResource(R.drawable.group_icon); // ЗАМЕНИ на имя своего файла

            // 2. Получаем цвет из ресурсов
            int groupColor = ContextCompat.getColor(getContext(), R.color.role_dad_blue); // ЗАМЕНИ на имя своего цвета

            // 3. Применяем заливку цвета к иконке
            icon.setColorFilter(groupColor, PorterDuff.Mode.SRC_IN);

        } else if ("task".equals(marker.type)) {
            // 1. Устанавливаем твою новую иконку для задач
            icon.setImageResource(R.drawable.famaly_icon2); // ЗАМЕНИ на имя своего файла

            // 2. Получаем цвет из ресурсов (если нужен фиксированный цвет)
            int taskColor = ContextCompat.getColor(getContext(), R.color.calendar_weekend_red); // ЗАМЕНИ на имя своего цвета

            // 3. Применяем заливку
            icon.setColorFilter(taskColor, PorterDuff.Mode.SRC_IN);

            // P.S. Если ты все же хочешь оставить цвет самой задачи,
            // используй старую строку вместо двух предыдущих:
            // icon.setColorFilter(marker.color, PorterDuff.Mode.SRC_IN);
        }

        return view;
    }// --- КОНЕЦ ИЗМЕНЕНИЯ ---


// (В CustomCalendarView.java)

    // --- ИЗМЕНЕННЫЙ МЕТОД: createMarkerView() ---
    /**
     * Создает View маркера (кружок + иконка) на основе данных CalendarMarker.
     */
    private View createMarkerView(CalendarMarker marker, ViewGroup parent) {
        // 1. "Надуваем" макет, передавая родителя, но НЕ прикрепляя к нему
        // Это позволяет XML-атрибутам layout_marginStart/layout_marginEnd сработать
        View view = inflater.inflate(R.layout.calendar_marker_icon_layout, parent, false);
        ImageView background = view.findViewById(R.id.marker_background);
        ImageView icon = view.findViewById(R.id.marker_icon);

        if ("event".equals(marker.type)) {
            // --- СОБЫТИЕ (Белый фон + оригинальная иконка) ---

            // Фон: Белый
            background.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);

            // Иконка: По категории (без тинта, "как есть")
            int iconRes = getCategoryIconRes(marker.category);
            icon.setImageResource(iconRes);

        } else if ("task".equals(marker.type)) {
            // --- ЗАДАЧА (Белый фон + цветная иконка семьи) ---

            // Фон: Белый
            background.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);

            // Иконка: Семья
            icon.setImageResource(R.drawable.ic_family_marker);

            // Тинт: Окрашиваем иконку семьи в ЦВЕТ ЗАДАЧИ
            icon.setColorFilter(marker.color, PorterDuff.Mode.SRC_IN);
        }

        return view;
    }// --- КОНЕЦ НОВОГО МЕТОДА ---

    // --- НОВЫЙ МЕТОД: getCategoryIconRes() ---
    /**
     * Возвращает ID ресурса (R.drawable) для иконки категории.
     */


    private int getCategoryIconRes(String category) {
        if (category == null) {
            return R.drawable.ic_shape; // Иконка по умолчанию
        }
        switch (category) {
            case "Спорт":
                return R.drawable.ic_football;
            case "Хобби":
                return R.drawable.ic_shape;
            case "Учеба":
                return R.drawable.ic_study;
            case "Группа":
                return R.drawable.ic_family;
            default:
                return R.drawable.ic_shape; // Иконка по умолчанию
        }
    }
    // --- КОНЕЦ НОВОГО МЕТОДА ---

    private boolean isSameDay(Calendar monthCalendar, Calendar dateToCompare, int day) {
        return monthCalendar.get(Calendar.YEAR) == dateToCompare.get(Calendar.YEAR) &&
                monthCalendar.get(Calendar.MONTH) == dateToCompare.get(Calendar.MONTH) &&
                day == dateToCompare.get(Calendar.DAY_OF_MONTH);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getContext().getResources().getDisplayMetrics().density);
    }

    // (Старый метод setCategoryIcon() УДАЛЕН)
}