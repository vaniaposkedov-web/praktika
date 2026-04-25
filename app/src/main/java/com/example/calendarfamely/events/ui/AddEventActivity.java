package com.example.calendarfamely.events.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import android.graphics.Color;
import android.graphics.PorterDuff;

import com.example.calendarfamely.R;
import com.example.calendarfamely.UserActivityLogger;
import com.example.calendarfamely.events.model.Event;
import com.example.calendarfamely.events.ui.adapters.CategoryAdapter;

// ▼▼▼ ИМПОРТЫ ДЛЯ НОВОЙ БИБЛИОТЕКИ ▼▼▼
import com.jaredrummler.android.colorpicker.ColorPickerDialog;
import com.jaredrummler.android.colorpicker.ColorPickerDialogListener;
// ▲▲▲ КОНЕЦ ИМПОРТОВ ▲▲▲

import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// ▼▼▼ ДОБАВЛЯЕМ "implements ColorPickerDialogListener" ▼▼▼
public class AddEventActivity extends AppCompatActivity implements ColorPickerDialogListener {

    // ▼▼▼ ID ДЛЯ ДИАЛОГА (НОВОЕ) ▼▼▼
    private static final int CUSTOM_COLOR_DIALOG_ID = 0;

    private AutoCompleteTextView actvCategory;
    private EditText etName, etTime, etDescription;
    private Button btnSave;
    private ImageView ivBackButton;
    private TextView tvToolbarTitle;

    // ... (переменные для кнопок) ...
    private List<View> colorViews;
    private View btnCustomColor;
    private ImageView ivCustomColorCircle;
    private ImageView ivCustomColorIcon;
    private ImageView ivCustomColorStroke;

    private int selectedColor = 0;
    private int[] eventColors;

    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    private String selectedDate;
    private Event currentEvent;
    private boolean isEditMode = false;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_event);

        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        initViews();
        setupColorPicker();
        handleIntent();
        setupListeners();
    }

    private void initViews() {
        ivBackButton = findViewById(R.id.iv_back_button);
        tvToolbarTitle = findViewById(R.id.tv_toolbar_title);

        actvCategory = findViewById(R.id.actv_category);
        etName = findViewById(R.id.et_event_name);
        etTime = findViewById(R.id.et_event_time);
        etDescription = findViewById(R.id.et_event_description);
        btnSave = findViewById(R.id.btn_save_event);

        btnCustomColor = findViewById(R.id.btn_custom_color);
        ivCustomColorCircle = findViewById(R.id.custom_color_circle);
        ivCustomColorIcon = findViewById(R.id.custom_color_icon);
        ivCustomColorStroke = findViewById(R.id.custom_color_stroke);

        String[] categories = {"Спорт", "Хобби", "Учеба", "Группа"};
        CategoryAdapter categoryAdapter = new CategoryAdapter(this, categories);
        actvCategory.setAdapter(categoryAdapter);
        actvCategory.setThreshold(1);
    }

    private void setupColorPicker() {
        // Инициализация списков (colorViews) - этот блок оставляем как был
        colorViews = new ArrayList<>();
        colorViews.add(findViewById(R.id.color_1));
        colorViews.add(findViewById(R.id.color_2));
        colorViews.add(findViewById(R.id.color_3));
        colorViews.add(findViewById(R.id.color_4));
        colorViews.add(findViewById(R.id.color_5));
        colorViews.add(findViewById(R.id.color_6));
        colorViews.add(findViewById(R.id.color_7));
        colorViews.add(findViewById(R.id.color_8));
        colorViews.add(findViewById(R.id.color_9));
        colorViews.add(findViewById(R.id.color_10));
        colorViews.add(findViewById(R.id.color_11));
        colorViews.add(findViewById(R.id.color_12));
        colorViews.add(findViewById(R.id.color_13));
        colorViews.add(findViewById(R.id.color_14));
        colorViews.add(findViewById(R.id.color_15));
        colorViews.add(findViewById(R.id.color_16));
        colorViews.add(findViewById(R.id.color_17));
        colorViews.add(findViewById(R.id.color_18));
        colorViews.add(findViewById(R.id.color_19));
        colorViews.add(findViewById(R.id.color_20));
        colorViews.add(findViewById(R.id.color_21));
        colorViews.add(findViewById(R.id.color_22));
        colorViews.add(findViewById(R.id.color_23));
        colorViews.add(findViewById(R.id.color_24));
        colorViews.add(findViewById(R.id.color_25));
        colorViews.add(findViewById(R.id.color_26));
        colorViews.add(findViewById(R.id.color_27));
        colorViews.add(findViewById(R.id.color_28));
        colorViews.add(findViewById(R.id.color_29));
        colorViews.add(findViewById(R.id.color_30));

        // Массив цветов (оставляем как был)
        eventColors = new int[]{
                ContextCompat.getColor(this, R.color.event_color_light_pink),
                ContextCompat.getColor(this, R.color.event_color_apricot),
                ContextCompat.getColor(this, R.color.event_color_pastel_green),
                ContextCompat.getColor(this, R.color.event_color_pumpkin),
                ContextCompat.getColor(this, R.color.event_color_rose),
                ContextCompat.getColor(this, R.color.event_color_bittersweet),
                ContextCompat.getColor(this, R.color.event_color_light_blue),
                ContextCompat.getColor(this, R.color.event_color_mint),
                ContextCompat.getColor(this, R.color.event_color_lavender),
                ContextCompat.getColor(this, R.color.event_color_canary),
                Color.parseColor("#E57373"),
                Color.parseColor("#F06292"),
                Color.parseColor("#BA68C8"),
                Color.parseColor("#9575CD"),
                Color.parseColor("#7986CB"),
                Color.parseColor("#4FC3F7"),
                Color.parseColor("#4DD0E1"),
                Color.parseColor("#4DB6AC"),
                Color.parseColor("#81C784"),
                Color.parseColor("#AED581"),
                Color.parseColor("#FFD54F"),
                Color.parseColor("#FFB74D"),
                Color.parseColor("#FF8A65"),
                Color.parseColor("#A1887F"),
                Color.parseColor("#90A4AE"),
                Color.parseColor("#F44336"),
                Color.parseColor("#E91E63"),
                Color.parseColor("#9C27B0"),
                Color.parseColor("#3F51B5"),
                Color.parseColor("#00BCD4")
        };

        // --- ИЗМЕНЕНИЯ ЗДЕСЬ ---
        for (int i = 0; i < colorViews.size(); i++) {
            final int colorIndex = i;
            View colorView = colorViews.get(i);
            ImageView colorCircle = colorView.findViewById(R.id.color_circle);

            // Установка цвета
            Drawable baseDrawable = ContextCompat.getDrawable(this, R.drawable.color_circle).mutate();
            if (baseDrawable instanceof GradientDrawable) {
                ((GradientDrawable) baseDrawable).setColor(eventColors[colorIndex]);
            }
            colorCircle.setImageDrawable(baseDrawable);

            // 1. Принудительно ставим описание на контейнер
            colorView.setContentDescription(getString(R.string.a11y_color_preset, i + 1));
            // Делаем контейнер "главным" для доступности
            colorView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);

            // 2. ИГНОРИРУЕМ внутреннюю картинку, чтобы TalkBack не читал её ошибки
            colorCircle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

            // Если там есть еще stroke (обводка), её тоже игнорируем
            View stroke = colorView.findViewById(R.id.color_stroke);
            if (stroke != null) {
                stroke.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            }

            colorView.setOnClickListener(v -> selectColor(v, eventColors[colorIndex]));
        }

        if (!isEditMode) {
            selectColor(colorViews.get(0), eventColors[0]);
        }
    }    private void selectColor(View selectedView, int color) {
        selectedColor = color;

        // 1. Сбрасываем все пресеты (из HorizontalScrollView)
        for (View view : colorViews) {
            ImageView stroke = view.findViewById(R.id.color_stroke);
            stroke.setVisibility(View.GONE);
            // Сбрасываем анимацию масштабирования
            view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(200).start();
        }

        // 2. Сбрасываем кастомную кнопку
        ivCustomColorStroke.setVisibility(View.GONE);
        btnCustomColor.animate().scaleX(1.0f).scaleY(1.0f).setDuration(200).start();

        // 3. Активируем выбранный элемент
        if (selectedView == btnCustomColor) {
            // Выбрана кастомная кнопка
            ivCustomColorStroke.setVisibility(View.VISIBLE);
            btnCustomColor.animate().scaleX(1.1f).scaleY(1.1f).setDuration(200).start();

            // TalkBack: Озвучиваем выбор
            btnCustomColor.announceForAccessibility(getString(R.string.a11y_custom_color_selected));
        } else {
            // Выбран один из пресетов
            ImageView stroke = selectedView.findViewById(R.id.color_stroke);
            if (stroke != null) {
                stroke.setVisibility(View.VISIBLE);
                selectedView.animate().scaleX(1.1f).scaleY(1.1f).setDuration(200).start();
            }

            // Сбрасываем тинт с иконки "+"
            ivCustomColorIcon.setColorFilter(null); // Сброс на дефолтный (серый)
            ivCustomColorIcon.setVisibility(View.VISIBLE);

            // TalkBack: Озвучиваем выбор конкретного цвета
            int index = -1;
            for(int i=0; i<colorViews.size(); i++) {
                if(colorViews.get(i) == selectedView) { index = i; break; }
            }
            if (index != -1) {
                selectedView.announceForAccessibility(getString(R.string.a11y_color_selected, index + 1));
            }
        }
    }

    private boolean isPresetColor(int color) {
        for (int preset : eventColors) {
            if (preset == color) {
                return true;
            }
        }
        return false;
    }

    private void handleIntent() {
        Intent intent = getIntent();
        if (intent.hasExtra("EDIT_EVENT")) {
            isEditMode = true;
            currentEvent = (Event) intent.getSerializableExtra("EDIT_EVENT");
            tvToolbarTitle.setText(getString(R.string.title_edit_event));
            btnSave.setText(getString(R.string.action_save));
            populateFields();
        } else if (intent.hasExtra("SELECTED_DATE")) {
            isEditMode = false;
            selectedDate = intent.getStringExtra("SELECTED_DATE");
            tvToolbarTitle.setText(getString(R.string.title_add_event));
            btnSave.setText(getString(R.string.action_add));
        }
    }
    private void populateFields() {
        if (currentEvent == null) return;
        etName.setText(currentEvent.getName());
        actvCategory.setText(currentEvent.getCategory());
        etTime.setText(currentEvent.getTime());
        etDescription.setText(currentEvent.getDescription());

        if (currentEvent.getEventColor() != 0) {
            int eventColor = currentEvent.getEventColor();

            if (isPresetColor(eventColor)) {
                // Это пресет
                for (int i = 0; i < eventColors.length; i++) {
                    if (eventColors[i] == eventColor) {
                        selectColor(colorViews.get(i), eventColors[i]);
                        break;
                    }
                }
            } else {
                // Это кастомный цвет, выбранный из палитры
                selectColor(btnCustomColor, eventColor);

                Drawable baseDrawable = ivCustomColorCircle.getDrawable().mutate();
                if (baseDrawable instanceof GradientDrawable) {
                    ((GradientDrawable) baseDrawable).setColor(eventColor);
                }

                // Перекрашиваем иконку "плюс" в белый
                ivCustomColorIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
                ivCustomColorIcon.setVisibility(View.VISIBLE); // Убедимся, что она видна
            }
        }
    }

    private void setupListeners() {
        ivBackButton.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveEvent());
        etTime.setOnClickListener(v -> showTimePicker());
        btnCustomColor.setOnClickListener(v -> openColorPickerDialog());

        View.OnKeyListener hideKeyboardListener = (v, keyCode, event) -> {
            if ((event.getAction() == KeyEvent.ACTION_DOWN) && (keyCode == KeyEvent.KEYCODE_ENTER)) {
                hideKeyboard(v);
                v.clearFocus();
                return true;
            }
            return false;
        };
        etName.setOnKeyListener(hideKeyboardListener);
        etDescription.setOnKeyListener(hideKeyboardListener);
        actvCategory.setOnKeyListener(hideKeyboardListener);
    }


    private void openColorPickerDialog() {
        ColorPickerDialog.newBuilder()
                .setDialogType(ColorPickerDialog.TYPE_CUSTOM)
                .setAllowPresets(true) // Позволяет пользователю сохранять свои цвета
                .setDialogId(CUSTOM_COLOR_DIALOG_ID) // Наш ID, чтобы отловить ответ
                .setColor(selectedColor) // Начальный цвет
                .setShowAlphaSlider(false) // Отключаем ползунок прозрачности
                // <-- УДАЛЕНА СТРОКА .setDialogTheme() -->
                .show(this); // 'this' - это наша Activity, которая implement
    }

    @Override
    public void onColorSelected(int dialogId, int color) {
        // Срабатывает, когда пользователь нажимает "ОК"
        if (dialogId == CUSTOM_COLOR_DIALOG_ID) {

            // 1. Устанавливаем его как выбранный
            selectColor(btnCustomColor, color);

            // 2. Обновляем фон кастомной кнопки
            Drawable baseDrawable = ivCustomColorCircle.getDrawable().mutate();
            if (baseDrawable instanceof GradientDrawable) {
                ((GradientDrawable) baseDrawable).setColor(color);
            }

            // 3. Перекрашиваем иконку "плюс" в белый
            ivCustomColorIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
            ivCustomColorIcon.setVisibility(View.VISIBLE); // Убедимся, что она видна
        }
    }

    @Override
    public void onDialogDismissed(int dialogId) {
        // Срабатывает, когда пользователь нажимает "Отмена"
        // (Нам здесь ничего делать не нужно)
    }
    // ▲▲▲ КОНЕЦ НОВЫХ МЕТОДОВ ▲▲▲


    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        int currentHour = calendar.get(Calendar.HOUR_OF_DAY);
        int currentMinute = calendar.get(Calendar.MINUTE);

        MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                .setTheme(R.style.App_MaterialTimePicker_Light)
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(currentHour)
                .setMinute(currentMinute)
                .setTitleText(getString(R.string.title_time_picker))
                .build();

        timePicker.addOnPositiveButtonClickListener(dialog -> {
            int hour = timePicker.getHour();
            int minute = timePicker.getMinute();
            String formattedTime = String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
            etTime.setText(formattedTime);
            // TalkBack: Озвучиваем установленное время
            etTime.announceForAccessibility(formattedTime);
        });

        timePicker.show(getSupportFragmentManager(), "time_picker");
    }
    private void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    private void saveEvent() {
        String name = etName.getText().toString().trim();
        String time = etTime.getText().toString().trim();
        String category = actvCategory.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        if (name.isEmpty()) {
            Toast.makeText(this, getString(R.string.error_empty_name), Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> eventMap = new HashMap<>();
        eventMap.put("name", name);
        eventMap.put("time", time);
        eventMap.put("category", category);
        eventMap.put("description", description);
        if (selectedColor != 0) {
            eventMap.put("eventColor", selectedColor);
        }

        if (isEditMode) {
            updateEventInFirestore(eventMap);
        } else {
            addEventToFirestore(eventMap);
        }
    }
// (в AddEventActivity.java)

    private void addEventToFirestore(Map<String, Object> eventMap) {
        String groupId = null;

        eventMap.put("date", selectedDate);
        eventMap.put("userId", currentUser.getUid());
        eventMap.put("groupId", groupId);
        eventMap.put("type", "event");
        eventMap.put("creationTimestamp", FieldValue.serverTimestamp());

        // Используем .add(), но сохраняем результат, чтобы получить ID
        db.collection("event_family").add(eventMap)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, getString(R.string.msg_event_added), Toast.LENGTH_SHORT).show();

                    String eventId = documentReference.getId(); // <--- ВОТ ID НОВОГО СОБЫТИЯ

                    // Данные для лога
                    String name = (String) eventMap.get("name");
                    int color = 0;
                    if (eventMap.containsKey("eventColor")) {
                        Object colorObj = eventMap.get("eventColor");
                        if (colorObj instanceof Long) {
                            color = ((Long) colorObj).intValue();
                        } else if (colorObj instanceof Integer) {
                            color = (Integer) colorObj;
                        }
                    } else if (selectedColor != 0) {
                        color = selectedColor;
                    }

                    // Передаем ID события в логгер
                    UserActivityLogger.logEventActivity(
                            currentUser.getUid(),
                            UserActivityLogger.LOG_TYPE_CALENDAR,
                            "Создал событие: " + name,
                            selectedDate,
                            color,
                            eventId // <--- Передаем ID
                    );

                    setResult(Activity.RESULT_OK);
                    finish();
                })
                .addOnFailureListener(e -> Toast.makeText(this, getString(R.string.error_generic, e.getMessage()), Toast.LENGTH_SHORT).show());
    }
    private void updateEventInFirestore(Map<String, Object> eventMap) {
        if (currentEvent == null || currentEvent.getId() == null) {
            Toast.makeText(this, getString(R.string.error_id_not_found), Toast.LENGTH_SHORT).show();
            return;
        }
        db.collection("event_family").document(currentEvent.getId()).update(eventMap)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, getString(R.string.msg_event_updated), Toast.LENGTH_SHORT).show();
                    setResult(Activity.RESULT_OK);
                    finish();
                })
                .addOnFailureListener(e -> Toast.makeText(this, getString(R.string.error_generic, e.getMessage()), Toast.LENGTH_SHORT).show());
    }}