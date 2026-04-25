package com.example.calendarfamely;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.calendarfamely.events.ui.view.CustomCalendarView;
import com.example.calendarfamely.util.CalendarParser;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;

import java.text.SimpleDateFormat;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class AcademicCalendarFragment extends Fragment {

    private CustomCalendarView academicCalendarView;
    private FirebaseFirestore db;
    private String userId;
    private String currentSelectedDate; // Формат "YYYY-MM-DD"

    private Calendar displayedDate; // Какой месяц показываем
    private Calendar selectedDate;  // Какой день выделен
    private TextView tvMonthHeader, tvYearHeader;
    private ImageView btnPrevMonth, btnNextMonth;

    private Map<String, Map<String, String>> finalCalendarData = new HashMap<>();

    // UI элементы
    private View overlayBackground;
    private CardView notePanel;
    private TextView tvNotePanelDate;
    private RadioGroup rgNoteType;
    private Button btnSaveNote;
    private Button btnDeleteNote;
    private ImageView btnCloseNotePanel;
    private SharedViewModel sharedViewModel;

    private int COLOR_GREEN;
    private int COLOR_RED; // (Оставим на всякий случай, если передумаешь)

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_academic_calendar, container, false);
        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        try {
            COLOR_GREEN = Color.parseColor("#34C924"); // Основной цвет
            COLOR_RED = Color.parseColor("#FF6B6B");   // Резервный цвет
        } catch (IllegalArgumentException e) {
            COLOR_GREEN = Color.GREEN;
            COLOR_RED = Color.RED;
        }

        displayedDate = Calendar.getInstance();
        selectedDate = Calendar.getInstance();

        initViews(view);
        setupListeners();
        loadCalendarData(); // Загрузит данные и обновит UI

        return view;
    }

    private void initViews(View view) {
        // Внешняя шапка
        View headerView = view.findViewById(R.id.calendar_header_container);
        ImageView btnBack = headerView.findViewById(R.id.btn_back_icon);
        TextView tvTitle = headerView.findViewById(R.id.tv_header_title);
        tvTitle.setText("Учебный календарь");
        btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        // Внутренняя шапка (управление календарем)
        tvMonthHeader = view.findViewById(R.id.tv_month_header);
        tvYearHeader = view.findViewById(R.id.tv_year_header);
        btnPrevMonth = view.findViewById(R.id.btn_prev_month);
        btnNextMonth = view.findViewById(R.id.btn_next_month);

        academicCalendarView = view.findViewById(R.id.academic_calendar_view);

        // Панель редактирования
        overlayBackground = view.findViewById(R.id.overlay_background);
        notePanel = view.findViewById(R.id.note_panel);
        tvNotePanelDate = view.findViewById(R.id.tv_note_panel_date);
        rgNoteType = view.findViewById(R.id.rg_note_type);
        btnSaveNote = view.findViewById(R.id.btn_save_note);
        btnDeleteNote = view.findViewById(R.id.btn_delete_note);
        btnCloseNotePanel = view.findViewById(R.id.btn_close_note_panel);
    }

    private void setupListeners() {
        academicCalendarView.setOnDateSelectedListener(this::handleDateSelection);

        btnPrevMonth.setOnClickListener(v -> {
            displayedDate.add(Calendar.MONTH, -1);
            updateHeader();
            academicCalendarView.setDate(displayedDate, selectedDate);
        });

        btnNextMonth.setOnClickListener(v -> {
            displayedDate.add(Calendar.MONTH, 1);
            updateHeader();
            academicCalendarView.setDate(displayedDate, selectedDate);
        });

        btnCloseNotePanel.setOnClickListener(v -> hideNotePanel());
        overlayBackground.setOnClickListener(v -> hideNotePanel());
        btnSaveNote.setOnClickListener(v -> saveNote());
        btnDeleteNote.setOnClickListener(v -> deleteNote());
    }

    private void handleDateSelection(Calendar date) {
        selectedDate = (Calendar) date.clone();
        academicCalendarView.setDate(displayedDate, selectedDate);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String dateKey = sdf.format(date.getTime());
        currentSelectedDate = dateKey;

        if (finalCalendarData.containsKey(dateKey)) {
            Map<String, String> note = finalCalendarData.get(dateKey);
            String type = note.get("type"); // "base_...", "user_holiday"

            if (type != null && type.startsWith("user_")) {
                if (type.contains("vacation")) rgNoteType.check(R.id.rb_vacation);
                else if (type.contains("holiday")) rgNoteType.check(R.id.rb_holiday);
                else rgNoteType.clearCheck();

                btnDeleteNote.setVisibility(View.VISIBLE);
            } else {
                rgNoteType.clearCheck();
                btnDeleteNote.setVisibility(View.GONE);
            }
        } else {
            rgNoteType.clearCheck();
            btnDeleteNote.setVisibility(View.GONE);
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("ru"));
        tvNotePanelDate.setText(date.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate().format(formatter));

        showNotePanel();
    }


    private void showNotePanel() {
        if (notePanel.getVisibility() == View.GONE) {
            Animation slideIn = AnimationUtils.loadAnimation(getContext(), R.anim.slide_in_from_left);
            overlayBackground.setAlpha(0f);
            overlayBackground.setVisibility(View.VISIBLE);
            overlayBackground.animate().alpha(0.6f).setDuration(300).start();
            notePanel.setVisibility(View.VISIBLE);
            notePanel.startAnimation(slideIn);
        }
    }

    private void hideNotePanel() {
        if (notePanel.getVisibility() == View.VISIBLE) {
            Animation slideOut = AnimationUtils.loadAnimation(getContext(), R.anim.slide_out_to_left);
            overlayBackground.animate().alpha(0f).setDuration(300).withEndAction(() -> {
                overlayBackground.setVisibility(View.GONE);
            }).start();
            notePanel.startAnimation(slideOut);
            notePanel.setVisibility(View.GONE);
        }
    }

    private void saveNote() {
        int selectedTypeId = rgNoteType.getCheckedRadioButtonId();
        if (selectedTypeId == -1) {
            Toast.makeText(getContext(), "Выберите тип дня", Toast.LENGTH_SHORT).show();
            return;
        }

        RadioButton selectedRadioButton = notePanel.findViewById(selectedTypeId);
        String noteName = selectedRadioButton.getText().toString();
        String type = "";

        if (selectedTypeId == R.id.rb_vacation) type = "vacation";
        else if (selectedTypeId == R.id.rb_holiday) type = "holiday";

        Map<String, Object> noteData = new HashMap<>();
        noteData.put("name", noteName);
        noteData.put("type", type);
        noteData.put("deleted", FieldValue.delete());

        db.collection("users_family").document(userId)
                .collection("academic_notes").document(currentSelectedDate)
                .set(noteData, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Сохранено!", Toast.LENGTH_SHORT).show();
                    hideNotePanel();
                    loadCalendarData();
                    sharedViewModel.calendarSettingsChanged.setValue(true);
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Ошибка сохранения", Toast.LENGTH_SHORT).show());
    }

    private void deleteNote() {
        Map<String, Object> deleteMarker = new HashMap<>();
        deleteMarker.put("deleted", true);
        deleteMarker.put("name", FieldValue.delete());
        deleteMarker.put("type", FieldValue.delete());


        db.collection("users_family").document(userId)
                .collection("academic_notes").document(currentSelectedDate)
                .set(deleteMarker, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Удалено!", Toast.LENGTH_SHORT).show();
                    hideNotePanel();
                    loadCalendarData();
                    sharedViewModel.calendarSettingsChanged.setValue(true);
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Ошибка удаления", Toast.LENGTH_SHORT).show());
    }

    private void loadCalendarData() {
        if (getContext() == null || userId == null) return;

        Map<String, String> baseCalendar = CalendarParser.getDateTypesFromAsset(getContext(), "academic_calendar_2025.json");

        finalCalendarData.clear();
        for(Map.Entry<String, String> entry : baseCalendar.entrySet()) {
            Map<String, String> details = new HashMap<>();
            details.put("name", entry.getValue());
            details.put("type", "base_" + entry.getValue());
            finalCalendarData.put(entry.getKey(), details);
        }

        db.collection("users_family").document(userId).collection("academic_notes").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String date = doc.getId();
                        if (Boolean.TRUE.equals(doc.getBoolean("deleted"))) {
                            if (baseCalendar.containsKey(date)) {
                                Map<String, String> details = new HashMap<>();
                                details.put("name", baseCalendar.get(date));
                                details.put("type", "base_" + baseCalendar.get(date));
                                finalCalendarData.put(date, details);
                            } else {
                                finalCalendarData.remove(date);
                            }
                        } else {
                            Map<String, String> userNote = new HashMap<>();
                            userNote.put("name", doc.getString("name"));
                            userNote.put("type", "user_" + doc.getString("type")); // e.g. "user_holiday"
                            finalCalendarData.put(date, userNote);
                        }
                    }
                    updateCalendarView();
                })
                .addOnFailureListener(e -> {
                    updateCalendarView();
                });
    }

    /**
     * Обновляет UI календаря (шапку и сами даты)
     */
    private void updateCalendarView() {
        if (academicCalendarView == null) return;

        updateHeader();

        Map<String, Set<CustomCalendarView.CalendarMarker>> displayData = new HashMap<>();
        for(Map.Entry<String, Map<String, String>> entry : finalCalendarData.entrySet()) {
            String date = entry.getKey();
            String type = entry.getValue().get("type"); // "base_work_day", "user_holiday"

            if (type == null) continue;

            int color;
            // ▼▼▼ ИЗМЕНЕНИЕ ЗДЕСЬ ▼▼▼
            if (type.startsWith("base_")) {
                color = COLOR_GREEN; // ВСЕ из JSON = зеленый
            } else if (type.startsWith("user_")) {
                color = COLOR_GREEN; // ВСЕ от пользователя = ТОЖЕ зеленый
            } else {
                continue; // Неизвестный тип
            }
            // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

            CustomCalendarView.CalendarMarker marker = new CustomCalendarView.CalendarMarker("date_color", color);
            displayData.computeIfAbsent(date, k -> new HashSet<>()).add(marker);
        }

        academicCalendarView.setDate(displayedDate, selectedDate);
        academicCalendarView.setEventDateTypes(displayData);
    }

    /**
     * Обновляет текст в шапке (tvMonthHeader, tvYearHeader)
     */
    private void updateHeader() {
        if (tvMonthHeader == null || tvYearHeader == null) return;

        SimpleDateFormat monthFormat = new SimpleDateFormat("LLLL", new Locale("ru"));
        String monthName = monthFormat.format(displayedDate.getTime());
        monthName = monthName.substring(0, 1).toUpperCase() + monthName.substring(1);

        tvMonthHeader.setText(monthName);
        tvYearHeader.setText(String.valueOf(displayedDate.get(Calendar.YEAR)));
    }
}