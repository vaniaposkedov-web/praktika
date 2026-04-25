package com.example.calendarfamely.Daily.ui.fragments;

import android.app.TimePickerDialog;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
// ИЗМЕНЕНО: Используем NestedScrollView
import androidx.core.widget.NestedScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Rect;
import android.view.ViewTreeObserver;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.widget.ProgressBar;

import com.example.calendarfamely.TemplateLibraryFragment;
import com.example.calendarfamely.Daily.ui.fragments.templates.BaseTemplateFragment;
import com.example.calendarfamely.Daily.ui.fragments.templates.TemplateChildrenFragment;
import com.example.calendarfamely.Daily.ui.fragments.templates.TemplateCustomFragment;
import com.example.calendarfamely.Daily.ui.fragments.templates.TemplateHomeFragment;
import com.example.calendarfamely.Daily.ui.fragments.templates.TemplateSelfCareFragment;
import com.example.calendarfamely.Daily.ui.fragments.templates.TemplateWorkFragment;
import com.example.calendarfamely.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SettingsFragment extends Fragment {

    private TextInputEditText etNewTitle, etNewTaskTime;
    private MaterialButton btnSubmitAdd;
    private RecyclerView recyclerCustomTasksNormal;
    private CustomTaskAdapter customTaskAdapter;
    private final ArrayList<CustomTask> customTasks = new ArrayList<>();

    private LinearLayout customTasksContainer;
    private MaterialButton btnContinueSetup;

    private LinearLayout templatesContainer;
    private View draftCardView = null;
    private com.google.android.material.card.MaterialCardView addFormLayout;
    private ViewTreeObserver.OnGlobalLayoutListener keyboardListener;
    private View rootView;
    private boolean isKeyboardOpen = false;
    private int keyboardHeight = 0;
    private ProgressBar loadingProgressBar;

    // ИЗМЕНЕНО: Тип переменной теперь NestedScrollView
    private NestedScrollView contentScrollView;

    private com.google.android.material.timepicker.MaterialTimePicker timePickerInstance = null;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        rootView = view;

        loadingProgressBar = view.findViewById(R.id.settings_loading_progressbar);
        contentScrollView = view.findViewById(R.id.settings_scroll_view); // Найдет NestedScrollView по ID

        etNewTitle = contentScrollView.findViewById(R.id.et_new_title);
        etNewTaskTime = contentScrollView.findViewById(R.id.et_new_task_time);
        btnSubmitAdd = contentScrollView.findViewById(R.id.btn_submit_add);
        recyclerCustomTasksNormal = contentScrollView.findViewById(R.id.recycler_custom_tasks_normal);
        templatesContainer = contentScrollView.findViewById(R.id.templates_container);
        customTasksContainer = contentScrollView.findViewById(R.id.custom_tasks_container);
        btnContinueSetup = contentScrollView.findViewById(R.id.btn_continue_setup);
        addFormLayout = contentScrollView.findViewById(R.id.add_form_layout);

        setupNavigationListeners(contentScrollView);

        loadDraft();

        return view;
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupCustomTaskForm();
        setupKeyboardListener();
    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onStart() {
        super.onStart();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (timePickerInstance != null && timePickerInstance.isVisible()) {
            timePickerInstance.dismissAllowingStateLoss();
            timePickerInstance = null;
        }
        if (!customTasks.isEmpty()) {
            saveDraft();
        }
    }

    private DocumentReference getDraftDocRef() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return null;
        return FirebaseFirestore.getInstance().collection("template_drafts").document(user.getUid());
    }

    private void setupKeyboardListener() {
        keyboardListener = () -> {
            if (rootView == null) return;

            Rect r = new Rect();
            rootView.getWindowVisibleDisplayFrame(r);
            int screenHeight = rootView.getRootView().getHeight();
            int keypadHeight = screenHeight - r.bottom;

            if (keypadHeight > screenHeight * 0.15) {
                // Клавиатура ОТКРЫТА
                if (!isKeyboardOpen) {
                    isKeyboardOpen = true;
                    keyboardHeight = keypadHeight;

                    // Если фокус сейчас на поле ввода названия, центрируем форму
                    if (etNewTitle != null && etNewTitle.hasFocus()) {
                        scrollToShowView(addFormLayout);
                    }
                }
            } else {
                // Клавиатура ЗАКРЫТА
                if (isKeyboardOpen) {
                    isKeyboardOpen = false;
                    keyboardHeight = 0;
                }
            }
        };
        rootView.getViewTreeObserver().addOnGlobalLayoutListener(keyboardListener);
    }

    /**
     * Умный скролл к элементу (add_form_layout).
     * Центрирует элемент в доступной области над клавиатурой.
     */
    public void scrollToShowView(View targetView) {
        if (contentScrollView == null) return;

        // Если view не передан, скроллим к форме добавления
        final View viewToScroll = (targetView != null) ? targetView : addFormLayout;
        if (viewToScroll == null) return;

        contentScrollView.post(() -> {
            try {
                // 1. Координаты ScrollView
                int[] scrollScreenLoc = new int[2];
                contentScrollView.getLocationOnScreen(scrollScreenLoc);

                // 2. Координаты элемента (карточки добавления)
                int[] targetScreenLoc = new int[2];
                viewToScroll.getLocationOnScreen(targetScreenLoc);

                // 3. Абсолютная позиция ВЕРХА элемента внутри контента
                int relativeTopY = targetScreenLoc[1] - scrollScreenLoc[1] + contentScrollView.getScrollY();

                // 4. Высота видимой области (Экран минус клавиатура)
                int viewportHeight = contentScrollView.getHeight();
                if (isKeyboardOpen) {
                    viewportHeight -= keyboardHeight;
                }

                // --- ЛОГИКА ЦЕНТРИРОВАНИЯ ---
                int viewHeight = viewToScroll.getHeight();

                // Вычисляем отступ сверху: (Свободное место - Высота блока) / 2
                int availableSpace = viewportHeight - viewHeight;
                int topPadding = availableSpace / 2;

                // Ограничиваем минимальный отступ
                int minPadding = (int) (20 * getResources().getDisplayMetrics().density);
                if (topPadding < minPadding) {
                    topPadding = minPadding;
                }

                // Целевая позиция скролла
                int targetScrollY = relativeTopY - topPadding;

                // 5. Скроллим
                contentScrollView.smoothScrollTo(0, Math.max(0, targetScrollY));

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void scrollToShowForm() {
        scrollToShowView(addFormLayout);
    }

    private void saveDraft() {
        DocumentReference draftRef = getDraftDocRef();
        if (draftRef == null) return;

        List<Map<String, String>> serializableTasks = new ArrayList<>();
        for (CustomTask task : customTasks) {
            serializableTasks.add(task.toMap());
        }

        Map<String, Object> draftData = new HashMap<>();
        draftData.put("tasks", serializableTasks);

        draftRef.set(draftData).addOnFailureListener(e ->
                Log.e("SettingsFragment", "Error saving draft", e)
        );
    }

    private void loadDraft() {
        DocumentReference draftRef = getDraftDocRef();
        if (draftRef == null) {
            showContent();
            return;
        }

        draftRef.get().addOnCompleteListener(task -> {
            if (isAdded()) {
                if (task.isSuccessful()) {
                    DocumentSnapshot document = task.getResult();
                    if (document != null && document.exists()) {
                        List<Map<String, Object>> taskMaps = (List<Map<String, Object>>) document.get("tasks");

                        if (taskMaps != null && !taskMaps.isEmpty()) {
                            showDraftCard();
                            customTasks.clear();
                            for(Map<String, Object> map : taskMaps) {
                                Map<String, String> stringMap = new HashMap<>();
                                for (Map.Entry<String, Object> entry : map.entrySet()) {
                                    if (entry.getValue() instanceof String) {
                                        stringMap.put(entry.getKey(), (String) entry.getValue());
                                    }
                                }
                                customTasks.add(CustomTask.fromMap(stringMap));
                            }
                            customTasks.sort(Comparator.comparing(t -> t.time));
                            customTaskAdapter.notifyDataSetChanged();
                            updateCustomTaskVisibility();
                        } else {
                            hideDraftCard();
                        }
                    } else {
                        hideDraftCard();
                    }
                } else {
                    Log.e("SettingsFragment", "Failed to load draft.", task.getException());
                }
            }
            showContent();
        });
    }

    private void clearDraft(boolean showToast) {
        DocumentReference draftRef = getDraftDocRef();
        if (draftRef != null) {
            draftRef.delete();
        }
        customTasks.clear();
        if (customTaskAdapter != null) {
            customTaskAdapter.notifyDataSetChanged();
        }
        updateCustomTaskVisibility();
        hideDraftCard();

        if (showToast && getContext() != null) {
            Toast.makeText(getContext(), "Черновик удален", Toast.LENGTH_SHORT).show();
        }
    }

    private void showDraftCard() {
        if (draftCardView == null && getContext() != null && templatesContainer != null) {
            LayoutInflater inflater = LayoutInflater.from(getContext());
            draftCardView = inflater.inflate(R.layout.card_template_draft, templatesContainer, false);

            draftCardView.setOnClickListener(v -> navigateToDraftEditor());

            ImageButton deleteButton = draftCardView.findViewById(R.id.btn_delete_draft);
            deleteButton.setOnClickListener(v -> {
                v.cancelPendingInputEvents();
                clearDraft(true);
            });

            templatesContainer.addView(draftCardView, 0);
        }
    }

    private void hideDraftCard() {
        if (draftCardView != null) {
            templatesContainer.removeView(draftCardView);
            draftCardView = null;
        }
    }

    private void showContent() {
        if (loadingProgressBar == null || contentScrollView == null) return;

        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                loadingProgressBar.setVisibility(View.GONE);
                contentScrollView.setAlpha(0f);
                contentScrollView.setVisibility(View.VISIBLE);
                contentScrollView.animate().alpha(1f).setDuration(300).start();
            });
        }
    }

    private void setupNavigationListeners(View view) {
        view.findViewById(R.id.iv_back).setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());
        view.findViewById(R.id.card_template_children).setOnClickListener(v -> openTemplate("children"));
        view.findViewById(R.id.card_template_home).setOnClickListener(v -> openTemplate("home"));
        view.findViewById(R.id.card_template_work).setOnClickListener(v -> openTemplate("work"));
        view.findViewById(R.id.card_template_self_care).setOnClickListener(v -> openTemplate("self_care"));
        view.findViewById(R.id.card_template_library).setOnClickListener(v -> openTemplateLibrary());
    }

    private void setupCustomTaskForm() {
        if (contentScrollView == null) return;

        recyclerCustomTasksNormal.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerCustomTasksNormal.setItemAnimator(new DefaultItemAnimator());

        // Отключаем вложенную прокрутку
        recyclerCustomTasksNormal.setNestedScrollingEnabled(false);

        customTaskAdapter = new CustomTaskAdapter(customTasks, () -> {
            updateCustomTaskVisibility();
            if (customTasks.isEmpty()) {
                clearDraft(false);
            }
        });
        recyclerCustomTasksNormal.setAdapter(customTaskAdapter);

        etNewTaskTime.setOnClickListener(v -> {
            if (getActivity() != null) {
                InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(etNewTitle.getWindowToken(), 0);
                }
            }
            etNewTitle.clearFocus();
            showTimePickerDialog(etNewTaskTime);
        });

        btnSubmitAdd.setOnClickListener(v -> addTask());
        btnContinueSetup.setOnClickListener(v -> navigateToDraftEditor());

        etNewTitle.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT) {
                InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                }
                v.clearFocus();
                return true;
            }
            return false;
        });

        etNewTitle.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && isKeyboardOpen) {
                scrollToShowView(addFormLayout);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (rootView != null && keyboardListener != null) {
            rootView.getViewTreeObserver().removeOnGlobalLayoutListener(keyboardListener);
        }
        rootView = null;
        draftCardView = null;
        contentScrollView = null;
        loadingProgressBar = null;
    }

    private void navigateToDraftEditor() {
        saveDraft();

        BaseTemplateFragment templateFragment = new TemplateCustomFragment();
        Bundle args = new Bundle();
        args.putBoolean("is_draft", true);
        templateFragment.setArguments(args);

        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, templateFragment)
                .addToBackStack(null)
                .commit();
    }

    private void showTimePickerDialog(TextInputEditText timeEditText) {
        if (getContext() == null) return;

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

        this.timePickerInstance = timePicker;
        timePicker.addOnDismissListener(dialog -> this.timePickerInstance = null);

        timePicker.addOnPositiveButtonClickListener(dialog -> {
            int hour = timePicker.getHour();
            int minute = timePicker.getMinute();
            timeEditText.setText(String.format(Locale.getDefault(), "%02d:%02d", hour, minute));
        });

        timePicker.show(getChildFragmentManager(), "time_picker");
    }

    private void addTask() {
        String title = etNewTitle.getText().toString().trim();
        String timeStr = etNewTaskTime.getText().toString().trim();

        if (title.isEmpty() || timeStr.isEmpty()) {
            Toast.makeText(getContext(), "Все поля должны быть заполнены", Toast.LENGTH_SHORT).show();
            return;
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
        try {
            LocalTime time = LocalTime.parse(timeStr, formatter);
            customTasks.add(new CustomTask(title, time));
            customTasks.sort(Comparator.comparing(task -> task.time));
            customTaskAdapter.notifyDataSetChanged();
        } catch (Exception e) {
            Toast.makeText(getContext(), "Неверный формат времени", Toast.LENGTH_SHORT).show();
            return;
        }

        etNewTitle.setText("");
        etNewTaskTime.setText("");
        etNewTitle.clearFocus();

        updateCustomTaskVisibility();
    }

    private void updateCustomTaskVisibility() {
        if (customTasksContainer != null) {
            customTasksContainer.setVisibility(customTasks.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    private void openTemplate(String category) {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        db.collection("templates")
                .whereEqualTo("user_id", userId)
                .whereEqualTo("category", category)
                .get()
                .addOnCompleteListener(task -> {
                    if (isAdded() && task.isSuccessful()) {
                        String tempId;
                        if (!task.getResult().isEmpty()) {
                            tempId = task.getResult().getDocuments().get(0).getId();
                        } else {
                            Map<String, Object> tempData = new HashMap<>();
                            tempData.put("user_id", userId);
                            tempData.put("category", category);
                            tempData.put("name", "Шаблон для " + category);
                            tempData.put("tasks", new ArrayList<>());
                            DocumentReference newRef = db.collection("templates").document();
                            newRef.set(tempData);
                            tempId = newRef.getId();
                        }

                        BaseTemplateFragment templateFragment;
                        switch (category) {
                            case "home":
                                templateFragment = new TemplateHomeFragment();
                                break;
                            case "work":
                                templateFragment = new TemplateWorkFragment();
                                break;
                            case "self_care":
                                templateFragment = new TemplateSelfCareFragment();
                                break;
                            case "children":
                            default:
                                templateFragment = new TemplateChildrenFragment();
                                break;
                        }

                        Bundle args = new Bundle();
                        args.putString("template_id", tempId);
                        args.putString("category", category);
                        templateFragment.setArguments(args);

                        getParentFragmentManager().beginTransaction()
                                .replace(R.id.fragment_container, templateFragment)
                                .addToBackStack(null)
                                .commit();

                    } else if (isAdded()){
                        Log.e("SettingsFragment", "Error opening template", task.getException());
                    }
                });
    }

    private void openTemplateLibrary() {
        TemplateLibraryFragment templateLibraryFragment = new TemplateLibraryFragment();
        FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
        transaction.replace(R.id.fragment_container, templateLibraryFragment);
        transaction.addToBackStack(null);
        transaction.commit();
    }

    private static class CustomTask {
        final String title;
        final LocalTime time;

        CustomTask(String title, LocalTime time) {
            this.title = title;
            this.time = time;
        }

        public String getFormattedTimeForDisplay() {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
            return time.format(formatter);
        }

        public Map<String, String> toMap() {
            Map<String, String> map = new HashMap<>();
            map.put("title", title);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
            map.put("time", time.format(formatter));
            return map;
        }

        public static CustomTask fromMap(Map<String, String> map) {
            String title = map.get("title");
            String timeStr = map.get("time");

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
            LocalTime time;

            if (timeStr != null && !timeStr.isEmpty()) {
                time = LocalTime.parse(timeStr, formatter);
            } else {
                time = LocalTime.MIDNIGHT;
            }

            return new CustomTask(title, time);
        }
    }

    private static class CustomTaskAdapter extends RecyclerView.Adapter<CustomTaskAdapter.TaskViewHolder> {
        private final List<CustomTask> taskList;
        private final OnTaskDeletedListener listener;

        interface OnTaskDeletedListener {
            void onTaskDeleted();
        }

        CustomTaskAdapter(List<CustomTask> taskList, OnTaskDeletedListener listener) {
            this.taskList = taskList;
            this.listener = listener;
        }

        @NonNull
        @Override
        public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_custom_task, parent, false);
            return new TaskViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
            CustomTask task = taskList.get(position);
            holder.tvTaskTitle.setText(task.title);
            holder.tvTaskTime.setText(task.getFormattedTimeForDisplay());
            holder.btnDeleteTask.setOnClickListener(v -> {
                int currentPosition = holder.getAdapterPosition();
                if (currentPosition != RecyclerView.NO_POSITION) {
                    taskList.remove(currentPosition);
                    notifyItemRemoved(currentPosition);
                    if (listener != null) listener.onTaskDeleted();
                }
            });
        }

        @Override
        public int getItemCount() {
            return taskList.size();
        }

        static class TaskViewHolder extends RecyclerView.ViewHolder {
            final TextView tvTaskTitle, tvTaskTime;
            final MaterialButton btnDeleteTask;

            TaskViewHolder(@NonNull View itemView) {
                super(itemView);
                tvTaskTitle = itemView.findViewById(R.id.tv_task_title);
                tvTaskTime = itemView.findViewById(R.id.tv_task_time);
                btnDeleteTask = itemView.findViewById(R.id.btn_delete_task);
            }
        }
    }
}