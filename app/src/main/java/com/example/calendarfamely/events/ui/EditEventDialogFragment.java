package com.example.calendarfamely.events.ui;

// ▼▼▼ ИЗМЕНЕНИЕ: Удален TimePickerDialog, добавлены импорты для MaterialTimePicker и ColorPicker ▼▼▼
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;
import android.content.Context;
import android.view.KeyEvent;
import android.view.inputmethod.InputMethodManager;

// ▼▼▼ ИМПОРТЫ ДЛЯ НОВОЙ БИБЛИOTEКИ ВЫБОРА ЦВЕТА ▼▼▼
import com.google.android.flexbox.FlexboxLayout; // Этот импорт можно удалить, если llColorPicker в XML тоже удален
import com.jaredrummler.android.colorpicker.ColorPickerDialog;
import com.jaredrummler.android.colorpicker.ColorPickerDialogListener;
// ▲▲▲ КОНЕЦ ИМПОРТОВ ▲▲▲

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

import com.example.calendarfamely.R;
import com.example.calendarfamely.events.model.Event;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.firebase.firestore.FirebaseFirestore;
// ▲▲▲ КОНЕЦ ИЗМЕНЕНИЙ ▲▲▲

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// ▼▼▼ ИЗМЕНЕНИЕ: Реализуем ColorPickerDialogListener ▼▼▼
public class EditEventDialogFragment extends DialogFragment implements ColorPickerDialogListener {

    private static final String ARG_EVENT = "event";
    private static final int CUSTOM_COLOR_DIALOG_ID = 1; // Уникальный ID для этого диалога
    private Event currentEvent;

    private AutoCompleteTextView actvCategory;
    private TextInputEditText etEventName;
    private TextInputEditText etEventTime;
    private TextInputEditText etEventDescription;
    private Button btnSaveEvent;

    private FirebaseFirestore db;

    // ▼▼▼ ИЗМЕНЕНИЕ: Переменные для нового выбора цвета (как в AddEventActivity) ▼▼▼
    private List<View> colorViews = new ArrayList<>();
    private View btnCustomColor;
    private ImageView ivCustomColorCircle;
    private ImageView ivCustomColorIcon;
    private ImageView ivCustomColorStroke;
    private int selectedColor;
    private int[] eventColors;
    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЙ ▲▲▲


    public interface OnEventUpdatedListener {
        void onEventUpdated();
    }

    public static EditEventDialogFragment newInstance(Event event) {
        EditEventDialogFragment fragment = new EditEventDialogFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_EVENT, event);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            currentEvent = (Event) getArguments().getSerializable(ARG_EVENT);
        }
        db = FirebaseFirestore.getInstance();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        if (getDialog() != null && getDialog().getWindow() != null) {
            getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            getDialog().getWindow().requestFeature(Window.FEATURE_NO_TITLE);
        }
        return inflater.inflate(R.layout.dialog_edit_event, container, false);
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
        setupCategoryAdapter();
        setupColorPicker();
        setupTimePicker();
        populateData();
        btnSaveEvent.setOnClickListener(v -> saveEventChanges());

        // ▼▼▼ НАЧАЛО ИЗМЕНЕНИЙ ▼▼▼
        // Логика для скрытия клавиатуры по нажатию Enter
        View.OnKeyListener hideKeyboardListener = (v, keyCode, event) -> {
            if ((event.getAction() == KeyEvent.ACTION_DOWN) && (keyCode == KeyEvent.KEYCODE_ENTER)) {
                hideKeyboard(v);
                v.clearFocus(); // Убираем фокус с поля
                return true;
            }
            return false;
        };

        // Применяем слушателя к полям
        etEventName.setOnKeyListener(hideKeyboardListener);
        etEventDescription.setOnKeyListener(hideKeyboardListener);
        actvCategory.setOnKeyListener(hideKeyboardListener);
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЙ ▲▲▲
    }
    private void initViews(View view) {
        actvCategory = view.findViewById(R.id.actv_category);
        etEventName = view.findViewById(R.id.et_event_name);
        etEventTime = view.findViewById(R.id.et_event_time);
        etEventDescription = view.findViewById(R.id.et_event_description);
        btnSaveEvent = view.findViewById(R.id.btn_save_event);

        // ▼▼▼ ИЗМЕНЕНИЕ: Находим View для нового выбора цвета ▼▼▼
        btnCustomColor = view.findViewById(R.id.btn_custom_color);
        ivCustomColorCircle = view.findViewById(R.id.custom_color_circle);
        ivCustomColorIcon = view.findViewById(R.id.custom_color_icon);
        ivCustomColorStroke = view.findViewById(R.id.custom_color_stroke);

        // Инициализируем список colorViews
        colorViews.clear(); // Очищаем на случай пересоздания View
        colorViews.add(view.findViewById(R.id.color_1));
        colorViews.add(view.findViewById(R.id.color_2));
        colorViews.add(view.findViewById(R.id.color_3));
        colorViews.add(view.findViewById(R.id.color_4));
        colorViews.add(view.findViewById(R.id.color_5));
        colorViews.add(view.findViewById(R.id.color_6));
        colorViews.add(view.findViewById(R.id.color_7));
        colorViews.add(view.findViewById(R.id.color_8));
        colorViews.add(view.findViewById(R.id.color_9));
        colorViews.add(view.findViewById(R.id.color_10));
        colorViews.add(view.findViewById(R.id.color_11));
        colorViews.add(view.findViewById(R.id.color_12));
        colorViews.add(view.findViewById(R.id.color_13));
        colorViews.add(view.findViewById(R.id.color_14));
        colorViews.add(view.findViewById(R.id.color_15));
        colorViews.add(view.findViewById(R.id.color_16));
        colorViews.add(view.findViewById(R.id.color_17));
        colorViews.add(view.findViewById(R.id.color_18));
        colorViews.add(view.findViewById(R.id.color_19));
        colorViews.add(view.findViewById(R.id.color_20));
        colorViews.add(view.findViewById(R.id.color_21));
        colorViews.add(view.findViewById(R.id.color_22));
        colorViews.add(view.findViewById(R.id.color_23));
        colorViews.add(view.findViewById(R.id.color_24));
        colorViews.add(view.findViewById(R.id.color_25));
        colorViews.add(view.findViewById(R.id.color_26));
        colorViews.add(view.findViewById(R.id.color_27));
        colorViews.add(view.findViewById(R.id.color_28));
        colorViews.add(view.findViewById(R.id.color_29));
        colorViews.add(view.findViewById(R.id.color_30));
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЙ ▲▲▲
    }

    private void setupCategoryAdapter() {
        String[] categories = new String[]{"Спорт", "Хобби", "Учеба", "Группа"};
        com.example.calendarfamely.events.ui.adapters.CategoryAdapter adapter =
                new com.example.calendarfamely.events.ui.adapters.CategoryAdapter(requireContext(), categories);
        actvCategory.setAdapter(adapter);
    }

    // ▼▼▼ ИЗМЕНЕНИЕ: Полная замена setupColorPicker ▼▼▼
    private void setupColorPicker() {
        eventColors = new int[]{
                ContextCompat.getColor(requireContext(), R.color.event_color_light_pink),
                ContextCompat.getColor(requireContext(), R.color.event_color_apricot),
                ContextCompat.getColor(requireContext(), R.color.event_color_pastel_green),
                ContextCompat.getColor(requireContext(), R.color.event_color_pumpkin),
                ContextCompat.getColor(requireContext(), R.color.event_color_rose),
                ContextCompat.getColor(requireContext(), R.color.event_color_bittersweet),
                ContextCompat.getColor(requireContext(), R.color.event_color_light_blue),
                ContextCompat.getColor(requireContext(), R.color.event_color_mint),
                ContextCompat.getColor(requireContext(), R.color.event_color_lavender),
                ContextCompat.getColor(requireContext(), R.color.event_color_canary),
                Color.parseColor("#E57373"), // Light Red
                Color.parseColor("#F06292"), // Light Pink 2
                Color.parseColor("#BA68C8"), // Light Purple
                Color.parseColor("#9575CD"), // Medium Purple
                Color.parseColor("#7986CB"), // Indigo Light
                Color.parseColor("#4FC3F7"), // Light Blue 2
                Color.parseColor("#4DD0E1"), // Cyan
                Color.parseColor("#4DB6AC"), // Teal
                Color.parseColor("#81C784"), // Light Green
                Color.parseColor("#AED581"), // Lime Green
                Color.parseColor("#FFD54F"), // Amber
                Color.parseColor("#FFB74D"), // Light Orange
                Color.parseColor("#FF8A65"), // Deep Orange Light
                Color.parseColor("#A1887F"), // Brown Light
                Color.parseColor("#90A4AE"), // Blue Grey
                Color.parseColor("#F44336"), // Red
                Color.parseColor("#E91E63"), // Pink
                Color.parseColor("#9C27B0"), // Purple
                Color.parseColor("#3F51B5"), // Indigo
                Color.parseColor("#00BCD4")
        };

        for (int i = 0; i < colorViews.size(); i++) {
            final int colorIndex = i;
            View colorView = colorViews.get(i);
            if (colorView == null) continue; // Защита от NPE, если ID не найден

            ImageView colorCircle = colorView.findViewById(R.id.color_circle);
            if (colorCircle == null) continue;

            Drawable baseDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.color_circle).mutate();
            if (baseDrawable instanceof GradientDrawable) {
                ((GradientDrawable) baseDrawable).setColor(eventColors[colorIndex]);
            }
            colorCircle.setImageDrawable(baseDrawable);

            colorView.setOnClickListener(v -> selectColor(v, eventColors[colorIndex]));
        }

        // Устанавливаем listener на кастомную кнопку
        btnCustomColor.setOnClickListener(v -> openColorPickerDialog());
    }

    // ▼▼▼ ИЗМЕНЕНИЕ: Новый метод selectColor (скопирован из AddEventActivity) ▼▼▼
    private void selectColor(View selectedView, int color) {
        selectedColor = color;

        // 1. Сбрасываем все пресеты
        for (View view : colorViews) {
            if (view == null) continue;
            ImageView stroke = view.findViewById(R.id.color_stroke);
            if (stroke != null) {
                stroke.setVisibility(View.GONE);
            }
            view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(200).start();
        }

        // 2. Сбрасываем кастомную кнопку
        ivCustomColorStroke.setVisibility(View.GONE);
        btnCustomColor.animate().scaleX(1.0f).scaleY(1.0f).setDuration(200).start();

        // 3. Активируем выбранный элемент
        if (selectedView == btnCustomColor) {
            ivCustomColorStroke.setVisibility(View.VISIBLE);
            btnCustomColor.animate().scaleX(1.1f).scaleY(1.1f).setDuration(200).start();
        } else {
            ImageView stroke = selectedView.findViewById(R.id.color_stroke);
            if (stroke != null) {
                stroke.setVisibility(View.VISIBLE);
                selectedView.animate().scaleX(1.1f).scaleY(1.1f).setDuration(200).start();
            }
            ivCustomColorIcon.setColorFilter(null);
            ivCustomColorIcon.setVisibility(View.VISIBLE);
        }
    }

    // ▼▼▼ ИЗМЕНЕНИЕ: Новый метод isPresetColor (скопирован из AddEventActivity) ▼▼▼
    private boolean isPresetColor(int color) {
        for (int preset : eventColors) {
            if (preset == color) {
                return true;
            }
        }
        return false;
    }
    // ▲▲▲ КОНЕЦ НОВЫХ МЕТОДОВ ▲▲▲

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            android.util.DisplayMetrics displayMetrics = new android.util.DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
            int width = (int) (displayMetrics.widthPixels * 0.90);
            getDialog().getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    // ▼▼▼ ИЗМЕНЕНИЕ: TimePickerDialog заменен на MaterialTimePicker + логика установки времени ▼▼▼
    private void setupTimePicker() {
        etEventTime.setOnClickListener(v -> {
            int initialHour;
            int initialMinute;

            // Пытаемся получить время из существующего события
            String currentTime = etEventTime.getText().toString();
            if (!currentTime.isEmpty() && currentTime.contains(":")) {
                try {
                    String[] parts = currentTime.split(":");
                    initialHour = Integer.parseInt(parts[0]);
                    initialMinute = Integer.parseInt(parts[1]);
                } catch (NumberFormatException e) {
                    // Если ошибка парсинга, берем текущее время
                    Calendar calendar = Calendar.getInstance();
                    initialHour = calendar.get(Calendar.HOUR_OF_DAY);
                    initialMinute = calendar.get(Calendar.MINUTE);
                }
            } else {
                // Если поле пустое, берем текущее время
                Calendar calendar = Calendar.getInstance();
                initialHour = calendar.get(Calendar.HOUR_OF_DAY);
                initialMinute = calendar.get(Calendar.MINUTE);
            }

            // Используем MaterialTimePicker для единообразия
            MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                    .setTheme(R.style.App_MaterialTimePicker_Light) // Тот же стиль, что и в AddEvent
                    .setTimeFormat(TimeFormat.CLOCK_24H)
                    .setHour(initialHour) // Устанавливаем час из события
                    .setMinute(initialMinute) // Устанавливаем минуты из события
                    .setTitleText("Выберите время")
                    .build();

            timePicker.addOnPositiveButtonClickListener(dialog -> {
                int hour = timePicker.getHour();
                int minute = timePicker.getMinute();
                etEventTime.setText(String.format(Locale.getDefault(), "%02d:%02d", hour, minute));
            });

            // ВАЖНО: Используем getChildFragmentManager() вместо getSupportFragmentManager()
            timePicker.show(getChildFragmentManager(), "edit_time_picker");
        });
    }
    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЙ ▲▲▲

    // ▼▼▼ ИЗМЕНЕНИЕ: Обновлена логика установки цвета при загрузке ▼▼▼
    private void populateData() {
        if (currentEvent == null) return;
        actvCategory.setText(currentEvent.getCategory(), false);
        etEventName.setText(currentEvent.getName());
        etEventTime.setText(currentEvent.getTime());
        etEventDescription.setText(currentEvent.getDescription());

        // Новая логика установки цвета
        if (currentEvent.getEventColor() != 0) {
            int eventColor = currentEvent.getEventColor();

            if (isPresetColor(eventColor)) {
                // Это пресет
                for (int i = 0; i < eventColors.length; i++) {
                    if (eventColors[i] == eventColor) {
                        // Проверка, что View существует
                        if (i < colorViews.size() && colorViews.get(i) != null) {
                            selectColor(colorViews.get(i), eventColors[i]);
                        }
                        break;
                    }
                }
            } else {
                // Это кастомный цвет
                selectColor(btnCustomColor, eventColor);

                Drawable baseDrawable = ivCustomColorCircle.getDrawable().mutate();
                if (baseDrawable instanceof GradientDrawable) {
                    ((GradientDrawable) baseDrawable).setColor(eventColor);
                }
                ivCustomColorIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
                ivCustomColorIcon.setVisibility(View.VISIBLE);
            }
        } else if (!colorViews.isEmpty() && colorViews.get(0) != null) {
            // Если цвет не был установлен, выбираем первый по умолчанию
            selectColor(colorViews.get(0), eventColors[0]);
        }
    }
    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЙ ▲▲▲

    private void saveEventChanges() {
        String name = etEventName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(getContext(), "Название не может быть пустым", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("category", actvCategory.getText().toString());
        updates.put("name", name);
        updates.put("time", etEventTime.getText().toString());
        updates.put("description", etEventDescription.getText().toString());
        updates.put("eventColor", selectedColor); // 'selectedColor' теперь обновляется новой логикой

        db.collection("event_family").document(currentEvent.getId())
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Событие обновлено", Toast.LENGTH_SHORT).show();
                    // ▼▼▼ ИЗМЕНЕНИЕ: Используем requireActivity() для каста, а не getParentFragment() ▼▼▼
                    if (getActivity() instanceof OnEventUpdatedListener) {
                        ((OnEventUpdatedListener) getActivity()).onEventUpdated();
                    } else if (getParentFragment() instanceof OnEventUpdatedListener) {
                        ((OnEventUpdatedListener) getParentFragment()).onEventUpdated();
                    }
                    dismiss();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Ошибка обновления: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void hideKeyboard(View view) {
        if (getContext() == null) return;
        InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    // ▼▼▼ ИЗМЕНЕНИЕ: Новые методы для ColorPickerDialog (скопированы из AddEventActivity) ▼▼▼
    private void openColorPickerDialog() {
        ColorPickerDialog.newBuilder()
                .setDialogType(ColorPickerDialog.TYPE_CUSTOM)
                .setAllowPresets(true)
                .setDialogId(CUSTOM_COLOR_DIALOG_ID)
                .setColor(selectedColor)
                .setShowAlphaSlider(false)
                .create() // Сначала создаем диалог
                .show(getChildFragmentManager(), "color_picker_dialog"); // А затем показываем его, используя ChildFragmentManager // 'this' (Fragment) реализует Listener
    }

    @Override
    public void onColorSelected(int dialogId, int color) {
        if (dialogId == CUSTOM_COLOR_DIALOG_ID) {
            selectColor(btnCustomColor, color);

            Drawable baseDrawable = ivCustomColorCircle.getDrawable().mutate();
            if (baseDrawable instanceof GradientDrawable) {
                ((GradientDrawable) baseDrawable).setColor(color);
            }
            ivCustomColorIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
            ivCustomColorIcon.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onDialogDismissed(int dialogId) {
        // Ничего не делаем при отмене
    }
    // ▲▲▲ КОНЕЦ НОВЫХ МЕТОДОВ ▲▲▲
}