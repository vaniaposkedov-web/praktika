package com.example.calendarfamely;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarfamely.events.model.Event;
import com.example.calendarfamely.events.ui.FullScreenImageFragment;
import com.example.calendarfamely.events.ui.adapters.EventAdapter;
import com.example.calendarfamely.events.ui.view.SimpleCalendarView;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class GroupCalendarActivity extends AppCompatActivity implements EventAdapter.OnEventInteractionListener {

    private static final String TAG = "GroupCalendarActivity";

    private String groupId;
    private String groupName;

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private FirebaseStorage storage;

    private SimpleCalendarView calendarView;
    private TextView tvSelectedDateLabel, tvGroupName, tvMonthYearTitle;
    private ImageView btnPrevMonth, btnNextMonth;
    private LinearLayout layoutEditModeContainer;

    private RecyclerView rvSchedule;
    private GroupScheduleAdapter scheduleAdapter;// Используем EventAdapter, а не GroupScheduleAdapter
    private final List<Event> dailyEvents = new ArrayList<>();

    private RecyclerView rvTemplates;
    private GroupTemplatesAdapter templatesAdapter;
    private final List<Event> templateEvents = new ArrayList<>();

    private ExtendedFloatingActionButton fabAddTemplate;
    private ExtendedFloatingActionButton fabNotifyChanges;

    private final Calendar selectedDate = Calendar.getInstance();
    private final Calendar displayedDate = Calendar.getInstance();
    private boolean isEditMode = false;
    private boolean isCurrentUserAdmin = false;
    private Event selectedTemplate = null;

    private final Map<String, Integer> loadedMonthEventCounts = new HashMap<>();
    private final Set<String> loadedMonthEventDates = new HashSet<>();

    private boolean isProcessingAssignment = false;
    private boolean hasUnsavedNotifications = false;
    private long lastVisitTime;

    private ListenerRegistration dotsListener;
    private String selectedEventIdForPhoto;

    private final SimpleDateFormat dbDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    // Лаунчер для выбора фото
    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    Uri imageUri = result.getData().getData();
                    uploadImageToStorage(selectedEventIdForPhoto, imageUri);
                }
            }
    );


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_group_calendar);

        groupId = getIntent().getStringExtra("GROUP_ID");
        groupName = getIntent().getStringExtra("GROUP_NAME"); // <-- Чтение GROUP_NAME

        if (groupId == null) {
            Toast.makeText(this, "Ошибка: ID группы не передан", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        storage = FirebaseStorage.getInstance();

        // 1. Читаем время последнего визита
        android.content.SharedPreferences prefs = getSharedPreferences("CalendarPrefs", MODE_PRIVATE);
        lastVisitTime = prefs.getLong("last_visit_" + groupId, 0);

        initViews(); // <-- initViews обновит заголовок, используя groupName
        checkAdminRights();
        setupCalendar();
        setupLists();

        loadEventsForDate(selectedDate);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (calendarView != null) {
            loadEventsDots(displayedDate);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        android.content.SharedPreferences prefs = getSharedPreferences("CalendarPrefs", MODE_PRIVATE);
        prefs.edit().putLong("last_visit_" + groupId, System.currentTimeMillis()).apply();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dotsListener != null) {
            dotsListener.remove();
        }
    }

    // GroupCalendarActivity.java
    private void initViews() {
        calendarView = findViewById(R.id.calendar_view_schedule);
        tvSelectedDateLabel = findViewById(R.id.tv_selected_date_label);
        tvGroupName = findViewById(R.id.tv_calendar_group_name);
        rvSchedule = findViewById(R.id.rv_daily_schedule);
        layoutEditModeContainer = findViewById(R.id.layout_edit_mode_container);
        rvTemplates = findViewById(R.id.rv_templates);

        fabAddTemplate = findViewById(R.id.fab_add_schedule_item);
        fabNotifyChanges = findViewById(R.id.fab_notify_changes);

        MaterialButtonToggleGroup toggleGroup = findViewById(R.id.toggle_mode_group);
        toggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                updateToggleVisuals(checkedId);
                setEditMode(checkedId == R.id.btn_mode_edit);
            }
        });
        updateToggleVisuals(toggleGroup.getCheckedButtonId());

        tvMonthYearTitle = findViewById(R.id.tv_month_year_title);
        btnPrevMonth = findViewById(R.id.btn_prev_month);
        btnNextMonth = findViewById(R.id.btn_next_month);

        if (groupName != null) {
            tvGroupName.setText("Расписание: " + groupName);
        } else {
            tvGroupName.setText("Календарь группы");
        }

        // ИСПРАВЛЕНИЕ: Логика кнопки "Назад"
        findViewById(R.id.iv_back_calendar).setOnClickListener(v -> handleBackNavigation());

        fabAddTemplate.setOnClickListener(v -> showAddTemplateBottomSheet());
        fabNotifyChanges.setOnClickListener(v -> sendGroupNotification());

        btnPrevMonth.setOnClickListener(v -> {
            animateView(v);
            changeMonth(-1);
        });
        btnNextMonth.setOnClickListener(v -> {
            animateView(v);
            changeMonth(1);
        });
    }
    private void animateView(View view) {
        view.animate().scaleX(0.7f).scaleY(0.7f).setDuration(120)
                .withEndAction(() -> view.animate().scaleX(1f).scaleY(1f).setDuration(120).start()).start();
    }

    private void updateToggleVisuals(int checkedId) {
        MaterialButton btnView = findViewById(R.id.btn_mode_view);
        MaterialButton btnEdit = findViewById(R.id.btn_mode_edit);

        int activeColor = ContextCompat.getColor(this, R.color.tab_color_profile);
        int whiteColor = Color.WHITE;
        int strokeWidthPx = 4;

        if (checkedId == R.id.btn_mode_view) {
            animateColorChange(btnView, activeColor, whiteColor, whiteColor, activeColor, 0);
            animateColorChange(btnEdit, whiteColor, activeColor, activeColor, activeColor, strokeWidthPx);
        } else {
            animateColorChange(btnView, whiteColor, activeColor, activeColor, activeColor, strokeWidthPx);
            animateColorChange(btnEdit, activeColor, whiteColor, whiteColor, activeColor, 0);
        }
    }

    private void handleBackNavigation() {
        // isTaskRoot() вернет true, если эта Activity — единственная в стеке (запуск из уведомления)
        if (isTaskRoot()) {
            // 1. Возвращаемся в MainActivity (создает новый чистый стек)
            Intent mainIntent = new Intent(this, MainActivity.class);
            // Флаги очищают стек и создают новую задачу, гарантируя, что MainActivity будет корнем
            mainIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(mainIntent);

            // 2. Открываем GroupDetailsActivity, используя GROUP_ID
            Intent detailsIntent = new Intent(this, GroupDetailsActivity.class);
            detailsIntent.putExtra("GROUP_ID", groupId);
            // Не используем FLAG_ACTIVITY_NEW_TASK, так как Main уже создал новый стек
            startActivity(detailsIntent);

            // 3. Закрываем текущую GroupCalendarActivity
            finish();
        } else {
            // Мы были вызваны из GroupDetailsActivity (или другого места),
            // просто завершаем текущую активность для возврата.
            finish();
        }
    }

    private void animateColorChange(MaterialButton button, int targetBgColor, int targetTextColor, int targetIconColor, int targetStrokeColor, int targetStrokeWidth) {
        int duration = 250;
        int currentBgColor = (button.getBackgroundTintList() != null) ? button.getBackgroundTintList().getDefaultColor() : Color.WHITE;

        ValueAnimator bgAnimator = ValueAnimator.ofObject(new ArgbEvaluator(), currentBgColor, targetBgColor);
        bgAnimator.setDuration(duration);
        bgAnimator.addUpdateListener(animator -> button.setBackgroundTintList(ColorStateList.valueOf((int) animator.getAnimatedValue())));
        bgAnimator.start();

        int currentTextColor = button.getCurrentTextColor();
        ValueAnimator textAnimator = ValueAnimator.ofObject(new ArgbEvaluator(), currentTextColor, targetTextColor);
        textAnimator.setDuration(duration);
        textAnimator.addUpdateListener(animator -> button.setTextColor((int) animator.getAnimatedValue()));
        textAnimator.start();

        ColorStateList currentIconTint = button.getIconTint();
        int currentIconColor = (currentIconTint != null) ? currentIconTint.getDefaultColor() : targetIconColor;
        ValueAnimator iconAnimator = ValueAnimator.ofObject(new ArgbEvaluator(), currentIconColor, targetIconColor);
        iconAnimator.setDuration(duration);
        iconAnimator.addUpdateListener(animator -> button.setIconTint(ColorStateList.valueOf((int) animator.getAnimatedValue())));
        iconAnimator.start();

        ColorStateList currentStroke = button.getStrokeColor();
        int startStroke = (currentStroke != null) ? currentStroke.getDefaultColor() : targetStrokeColor;
        ValueAnimator strokeAnimator = ValueAnimator.ofObject(new ArgbEvaluator(), startStroke, targetStrokeColor);
        strokeAnimator.setDuration(duration);
        strokeAnimator.addUpdateListener(animator -> button.setStrokeColor(ColorStateList.valueOf((int) animator.getAnimatedValue())));
        strokeAnimator.start();

        button.setStrokeWidth(targetStrokeWidth);
    }

    private void checkAdminRights() {
        if (auth.getCurrentUser() == null) return;
        String currentUserId = auth.getCurrentUser().getUid();

        db.collection("groups").document(groupId).get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                String creatorId = snapshot.getString("creatorId");
                List<Map<String, Object>> members = (List<Map<String, Object>>) snapshot.get("members");

                isCurrentUserAdmin = false;
                if (currentUserId.equals(creatorId)) {
                    isCurrentUserAdmin = true;
                } else if (members != null) {
                    for (Map<String, Object> m : members) {
                        if (currentUserId.equals(m.get("userId")) && "admin".equals(m.get("role"))) {
                            isCurrentUserAdmin = true;
                            break;
                        }
                    }
                }

                View toggleGroup = findViewById(R.id.toggle_mode_group);
                if (isCurrentUserAdmin) {
                    toggleGroup.setVisibility(View.VISIBLE);
                    loadTemplates();
                } else {
                    toggleGroup.setVisibility(View.GONE);
                }
            }
        });
    }

    private void setEditMode(boolean enable) {
        this.isEditMode = enable;

        // Передаем состояние в адаптер, чтобы показать/скрыть кнопки удаления
        if (scheduleAdapter != null) {
            scheduleAdapter.setEditMode(enable);
        }

        if (enable) {
            layoutEditModeContainer.setVisibility(View.VISIBLE);
            fabAddTemplate.setVisibility(View.VISIBLE);
            fabNotifyChanges.setVisibility(hasUnsavedNotifications ? View.VISIBLE : View.GONE);
        } else {
            layoutEditModeContainer.setVisibility(View.GONE);
            fabAddTemplate.setVisibility(View.GONE);
            fabNotifyChanges.setVisibility(View.GONE);

            selectedTemplate = null;
            if (templatesAdapter != null) templatesAdapter.clearSelection();
        }
    }
    private void setupLists() {
        // Инициализируем GroupScheduleAdapter
        scheduleAdapter = new GroupScheduleAdapter(dailyEvents, new GroupScheduleAdapter.OnItemDeleteListener() {
            @Override
            public void onDeleteClick(Event event) {
                deleteEvent(event);
            }
        });

        rvSchedule.setLayoutManager(new LinearLayoutManager(this));
        rvSchedule.setAdapter(scheduleAdapter);
        rvSchedule.setNestedScrollingEnabled(false);

        // ▼▼▼ МАГИЯ АНИМАЦИИ ЗДЕСЬ ▼▼▼
        // Загружаем контроллер анимации
        int resId = R.anim.layout_animation_fall_down;
        android.view.animation.LayoutAnimationController animation = android.view.animation.AnimationUtils.loadLayoutAnimation(this, resId);
        rvSchedule.setLayoutAnimation(animation);
        // ▲▲▲ ▲▲▲

        // Настройка адаптера шаблонов (остается без изменений)
        templatesAdapter = new GroupTemplatesAdapter(templateEvents, new GroupTemplatesAdapter.OnTemplateInteractionListener() {
            @Override
            public void onTemplateSelected(Event template) {
                selectedTemplate = template;
            }

            @Override
            public void onTemplateDeleted(Event template) {
                deleteTemplate(template);
            }
        });

        LinearLayoutManager horizontalLayoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        rvTemplates.setLayoutManager(horizontalLayoutManager);
        rvTemplates.setAdapter(templatesAdapter);
        rvTemplates.setNestedScrollingEnabled(false);
    }

    private void setupCalendar() {
        updateCalendarGrid();
        loadEventsDots(displayedDate);

        calendarView.setOnMonthChangeListener(amount -> changeMonth(amount));

        calendarView.setOnDateSelectedListener(day -> {
            selectedDate.set(Calendar.YEAR, displayedDate.get(Calendar.YEAR));
            selectedDate.set(Calendar.MONTH, displayedDate.get(Calendar.MONTH));
            selectedDate.set(Calendar.DAY_OF_MONTH, day);

            updateSelectedDateLabel();

            if (isEditMode && selectedTemplate != null) {
                assignTemplateToDate(selectedTemplate, selectedDate);
            } else {
                loadEventsForDate(selectedDate);
            }
        });

        updateSelectedDateLabel();
    }

    private void changeMonth(int amount) {
        displayedDate.add(Calendar.MONTH, amount);
        updateCalendarGrid();
        loadEventsDots(displayedDate);
    }

    private void updateCalendarGrid() {
        SimpleDateFormat monthYearFormat = new SimpleDateFormat("LLLL yyyy", new Locale("ru"));
        String monthName = monthYearFormat.format(displayedDate.getTime());
        monthName = monthName.substring(0, 1).toUpperCase() + monthName.substring(1);
        tvMonthYearTitle.setText(monthName);
        calendarView.setDisplayedDate(displayedDate);
    }

    private void updateSelectedDateLabel() {
        SimpleDateFormat sdf = new SimpleDateFormat("d MMMM yyyy, EEEE", new Locale("ru"));
        String formattedDate = sdf.format(selectedDate.getTime());
        formattedDate = formattedDate.substring(0, 1).toUpperCase() + formattedDate.substring(1);
        tvSelectedDateLabel.setText(formattedDate);
    }

    private void loadEventsDots(Calendar monthDate) {
        if (dotsListener != null) {
            dotsListener.remove();
        }

        Calendar start = (Calendar) monthDate.clone();
        start.set(Calendar.DAY_OF_MONTH, 1);
        int firstDayOfWeek = start.get(Calendar.DAY_OF_WEEK) - 2;
        if (firstDayOfWeek < 0) firstDayOfWeek = 6;
        start.add(Calendar.DAY_OF_MONTH, -firstDayOfWeek);

        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_MONTH, 42);

        String startDateStr = dbDateFormat.format(start.getTime());
        String endDateStr = dbDateFormat.format(end.getTime());

        dotsListener = db.collection("event_family")
                .whereEqualTo("groupId", groupId)
                .whereGreaterThanOrEqualTo("date", startDateStr)
                .whereLessThanOrEqualTo("date", endDateStr)
                .addSnapshotListener((querySnapshot, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Ошибка слежения: ", e);
                        return;
                    }
                    if (querySnapshot == null) return;

                    loadedMonthEventCounts.clear();
                    loadedMonthEventDates.clear();

                    List<String> newChangesDates = new ArrayList<>();
                    String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : "";

                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        String date = doc.getString("date");
                        if (date != null) {
                            int currentCount = loadedMonthEventCounts.getOrDefault(date, 0);
                            loadedMonthEventCounts.put(date, currentCount + 1);

                            Timestamp createdTs = doc.getTimestamp("creationTimestamp");
                            String creatorId = doc.getString("creatorId");

                            if (createdTs != null && createdTs.toDate().getTime() > lastVisitTime) {
                                if (!currentUserId.equals(creatorId)) {
                                    if (!newChangesDates.contains(date)) {
                                        newChangesDates.add(date);
                                    }
                                }
                            }
                        }
                    }

                    for (com.google.firebase.firestore.DocumentChange dc : querySnapshot.getDocumentChanges()) {
                        if (dc.getType() == com.google.firebase.firestore.DocumentChange.Type.REMOVED) {
                            String removedDate = dc.getDocument().getString("date");
                            if (removedDate != null) {
                                if (!newChangesDates.contains(removedDate)) {
                                    newChangesDates.add(removedDate);
                                }
                            }
                        }
                    }

                    calendarView.setEventCounts(loadedMonthEventCounts);
                    calendarView.setChangedDates(newChangesDates);
                });
    }

    private void assignTemplateToDate(Event template, Calendar date) {
        if (isProcessingAssignment) return;
        isProcessingAssignment = true;

        String dateString = dbDateFormat.format(date.getTime());

        int currentCount = loadedMonthEventCounts.getOrDefault(dateString, 0);
        if (currentCount >= 4) {
            Toast.makeText(this, "На эту дату уже назначено максимально (4) события", Toast.LENGTH_SHORT).show();
            isProcessingAssignment = false;
            return;
        }

        db.collection("event_family")
                .whereEqualTo("groupId", groupId)
                .whereEqualTo("date", dateString)
                .whereEqualTo("name", template.getName())
                .whereEqualTo("time", template.getTime())
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        Toast.makeText(this, "Этот шаблон уже назначен на этот день!", Toast.LENGTH_SHORT).show();
                        isProcessingAssignment = false;
                    } else {
                        performWriteEvent(template, dateString, date);
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Ошибка проверки: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    isProcessingAssignment = false;
                });
    }

    private void performWriteEvent(Event template, String dateString, Calendar date) {
        Event newEvent = new Event();
        newEvent.setName(template.getName());
        newEvent.setDescription(template.getDescription());
        newEvent.setTime(template.getTime());
        newEvent.setGroupId(template.getGroupId());
        newEvent.setCreatorId(auth.getCurrentUser().getUid());
        newEvent.setForAll(true);
        newEvent.setCreationTimestamp(Timestamp.now());
        newEvent.setDate(dateString);
        newEvent.setType("group_schedule");

        db.collection("event_family").add(newEvent)
                .addOnSuccessListener(docRef -> {
                    Toast.makeText(this, "Назначено: " + template.getName(), Toast.LENGTH_SHORT).show();
                    markScheduleAsChanged();
                    loadEventsForDate(date);
                    isProcessingAssignment = false;
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Ошибка сохранения", Toast.LENGTH_SHORT).show();
                    isProcessingAssignment = false;
                });
    }

    private void markScheduleAsChanged() {
        if (!hasUnsavedNotifications) {
            hasUnsavedNotifications = true;
            fabNotifyChanges.setVisibility(View.VISIBLE);
            fabNotifyChanges.setAlpha(0f);
            fabNotifyChanges.animate().alpha(1f).setDuration(300).start();
        }
    }

    private void sendGroupNotification() {
        if (auth.getCurrentUser() == null) return;

        Map<String, Object> notificationRequest = new HashMap<>();
        notificationRequest.put("groupId", groupId);
        notificationRequest.put("groupName", groupName); // <-- ОТПРАВКА GROUP_NAME
        notificationRequest.put("senderId", auth.getCurrentUser().getUid());
        notificationRequest.put("title", "Изменение в расписании");
        notificationRequest.put("body", "Расписание группы " + groupName + " было обновлено.");
        notificationRequest.put("timestamp", FieldValue.serverTimestamp());
        notificationRequest.put("type", "schedule_update");

        db.collection("notifications_queue")
                .add(notificationRequest)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Уведомления отправляются...", Toast.LENGTH_SHORT).show();
                    hasUnsavedNotifications = false;
                    fabNotifyChanges.setVisibility(View.GONE);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Ошибка отправки: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
    private void showAddTemplateBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View sheetView = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_add_schedule, null);
        bottomSheetDialog.setContentView(sheetView);

        TextInputEditText etTitle = sheetView.findViewById(R.id.et_schedule_title);
        TextInputEditText etTime = sheetView.findViewById(R.id.et_schedule_time);
        MaterialButton btnSave = sheetView.findViewById(R.id.btn_save_schedule);

        setupHideHintOnFocus(etTitle, "Например: Алгебра");
        etTime.setText("09:00");

        etTitle.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE ||
                    (event != null && event.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER && event.getAction() == android.view.KeyEvent.ACTION_DOWN)) {
                android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                }
                v.clearFocus();
                return true;
            }
            return false;
        });

        etTime.setOnClickListener(v -> {
            animateClick(v);
            showMaterialTimePicker(etTime);
        });

        btnSave.setOnClickListener(v -> {
            animateClick(v);
            String title = etTitle.getText().toString().trim();
            String time = etTime.getText().toString().trim();

            if (title.isEmpty()) {
                etTitle.startAnimation(android.view.animation.AnimationUtils.loadAnimation(this, R.anim.shake_error));
                etTitle.setError("Введите название");
                return;
            }
            if (time.isEmpty()) {
                etTime.setError("Укажите время");
                return;
            }

            createTemplate(title, "", time);
            bottomSheetDialog.dismiss();
        });

        bottomSheetDialog.show();
    }

    private void showMaterialTimePicker(TextInputEditText etTime) {
        int hour = 9;
        int minute = 0;
        String currentTime = etTime.getText().toString();
        if (!currentTime.isEmpty() && currentTime.contains(":")) {
            try {
                String[] parts = currentTime.split(":");
                hour = Integer.parseInt(parts[0]);
                minute = Integer.parseInt(parts[1]);
            } catch (NumberFormatException ignored) {}
        }

        com.google.android.material.timepicker.MaterialTimePicker timePicker =
                new com.google.android.material.timepicker.MaterialTimePicker.Builder()
                        .setTheme(R.style.App_MaterialTimePicker_Light)
                        .setTimeFormat(com.google.android.material.timepicker.TimeFormat.CLOCK_24H)
                        .setHour(hour)
                        .setMinute(minute)
                        .setTitleText("Выберите время")
                        .build();

        timePicker.addOnPositiveButtonClickListener(dialog -> {
            int newHour = timePicker.getHour();
            int newMinute = timePicker.getMinute();
            etTime.setText(String.format(java.util.Locale.getDefault(), "%02d:%02d", newHour, newMinute));
        });

        timePicker.show(getSupportFragmentManager(), "time_picker");
    }

    private void animateClick(View view) {
        view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(100)
                .withEndAction(() -> view.animate().scaleX(1f).scaleY(1f).setDuration(100).start()).start();
    }

    private void setupHideHintOnFocus(android.widget.EditText editText, String originalHint) {
        editText.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                editText.setHint("");
                animateClick(v);
            } else {
                if (editText.getText().length() == 0) {
                    editText.setHint(originalHint);
                }
            }
        });
    }

    private void createTemplate(String title, String desc, String time) {
        if (auth.getCurrentUser() == null) return;

        Event template = new Event();
        template.setName(title);
        template.setDescription(desc);
        template.setTime(time);
        template.setGroupId(groupId);
        template.setCreatorId(auth.getCurrentUser().getUid());
        template.setType("group_schedule_template");
        template.setForAll(true);
        template.setCreationTimestamp(Timestamp.now());

        db.collection("event_family").add(template)
                .addOnSuccessListener(docRef -> {
                    Toast.makeText(this, "Шаблон создан", Toast.LENGTH_SHORT).show();
                    loadTemplates();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Ошибка: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void loadTemplates() {
        db.collection("event_family")
                .whereEqualTo("groupId", groupId)
                .whereEqualTo("type", "group_schedule_template")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        templateEvents.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Event event = document.toObject(Event.class);
                            event.setEventId(document.getId());
                            templateEvents.add(event);
                        }
                        Collections.sort(templateEvents, (e1, e2) -> {
                            if (e1.getTime() == null || e2.getTime() == null) return 0;
                            return e1.getTime().compareTo(e2.getTime());
                        });
                        templatesAdapter.notifyDataSetChanged();
                    }
                });
    }

    private void loadEventsForDate(Calendar date) {
        String dateString = dbDateFormat.format(date.getTime());
        String currentUserId = auth.getCurrentUser().getUid();

        // 1. МГНОВЕННАЯ ОЧИСТКА: Убираем старые данные сразу при клике.
        // Это убирает ощущение "зависания" интерфейса.
        dailyEvents.clear();
        if (scheduleAdapter != null) {
            scheduleAdapter.updateEvents(new ArrayList<>());
        }

        db.collection("event_family")
                .whereEqualTo("groupId", groupId)
                .whereEqualTo("date", dateString)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        List<Event> rawEvents = new ArrayList<>();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Event event = document.toObject(Event.class);
                            String docId = document.getId();
                            event.setEventId(docId);
                            event.setId(docId);
                            // Инициализируем пустой список, чтобы избежать null
                            event.setImageUrls(new ArrayList<>());
                            rawEvents.add(event);
                        }

                        if (rawEvents.isEmpty()) {
                            // Если пусто, просто обновляем адаптер (он уже пуст, но на всякий случай)
                            scheduleAdapter.updateEvents(new ArrayList<>());
                            return;
                        }

                        // Сортировка по времени
                        Collections.sort(rawEvents, (e1, e2) -> {
                            if (e1.getTime() == null) return 0;
                            return e1.getTime().compareTo(e2.getTime());
                        });

                        // 2. БЫСТРЫЙ ПОКАЗ: Показываем список СРАЗУ с текстом, не ожидая картинок
                        dailyEvents.addAll(rawEvents);
                        scheduleAdapter.updateEvents(dailyEvents);
                        rvSchedule.scheduleLayoutAnimation(); // Запускаем "волну"

                        // 3. ФОНОВАЯ ЗАГРУЗКА КАРТИНОК: Подгружаем фото уже после того, как список появился
                        for (int i = 0; i < dailyEvents.size(); i++) {
                            Event event = dailyEvents.get(i);
                            int position = i; // Сохраняем позицию для обновления

                            db.collection("event_family").document(event.getEventId())
                                    .collection("private_photos")
                                    .whereEqualTo("userId", currentUserId)
                                    .get()
                                    .addOnSuccessListener(snap -> {
                                        if (snap != null && !snap.isEmpty()) {
                                            List<String> myUrls = new ArrayList<>();
                                            for (DocumentSnapshot doc : snap.getDocuments()) {
                                                myUrls.add(doc.getString("url"));
                                            }
                                            // Обновляем данные в памяти
                                            event.setImageUrls(myUrls);

                                            // Обновляем ТОЛЬКО этот элемент в списке.
                                            // Это не сбивает общую анимацию, фото просто "появится".
                                            if (scheduleAdapter != null) {
                                                scheduleAdapter.notifyItemChanged(position);
                                            }
                                        }
                                    });
                        }
                    }
                });
    }// Методы интерфейса EventAdapter.OnEventInteractionListener

    @Override
    public void onEventDeleted() {
        markScheduleAsChanged();
        loadEventsForDate(selectedDate);
    }

    @Override
    public void onEventUpdated() {
        markScheduleAsChanged();
        loadEventsForDate(selectedDate);
    }

    @Override
    public void showEditEventDialog(Event event) {
        // Редактирование в календаре отключено, поэтому метод пустой
    }


    @Override
    public void onAddPhotoClicked(Event event) {
        if (event.getImageUrls() != null && event.getImageUrls().size() >= 5) {
            Toast.makeText(this, "Можно добавить не более 5 фотографий", Toast.LENGTH_SHORT).show();
            return;
        }
        // Надежное получение ID
        selectedEventIdForPhoto = event.getEventId();
        if (selectedEventIdForPhoto == null) selectedEventIdForPhoto = event.getId();

        if (selectedEventIdForPhoto == null) {
            Toast.makeText(this, "Ошибка: ID события не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent pickPhoto = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        pickImageLauncher.launch(pickPhoto);
    }
    @Override
    public void onPhotoClicked(String imageUrl) {
        FullScreenImageFragment.newInstance(imageUrl)
                .show(getSupportFragmentManager(), "full_screen_image");
    }

    // Загрузка фото (адаптированная для Activity)
    private void uploadImageToStorage(String eventId, Uri imageUri) {
        if (eventId == null || imageUri == null) return;
        if (auth.getCurrentUser() == null) return;

        final String activeUserId = auth.getCurrentUser().getUid();

        // 1. Оптимистичное обновление
        updateLocalAdapterWithImage(eventId, imageUri.toString());
        Toast.makeText(this, "Загрузка фото...", Toast.LENGTH_SHORT).show();

        // 2. Фоновая загрузка
        new Thread(() -> {
            try {
                // Сжимаем
                byte[] compressedData = com.example.calendarfamely.util.ImageUtils.getCompressedImageBytes(this, imageUri);

                runOnUiThread(() -> {
                    String imageBase64 = "data:image/jpeg;base64," + android.util.Base64.encodeToString(compressedData, android.util.Base64.NO_WRAP);
                    savePrivatePhotoLink(eventId, imageBase64, activeUserId);
                    swapLocalUriToRemoteUrl(eventId, imageUri.toString(), imageBase64);
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Ошибка обработки", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void savePrivatePhotoLink(String eventId, String imageUrl, String userId) {
        Map<String, Object> photoData = new HashMap<>();
        photoData.put("url", imageUrl);
        photoData.put("userId", userId);
        photoData.put("timestamp", FieldValue.serverTimestamp());

        db.collection("event_family").document(eventId)
                .collection("private_photos")
                .add(photoData)
                .addOnSuccessListener(doc -> Toast.makeText(this, "Фото сохранено!", Toast.LENGTH_SHORT).show());
    }

    private void updateLocalAdapterWithImage(String eventId, String imageUriString) {
        if (dailyEvents == null || scheduleAdapter == null) return;

        for (int i = 0; i < dailyEvents.size(); i++) {
            Event e = dailyEvents.get(i);
            // Используем getEventId()
            String currentId = e.getEventId() != null ? e.getEventId() : e.getId();

            if (currentId != null && currentId.equals(eventId)) {
                if (e.getImageUrls() == null) e.setImageUrls(new ArrayList<>());
                e.getImageUrls().add(0, imageUriString);
                // Важно: уведомляем адаптер об изменении конкретного элемента
                scheduleAdapter.notifyItemChanged(i);
                break;
            }
        }
    }

    private void swapLocalUriToRemoteUrl(String eventId, String localUri, String remoteUrl) {
        if (dailyEvents == null) return;
        for (Event e : dailyEvents) {
            String currentId = e.getEventId() != null ? e.getEventId() : e.getId();

            if (currentId != null && currentId.equals(eventId) && e.getImageUrls() != null) {
                int index = e.getImageUrls().indexOf(localUri);
                if (index != -1) {
                    e.getImageUrls().set(index, remoteUrl);
                    // Здесь notify не нужен, так как картинка визуально та же
                }
                break;
            }
        }
    }
    private void removeLocalImageFromAdapter(String eventId, String localUri) {
        if (dailyEvents == null || scheduleAdapter == null) return;
        for (int i = 0; i < dailyEvents.size(); i++) {
            Event e = dailyEvents.get(i);
            String currentId = e.getEventId() != null ? e.getEventId() : e.getId();

            if (currentId != null && currentId.equals(eventId) && e.getImageUrls() != null) {
                if (e.getImageUrls().remove(localUri)) {
                    scheduleAdapter.notifyItemChanged(i);
                }
                break;
            }
        }
    }
    private void deleteTemplate(Event template) {
        new AlertDialog.Builder(this)
                .setTitle("Удалить шаблон?")
                .setMessage("Это не удалит уже назначенные события.")
                .setPositiveButton("Удалить", (dialog, which) -> {
                    db.collection("event_family").document(template.getEventId()).delete()
                            .addOnSuccessListener(v -> {
                                loadTemplates();
                                if (selectedTemplate != null && selectedTemplate.getEventId().equals(template.getEventId())) {
                                    selectedTemplate = null;
                                    templatesAdapter.clearSelection();
                                }
                            });
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    // Этот метод нужен для GroupScheduleAdapter, но мы используем EventAdapter.
    // Если нужно удаление в режиме администратора, оно должно быть реализовано через отдельный механизм или в EventAdapter.
    // Сейчас в EventAdapter кнопка удаления (красная корзина) отключена для типа SCHEDULE.
    // Если вы хотите вернуть удаление:
    // 1. Добавьте кнопку удаления в item_group_schedule_card.xml
    // 2. Обработайте её нажатие в EventAdapter -> onEventDeleted() -> вызов deleteEvent(event) здесь.
    private void deleteEvent(Event event) {
        new AlertDialog.Builder(this)
                .setTitle("Удалить событие?")
                .setMessage("Вы уверены, что хотите удалить '" + event.getName() + "'?")
                .setPositiveButton("Да", (dialog, which) -> {
                    String idToDelete = event.getEventId() != null ? event.getEventId() : event.getId();
                    if (idToDelete != null) {
                        db.collection("event_family").document(idToDelete).delete()
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(this, "Удалено", Toast.LENGTH_SHORT).show();
                                    dailyEvents.remove(event);
                                    scheduleAdapter.updateEvents(dailyEvents);
                                    markScheduleAsChanged();
                                    loadEventsForDate(selectedDate); // Перезагрузка для уверенности
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(this, "Ошибка удаления: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    }
                })
                .setNegativeButton("Нет", null)
                .show();
    }
}