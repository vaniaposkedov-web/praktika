package com.example.calendarfamely;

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

import com.example.calendarfamely.events.ui.view.ProductionCalendarView;
import com.example.calendarfamely.util.CalendarParser;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ProductionCalendarFragment extends Fragment {

    private ProductionCalendarView productionCalendarView;
    private FirebaseFirestore db;
    private String userId;
    private String currentSelectedDate;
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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_production_calendar, container, false);
        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // ДОБАВИТЬ ЭТУ СТРОКУ
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        initViews(view);
        setupListeners();
        loadCalendarData();

        return view;
    }

    private void initViews(View view) {
        View headerView = view.findViewById(R.id.calendar_header);
        ImageView btnBack = headerView.findViewById(R.id.btn_back_icon);
        TextView tvTitle = headerView.findViewById(R.id.tv_header_title);
        productionCalendarView = view.findViewById(R.id.production_calendar_view);

        overlayBackground = view.findViewById(R.id.overlay_background);
        notePanel = view.findViewById(R.id.note_panel);
        tvNotePanelDate = view.findViewById(R.id.tv_note_panel_date);
        rgNoteType = view.findViewById(R.id.rg_note_type);
        btnSaveNote = view.findViewById(R.id.btn_save_note);
        btnDeleteNote = view.findViewById(R.id.btn_delete_note);
        btnCloseNotePanel = view.findViewById(R.id.btn_close_note_panel);

        tvTitle.setText("Производственный календарь");
        btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());
    }

    private void setupListeners() {
        productionCalendarView.setOnDateSelectedListener(this::handleDateSelection);
        btnCloseNotePanel.setOnClickListener(v -> hideNotePanel());
        overlayBackground.setOnClickListener(v -> hideNotePanel());
        btnSaveNote.setOnClickListener(v -> saveNote());
        btnDeleteNote.setOnClickListener(v -> deleteNote());
    }

    private void handleDateSelection(String date) {
        currentSelectedDate = date;

        if (finalCalendarData.containsKey(date)) {
            Map<String, String> note = finalCalendarData.get(date);
            String type = note.get("type");

            if (type != null) {

            }
            btnDeleteNote.setVisibility(View.VISIBLE);
        } else {
            rgNoteType.clearCheck();
            btnDeleteNote.setVisibility(View.GONE);
        }

        try {
            LocalDate localDate = LocalDate.parse(date);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("ru"));
            tvNotePanelDate.setText(localDate.format(formatter));
        } catch (Exception e) {
            tvNotePanelDate.setText(date);
        }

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





        Map<String, Object> noteData = new HashMap<>();
        noteData.put("name", noteName);
        noteData.put("type", type);
        noteData.put("deleted", FieldValue.delete());

        db.collection("users_family").document(userId)
                .collection("production_notes").document(currentSelectedDate)
                .set(noteData, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Сохранено!", Toast.LENGTH_SHORT).show();
                    hideNotePanel();
                    loadCalendarData();
                    sharedViewModel.calendarSettingsChanged.setValue(true); // Уведомляем EventFragment
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Ошибка сохранения", Toast.LENGTH_SHORT).show());
    }

    private void deleteNote() {
        Map<String, Object> deleteMarker = new HashMap<>();
        deleteMarker.put("deleted", true);

        db.collection("users_family").document(userId)
                .collection("production_notes").document(currentSelectedDate)
                .set(deleteMarker)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Удалено!", Toast.LENGTH_SHORT).show();
                    hideNotePanel();
                    loadCalendarData();
                    sharedViewModel.calendarSettingsChanged.setValue(true); // Уведомляем EventFragment
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Ошибка удаления", Toast.LENGTH_SHORT).show());
    }

    private void loadCalendarData() {
        if (getContext() == null || userId == null) return;

        Map<String, String> baseCalendar = CalendarParser.getDateTypesFromAsset(getContext(), "production_calendar_2025.json");

        finalCalendarData.clear();
        for (Map.Entry<String, String> entry : baseCalendar.entrySet()) {
            Map<String, String> details = new HashMap<>();
            details.put("name", entry.getValue());
            details.put("type", "production_" + entry.getValue());
            finalCalendarData.put(entry.getKey(), details);
        }

        db.collection("users_family").document(userId).collection("production_notes").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String date = doc.getId();
                        if (Boolean.TRUE.equals(doc.getBoolean("deleted"))) {
                            finalCalendarData.remove(date);
                        } else {
                            Map<String, String> userNote = new HashMap<>();
                            userNote.put("name", doc.getString("name"));
                            userNote.put("type", "production_" + doc.getString("type"));
                            finalCalendarData.put(date, userNote);
                        }
                    }

                    Map<String, Set<String>> displayData = new HashMap<>();
                    for (Map.Entry<String, Map<String, String>> entry : finalCalendarData.entrySet()) {
                        String date = entry.getKey();
                        String type = entry.getValue().get("type");
                        displayData.computeIfAbsent(date, k -> new HashSet<>()).add(type);
                    }

                    if (productionCalendarView != null) {
                        productionCalendarView.setEventDateTypes(displayData);
                    }
                })
                .addOnFailureListener(e -> {
                    if (productionCalendarView != null) {
                        Map<String, Set<String>> displayData = new HashMap<>();
                        for (Map.Entry<String, Map<String, String>> entry : finalCalendarData.entrySet()) {
                            String date = entry.getKey();
                            String type = entry.getValue().get("type");
                            displayData.computeIfAbsent(date, k -> new HashSet<>()).add(type);
                        }
                        productionCalendarView.setEventDateTypes(displayData);
                    }
                });
    }
}