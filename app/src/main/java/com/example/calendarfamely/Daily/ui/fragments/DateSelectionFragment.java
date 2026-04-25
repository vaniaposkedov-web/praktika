package com.example.calendarfamely.Daily.ui.fragments;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.calendarfamely.Daily.ui.adapters.Task;
import com.example.calendarfamely.Daily.ui.views.SelectionCalendarView;
import com.example.calendarfamely.MainActivity;
import com.example.calendarfamely.MyApplication;
import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import android.content.Context;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;

public class DateSelectionFragment extends Fragment {

    private SelectionCalendarView selectionCalendarView;
    private ImageView btnBackIcon;
    private MaterialCardView btnWeekdays, btnWeekends, btnFullMonth, btnReset;
    private Button btnConfirm, btnCancel;
    private TextInputEditText etMonthsAhead;
    private String templateId;
    private boolean isFromDraft = false;

    private SharedViewModel sharedViewModel;


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_date_selection, container, false);

        selectionCalendarView = view.findViewById(R.id.selection_calendar_view);
        btnBackIcon = view.findViewById(R.id.btn_back_icon);
        btnWeekdays = view.findViewById(R.id.btn_weekdays);
        btnWeekends = view.findViewById(R.id.btn_weekends);
        btnFullMonth = view.findViewById(R.id.btn_full_month);
        btnReset = view.findViewById(R.id.btn_reset);
        btnConfirm = view.findViewById(R.id.btn_confirm);
        btnCancel = view.findViewById(R.id.btn_cancel);
        etMonthsAhead = view.findViewById(R.id.et_months_ahead);

        Bundle args = getArguments();
        if (args != null) {
            isFromDraft = args.getBoolean("is_from_draft", false);
            if (!isFromDraft) {
                templateId = args.getString("template_id");
            }
        }

        btnBackIcon.setOnClickListener(v -> showBackConfirmationDialog());
        btnWeekdays.setOnClickListener(v -> selectWeekdays());
        btnWeekends.setOnClickListener(v -> selectWeekends());
        btnFullMonth.setOnClickListener(v -> selectFullMonth());
        btnReset.setOnClickListener(v -> resetSelection());
        btnCancel.setOnClickListener(v -> getActivity().getSupportFragmentManager().popBackStack());

        btnConfirm.setOnClickListener(v -> {
            if (sharedViewModel != null) {
                sharedViewModel.isLoading.setValue(true);
            }
            confirmDates();
        });

        // --- ▼▼▼ НОВЫЙ КОД ▼▼▼ ---
        // Добавляем слушатель для кнопки "Enter" (Done)
        etMonthsAhead.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                // Скрываем клавиатуру
                if (getActivity() != null) {
                    InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                    }
                }
                v.clearFocus(); // Убираем фокус с поля ввода
                return true; // Сообщаем системе, что мы обработали событие
            }
            return false; // Оставляем стандартную обработку для других событий
        });
        // --- ▲▲▲ КОНЕЦ НОВОГО КОДА ▲▲▲

        return view;
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getActivity() != null) {
            MyApplication myApp = (MyApplication) getActivity().getApplication();
            sharedViewModel = myApp.sharedViewModel;
        }
    }

    private void showBackConfirmationDialog() {
        new AlertDialog.Builder(getContext())
                .setTitle("Подтверждение")
                .setMessage("При нажатии на кнопку, прогресс с настройкой даты ежедневника удалится. Продолжить?")
                .setPositiveButton("Да", (dialog, which) -> getActivity().getSupportFragmentManager().popBackStack())
                .setNegativeButton("Нет", null)
                .show();
    }

    private void clearDraft() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            FirebaseFirestore.getInstance().collection("template_drafts").document(user.getUid()).delete()
                    .addOnSuccessListener(aVoid -> Log.d("DateSelection", "Draft document successfully deleted!"))
                    .addOnFailureListener(e -> Log.w("DateSelection", "Error deleting draft document", e));
        }
    }

// DateSelectionFragment.java

    private void confirmDates() {
        Set<String> selectedDates = selectionCalendarView.getMultiSelectedDates();
        if (selectedDates.isEmpty()) {
            Toast.makeText(getContext(), "Пожалуйста, выберите хотя бы один день", Toast.LENGTH_SHORT).show();
            if (sharedViewModel != null) sharedViewModel.isLoading.setValue(false);
            return;
        }

        String monthsAheadStr = etMonthsAhead.getText().toString().trim();
        if (monthsAheadStr.isEmpty()) {
            Toast.makeText(getContext(), "Пожалуйста, введите количество месяцев", Toast.LENGTH_SHORT).show();
            if (sharedViewModel != null) sharedViewModel.isLoading.setValue(false);
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        Map<String, Object> plannerData = new HashMap<>();
        plannerData.put("user_id", userId);
        plannerData.put("name", "Новый ежедневник");

        // ВАЖНО: Если это черновик, мы НЕ добавляем template_id СЕЙЧАС.
        // Мы добавим его в generateInitialDateTasks ПОСЛЕ создания шаблона.
        if (!isFromDraft && templateId != null) {
            plannerData.put("template_id", db.document("templates/" + templateId));
        }

        plannerData.put("created_at", Calendar.getInstance().getTime());
        int monthsAhead = 0;
        try {
            monthsAhead = Integer.parseInt(monthsAheadStr);
        } catch (NumberFormatException e) {
            monthsAhead = 0;
        }
        plannerData.put("months_ahead", (long) monthsAhead);

        Set<Integer> baseWeekdays = new HashSet<>();
        Calendar currentCal = (Calendar) selectionCalendarView.getDisplayedDate().clone();
        int currentMonth = currentCal.get(Calendar.MONTH);
        int currentYear = currentCal.get(Calendar.YEAR);

        for (String date : selectedDates) {
            String[] parts = date.split("-");
            int y = Integer.parseInt(parts[0]);
            int m = Integer.parseInt(parts[1]) - 1;
            int d = Integer.parseInt(parts[2]);
            if (m == currentMonth && y == currentYear) {
                Calendar dayCal = Calendar.getInstance();
                dayCal.set(y, m, d);
                baseWeekdays.add(dayCal.get(Calendar.DAY_OF_WEEK));
            }
        }
        plannerData.put("base_weekdays", new ArrayList<>(baseWeekdays));

        final int finalMonthsAhead = monthsAhead;

        db.collection("daily_planners").add(plannerData)
                .addOnSuccessListener(plannerRef -> {
                    // Передаем ID нового ежедневника, чтобы привязать к нему шаблон
                    generateInitialDateTasks(plannerRef, baseWeekdays, finalMonthsAhead);
                })
                .addOnFailureListener(e -> {
                    Log.e("DateSelectionFragment", "Error creating planner", e);
                    if (sharedViewModel != null) sharedViewModel.isLoading.setValue(false);
                });
    }
// DateSelectionFragment.java

    private void generateInitialDateTasks(DocumentReference plannerRef, Set<Integer> baseWeekdays, int monthsAhead) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        if (isFromDraft) {
            // СЦЕНАРИЙ 1: Ежедневник из Черновика
            DocumentReference draftRef = getDraftDocRef();
            if (draftRef == null) {
                if (sharedViewModel != null) sharedViewModel.isLoading.setValue(false);
                return;
            }

            draftRef.get().addOnSuccessListener(draftDoc -> {
                if (!draftDoc.exists()) {
                    if (sharedViewModel != null) sharedViewModel.isLoading.setValue(false);
                    Toast.makeText(getContext(), "Черновик не найден", Toast.LENGTH_SHORT).show();
                    return;
                }

                // 1. Копируем задачи из черновика
                List<Map<String, String>> draftTasks = (List<Map<String, String>>) draftDoc.get("tasks");
                List<Map<String, Object>> baseTasks = new ArrayList<>();
                if (draftTasks != null) {
                    for (Map<String, String> draftTask : draftTasks) {
                        Map<String, Object> taskMap = new HashMap<>();
                        taskMap.put("title", draftTask.get("title"));
                        taskMap.put("time", draftTask.get("time"));
                        taskMap.put("completed", false);
                        baseTasks.add(taskMap);
                    }
                }

                // 2. Создаем НОВЫЙ ПОСТОЯННЫЙ шаблон в "templates"
                Map<String, Object> newTemplateData = new HashMap<>();
                newTemplateData.put("user_id", FirebaseAuth.getInstance().getCurrentUser().getUid());
                newTemplateData.put("category", "custom");
                newTemplateData.put("name", "Мой шаблон (создан " + Calendar.getInstance().getTime().toString() + ")");
                newTemplateData.put("tasks", baseTasks);

                db.collection("templates").add(newTemplateData)
                        .addOnSuccessListener(newTemplateRef -> {
                            // 3. "Привязываем" этот новый шаблон к нашему ежедневнику
                            plannerRef.update("template_id", newTemplateRef)
                                    .addOnSuccessListener(aVoid -> {
                                        // 4. Теперь, когда все связано, создаем задачи
                                        performBatchWrites(plannerRef.getId(), baseWeekdays, monthsAhead, baseTasks);
                                    });
                        });
            }).addOnFailureListener(e -> {
                if (sharedViewModel != null) sharedViewModel.isLoading.setValue(false);
            });

        } else {
            // СЦЕНАРИЙ 2: Ежедневник из Готового шаблона (старая логика)
            db.collection("daily_planners").document(plannerRef.getId()).get()
                    .addOnSuccessListener(plannerDoc -> {
                        DocumentReference templateRef = plannerDoc.getDocumentReference("template_id");
                        if (templateRef == null) {
                            if (sharedViewModel != null) sharedViewModel.isLoading.setValue(false);
                            return;
                        }
                        templateRef.get().addOnSuccessListener(templateDoc -> {
                            List<Map<String, Object>> baseTasks = (List<Map<String, Object>>) templateDoc.get("tasks");
                            performBatchWrites(plannerRef.getId(), baseWeekdays, monthsAhead, baseTasks);
                        });
                    });
        }
    }
    private DocumentReference getDraftDocRef() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return null;
        return FirebaseFirestore.getInstance().collection("template_drafts").document(user.getUid());
    }

    private void performBatchWrites(String plannerId, Set<Integer> baseWeekdays, int monthsAhead, List<Map<String, Object>> tasks) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        List<WriteBatch> batches = new ArrayList<>();
        WriteBatch batch = db.batch();
        int batchCount = 0;

        Calendar cal = Calendar.getInstance();
        int startYear = cal.get(Calendar.YEAR);
        int startMonth = cal.get(Calendar.MONTH);

        for (int monthOffset = 0; monthOffset < monthsAhead; monthOffset++) {
            cal.set(startYear, startMonth + monthOffset, 1);
            int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
            for (int day = 1; day <= daysInMonth; day++) {
                cal.set(Calendar.DAY_OF_MONTH, day);
                if (baseWeekdays.contains(cal.get(Calendar.DAY_OF_WEEK))) {
                    String date = String.format("%d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, day);
                    DocumentReference dateRef = db.collection("daily_tasks").document(plannerId + "_" + date);
                    Map<String, Object> dateData = new HashMap<>();
                    dateData.put("planner_id", db.document("daily_planners/" + plannerId));
                    dateData.put("date", date);
                    dateData.put("tasks", tasks != null ? tasks : new ArrayList<>());
                    batch.set(dateRef, dateData);
                    batchCount++;

                    if (batchCount >= 499) {
                        batches.add(batch);
                        batch = db.batch();
                        batchCount = 0;
                    }
                }
            }
        }
        if (batchCount > 0) {
            batches.add(batch);
        }
        commitBatchesSequentially(batches, 0);
    }

    private void commitBatchesSequentially(List<WriteBatch> batches, int index) {
        if (index >= batches.size()) {
            if (isFromDraft) {
                clearDraft(); // Удаляем черновик после успешного создания ежедневника
            }

            if (sharedViewModel != null) {
                sharedViewModel.forceRefreshDailyData();
            }

            Intent intent = new Intent(getActivity(), MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            intent.putExtra("open_daily_tab", true);
            startActivity(intent);
            if (getActivity() != null) {
                getActivity().finish();
            }
            return;
        }

        batches.get(index).commit().addOnSuccessListener(aVoid -> {
            commitBatchesSequentially(batches, index + 1);
        }).addOnFailureListener(e -> {
            Log.e("DateSelection", "Batch commit failed", e);
            if (sharedViewModel != null) sharedViewModel.isLoading.setValue(false);
        });
    }

    // ... (остальные методы selectWeekdays, selectWeekends и т.д. без изменений)


    // ... (остальные методы без изменений: selectWeekdays, selectWeekends и т.д.)
    private void selectWeekdays() {
        Set<String> selectedDates = selectionCalendarView.getMultiSelectedDates();
        Calendar cal = (Calendar) selectionCalendarView.getDisplayedDate().clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int day = 1; day <= daysInMonth; day++) {
            cal.set(Calendar.DAY_OF_MONTH, day);
            int dow = cal.get(Calendar.DAY_OF_WEEK);
            if (dow >= Calendar.MONDAY && dow <= Calendar.FRIDAY) {
                String date = selectionCalendarView.getFullDateForDay(day);
                selectedDates.add(date);
            }
        }
        selectionCalendarView.updateCalendar();
    }

    private void selectWeekends() {
        Set<String> selectedDates = selectionCalendarView.getMultiSelectedDates();
        Calendar cal = (Calendar) selectionCalendarView.getDisplayedDate().clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int day = 1; day <= daysInMonth; day++) {
            cal.set(Calendar.DAY_OF_MONTH, day);
            int dow = cal.get(Calendar.DAY_OF_WEEK);
            if (dow == Calendar.SUNDAY || dow == Calendar.SATURDAY) {
                String date = selectionCalendarView.getFullDateForDay(day);
                selectedDates.add(date);
            }
        }
        selectionCalendarView.updateCalendar();
    }

    private void selectFullMonth() {
        Set<String> selectedDates = selectionCalendarView.getMultiSelectedDates();
        Calendar cal = (Calendar) selectionCalendarView.getDisplayedDate().clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int day = 1; day <= daysInMonth; day++) {
            String date = selectionCalendarView.getFullDateForDay(day);
            selectedDates.add(date);
        }
        selectionCalendarView.updateCalendar();
    }

    private void resetSelection() {
        selectionCalendarView.getMultiSelectedDates().clear();
        selectionCalendarView.updateCalendar();
    }
}