package com.example.calendarfamely;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import com.example.calendarfamely.UserActivityLogger;


import com.example.calendarfamely.events.ui.view.CustomCalendarView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.jaredrummler.android.colorpicker.ColorPickerDialog;
import com.jaredrummler.android.colorpicker.ColorPickerDialogListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AssignTaskActivity extends AppCompatActivity implements CustomCalendarView.OnDateSelectedListener, ColorPickerDialogListener {

    private static final String TAG = "AssignTaskActivity";
    private static final int CUSTOM_COLOR_DIALOG_ID = 1; // ID для этого диалога

    // Views
    private ImageView ivExit;
    private TextView tvTitle, tvSelectedDateHeader;
    private CustomCalendarView calendarView;
    private ImageView btnPrevMonth, btnNextMonth;
    private TextView monthTextHeader, yearTextHeader, todayButton;
    private LinearLayout taskInputContainer;

    private TextInputLayout tilTaskName, tilTaskTime, tilTaskReward;
    private TextInputEditText etTaskName, etTaskTime, etTaskReward;

    private SwitchMaterial switchPhotoReport;
    private MaterialButton btnSaveTask;

    // --- НОВЫЕ VIEWS ДЛЯ ВЫБОРА ЦВЕТА ---
    private List<View> colorViews;
    private View btnCustomColor;
    private ImageView ivCustomColorCircle;
    private ImageView ivCustomColorIcon;
    private ImageView ivCustomColorStroke;
    private int selectedColor = 0;
    private int[] eventColors;
    private String assignerUsername;
    // --- КОНЕЦ НОВЫХ VIEWS ---

    // Data
    private Calendar currentDisplayedDate = Calendar.getInstance();
    private Calendar selectedDate = Calendar.getInstance();
    private String memberUid;
    private String memberName;
    private String assignerUid;
    private SharedViewModel sharedViewModel;
    private boolean isAssignerChild = false;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseUser currentUser;




    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assign_task);

        // 1. Get Intent Data
        memberUid = getIntent().getStringExtra("MEMBER_UID");
        memberName = getIntent().getStringExtra("MEMBER_NAME");

        // 2. Init Firebase
        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Ошибка: не найден текущий пользователь", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        assignerUid = currentUser.getUid();

        // 3. Init Views
        initViews();

        // ▼▼▼ НОВЫЙ БЛОК: Получаем статус (Ребенок/Взрослый) ▼▼▼
        // (Требует import androidx.lifecycle.ViewModelProvider;)
        sharedViewModel = new ViewModelProvider(this).get(SharedViewModel.class);
        sharedViewModel.isChildAccount().observe(this, isChild -> {
            if (isChild != null) {
                this.isAssignerChild = isChild;
            }
        });
        // ▲▲▲ КОНЕЦ ▲▲▲

        // 4. Загружаем имя автора задачи (логика из прошлого шага)
        db.collection("users_family").document(assignerUid).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        assignerUsername = snapshot.getString("username");
                        btnSaveTask.setEnabled(true); // Активируем кнопку
                        btnSaveTask.setText("Добавить задачу");
                    } else {
                        Log.w(TAG, "Не удалось найти имя автора задачи");
                        Toast.makeText(this, "Ошибка: не удалось загрузить данные", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Ошибка при загрузке имени автора", e);
                    Toast.makeText(this, "Ошибка: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    finish();
                });

        // 5. Setup Logic
        setupCalendar();
        setupColorPicker();
        setupListeners();
        updateHeaderText();

        // 6. Select today by default
        onDateSelected(Calendar.getInstance());
    }

    private void initViews() {
        ivExit = findViewById(R.id.iv_exit);
        tvTitle = findViewById(R.id.tv_assign_task_title);
        tvTitle.setText("Задача для " + memberName);

        calendarView = findViewById(R.id.custom_calendar_view_task);
        btnPrevMonth = findViewById(R.id.btn_prev_month);
        btnNextMonth = findViewById(R.id.btn_next_month);
        monthTextHeader = findViewById(R.id.month_text_header);
        yearTextHeader = findViewById(R.id.year_text_header);
        todayButton = findViewById(R.id.today_button);

        taskInputContainer = findViewById(R.id.task_input_container);
        tvSelectedDateHeader = findViewById(R.id.tv_selected_date_header);

        tilTaskName = findViewById(R.id.til_task_name);
        tilTaskReward = findViewById(R.id.til_task_reward); // Порядок как в XML
        tilTaskTime = findViewById(R.id.til_task_time);

        etTaskName = findViewById(R.id.et_task_name);
        etTaskReward = findViewById(R.id.et_task_reward); // Порядок как в XML
        etTaskTime = findViewById(R.id.et_task_time);
        switchPhotoReport = findViewById(R.id.switch_photo_report);
        btnSaveTask = findViewById(R.id.btn_save_task);

        // --- НОВАЯ ИНИЦИАЛИЗАЦИЯ ДЛЯ ЦВЕТА ---
        btnCustomColor = findViewById(R.id.btn_custom_color);
        ivCustomColorCircle = findViewById(R.id.custom_color_circle);
        ivCustomColorIcon = findViewById(R.id.custom_color_icon);
        ivCustomColorStroke = findViewById(R.id.custom_color_stroke);
        // --- КОНЕЦ ---

        // ▼▼▼ ИЗМЕНЕНИЕ: Кнопка неактивна, пока не загрузим имя автора ▼▼▼
        btnSaveTask.setEnabled(false);
        btnSaveTask.setText("Загрузка...");
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

        // (Фикс иконок остался, он полезен)
        tilTaskName.post(() -> forceIconWrapContent(tilTaskName));
        tilTaskTime.post(() -> forceIconWrapContent(tilTaskTime));
        tilTaskReward.post(() -> forceIconWrapContent(tilTaskReward));
    }    // (Этот метод без изменений)
    private void forceIconWrapContent(TextInputLayout textInputLayout) {
        if (textInputLayout == null) {
            return;
        }
        ImageView icon = textInputLayout.findViewById(com.google.android.material.R.id.text_input_start_icon);
        if (icon != null) {
            ViewGroup.LayoutParams params = icon.getLayoutParams();
            params.width = ViewGroup.LayoutParams.WRAP_CONTENT;
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            icon.setLayoutParams(params);
            icon.setScaleType(ImageView.ScaleType.CENTER);
        }
    }

    // (Этот метод без изменений)
    private void setupCalendar() {
        calendarView.setOnDateSelectedListener(this);
        calendarView.setEventDateTypes(new HashMap<>());
        calendarView.setDate(currentDisplayedDate, selectedDate);
    }

    // --- НОВЫЙ МЕТОД (из AddEventActivity) ---
    private void setupColorPicker() {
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
            ImageView colorCircle = colorView.findViewById(R.id.color_circle);

            Drawable baseDrawable = ContextCompat.getDrawable(this, R.drawable.color_circle).mutate();
            if (baseDrawable instanceof GradientDrawable) {
                ((GradientDrawable) baseDrawable).setColor(eventColors[colorIndex]);
            }
            colorCircle.setImageDrawable(baseDrawable);

            colorView.setOnClickListener(v -> selectColor(v, eventColors[colorIndex]));
        }

        // Выбираем первый цвет по умолчанию
        selectColor(colorViews.get(0), eventColors[0]);
    }

    // --- НОВЫЙ МЕТОД (из AddEventActivity) ---
    private void selectColor(View selectedView, int color) {
        selectedColor = color;

        // 1. Сбрасываем все пресеты
        for (View view : colorViews) {
            ImageView stroke = view.findViewById(R.id.color_stroke);
            stroke.setVisibility(View.GONE);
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


    private void setupListeners() {
        ivExit.setOnClickListener(v -> finish());

        btnPrevMonth.setOnClickListener(v -> {
            currentDisplayedDate.add(Calendar.MONTH, -1);
            updateCalendarView();
        });

        btnNextMonth.setOnClickListener(v -> {
            currentDisplayedDate.add(Calendar.MONTH, 1);
            updateCalendarView();
        });

        todayButton.setOnClickListener(v -> {
            currentDisplayedDate = Calendar.getInstance();
            onDateSelected(currentDisplayedDate);
        });

        etTaskTime.setOnClickListener(v -> showTimePicker());
        btnSaveTask.setOnClickListener(v -> saveTask());

        // --- НОВЫЙ СЛУШАТЕЛЬ ---
        btnCustomColor.setOnClickListener(v -> openColorPickerDialog());
        // --- КОНЕЦ ---
    }

    // (Этот метод без изменений)
    private void updateCalendarView() {
        calendarView.setDate(currentDisplayedDate, selectedDate);
        updateHeaderText();
    }

    // (Этот метод без изменений)
    private void updateHeaderText() {
        SimpleDateFormat monthFormat = new SimpleDateFormat("LLLL", new Locale("ru"));
        String monthName = monthFormat.format(currentDisplayedDate.getTime());
        monthName = monthName.substring(0, 1).toUpperCase() + monthName.substring(1);
        String yearName = String.valueOf(currentDisplayedDate.get(Calendar.YEAR));

        monthTextHeader.setText(monthName);
        yearTextHeader.setText(yearName);

        Calendar today = Calendar.getInstance();
        boolean isCurrentMonthAndYear = currentDisplayedDate.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                currentDisplayedDate.get(Calendar.MONTH) == today.get(Calendar.MONTH);

        if (isCurrentMonthAndYear) {
            todayButton.setBackgroundResource(R.drawable.task_today_background);
            todayButton.setTextColor(Color.WHITE);
        } else {
            todayButton.setBackground(null);
            todayButton.setTextColor(Color.WHITE);
        }
    }

    // (Этот метод без изменений)
    @Override
    public void onDateSelected(Calendar date) {
        selectedDate = (Calendar) date.clone();
        currentDisplayedDate = (Calendar) date.clone();
        updateCalendarView();

        SimpleDateFormat headerFormat = new SimpleDateFormat("d MMMM yyyy", new Locale("ru"));
        tvSelectedDateHeader.setText("Задача на: " + headerFormat.format(selectedDate.getTime()));
        taskInputContainer.setVisibility(View.VISIBLE);
    }

    // (Этот метод без изменений)
    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        int currentHour = calendar.get(Calendar.HOUR_OF_DAY);
        int currentMinute = calendar.get(Calendar.MINUTE);

        MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                .setTheme(R.style.App_MaterialTimePicker_Light)
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(currentHour)
                .setMinute(currentMinute)
                .setTitleText("Выберите время")
                .build();

        timePicker.addOnPositiveButtonClickListener(dialog -> {
            int hour = timePicker.getHour();
            int minute = timePicker.getMinute();
            etTaskTime.setText(String.format(Locale.getDefault(), "%02d:%02d", hour, minute));
        });

        timePicker.show(getSupportFragmentManager(), "time_picker");
    }

    // --- НОВЫЕ МЕТОДЫ ДЛЯ ДИАЛОГА ВЫБОРА ЦВЕТА ---
    private void openColorPickerDialog() {
        ColorPickerDialog.newBuilder()
                .setDialogType(ColorPickerDialog.TYPE_CUSTOM)
                .setAllowPresets(true)
                .setDialogId(CUSTOM_COLOR_DIALOG_ID)
                .setColor(selectedColor)
                .setShowAlphaSlider(false)
                .show(this);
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
    // --- КОНЕЦ НОВЫХ МЕТОДОВ ---

// (В AssignTaskActivity.java)

// (В AssignTaskActivity.java)

    private void saveTask() {
        hideKeyboard(etTaskName);
        String taskName = etTaskName.getText().toString().trim();

        if (taskName.isEmpty()) {
            Toast.makeText(this, "Введите текст задачи", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSaveTask.setEnabled(false);
        btnSaveTask.setText("Проверка...");

        // Если назначающий - ребенок, сначала проверяем лимит
        if (isAssignerChild) {
            checkLimitAndSave(taskName);
        } else {
            // Взрослые сохраняют сразу
            proceedToSave(taskName);
        }
    }
    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

    // ▼▼▼ НОВЫЙ МЕТОД: Проверка лимита для детей ▼▼▼
    private void checkLimitAndSave(String taskName) {
        Log.d(TAG, "Пользователь - ребенок. Проверка лимита...");

        // Ищем задачи от этого ребенка (assignerId)
        // этому пользователю (userId)
        // со статусом "pending" (активные)
        db.collection("event_family")
                .whereEqualTo("assignerId", assignerUid)
                .whereEqualTo("userId", memberUid)
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    int activeTasksCount = querySnapshot.size();
                    Log.d(TAG, "Найдено " + activeTasksCount + " активных задач для этого пользователя.");

                    if (activeTasksCount >= 5) {
                        // Лимит достигнут
                        Toast.makeText(this, "Ошибка: Вы не можете назначить более 5 активных задач этому пользователю.", Toast.LENGTH_LONG).show();
                        btnSaveTask.setEnabled(true);
                        btnSaveTask.setText("Добавить задачу");
                    } else {
                        // Лимит не достигнут, сохраняем
                        proceedToSave(taskName);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Ошибка при проверке лимита задач", e);
                    Toast.makeText(this, "Ошибка проверки: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    btnSaveTask.setEnabled(true);
                    btnSaveTask.setText("Добавить задачу");
                });
    }
    // ▲▲▲ КОНЕЦ НОВОГО МЕТОДА ▲▲▲

    // ▼▼▼ НОВЫЙ МЕТОД: Логика сохранения (бывший saveTask) ▼▼▼
// (в AssignTaskActivity.java)

    private void proceedToSave(String taskName) {
        btnSaveTask.setText("Добавляю...");

        String taskTime = etTaskTime.getText().toString().trim();
        String taskReward = etTaskReward.getText().toString().trim();
        boolean photoRequired = switchPhotoReport.isChecked();

        Map<String, Object> taskMap = new HashMap<>();
        taskMap.put("name", taskName);
        taskMap.put("time", taskTime);
        taskMap.put("reward", taskReward);
        taskMap.put("photoReportRequired", photoRequired);
        taskMap.put("date", getFormattedDate(selectedDate));
        taskMap.put("userId", memberUid); // Кому задача
        taskMap.put("assignerId", assignerUid); // Кто выдал задачу
        taskMap.put("assignerUsername", assignerUsername); // Имя того, кто выдал
        taskMap.put("status", "pending"); // Статус по умолчанию
        taskMap.put("type", "task"); // Тип для EventFragment
        taskMap.put("groupId", null); // Это личная задача
        taskMap.put("creationTimestamp", FieldValue.serverTimestamp());

        if (selectedColor != 0) {
            taskMap.put("eventColor", selectedColor);
        }

        db.collection("event_family").add(taskMap)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Задача успешно добавлена!", Toast.LENGTH_SHORT).show();

                    // ▼▼▼ НОВЫЙ БЛОК: Логгирование ▼▼▼
                    UserActivityLogger.logActivity(
                            assignerUid, // ID ребенка, который назначает
                            UserActivityLogger.LOG_TYPE_DAILY,
                            "Назначил(а) задачу '" + taskName + "' пользователю " + memberName
                    );
                    // ▲▲▲ КОНЕЦ ▲▲▲

                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Ошибка: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    btnSaveTask.setEnabled(true);
                    btnSaveTask.setText("Добавить задачу");
                });
    }// (Этот метод без изменений)
    private String getFormattedDate(Calendar cal) {
        if (cal == null) return null;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return sdf.format(cal.getTime());
    }

    // (Этот метод без изменений)
    private void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }
}