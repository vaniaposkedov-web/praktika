package com.example.calendarfamely.Daily.ui.fragments.templates;

// ▼▼▼ ДОБАВЛЕНЫ НОВЫЕ ИМПОРТЫ ▼▼▼
import android.content.Context;
import android.graphics.Rect;
import android.view.ViewTreeObserver;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

// ▲▲▲ КОНЕЦ НОВЫХ ИМПОРТОВ ▲▲▲

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.TimePickerDialog; // <-- Этот импорт можно удалить, но он не мешает
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable; // <-- Добавлен импорт
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;
import com.example.calendarfamely.Daily.ui.adapters.Task;
import com.example.calendarfamely.Daily.ui.fragments.DateSelectionFragment;
import com.example.calendarfamely.R;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale; // <-- Добавлен импорт
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Calendar; // <-- Добавлен импорт

public abstract class BaseTemplateFragment extends Fragment {

    private MaterialCardView addFormLayout;
    private RecyclerView recyclerTasksNormal;
    private NormalTaskAdapter normalTaskAdapter;
    private List<Task> taskList = new ArrayList<>();
    private boolean isDeleteMode = false;
    private TextInputEditText etNewTitle, etNewTaskTime; // (Уже было)
    private String templateId;
    protected String category;
    private boolean isDraftMode = false;
    // Добавьте это поле в начало класса
    private androidx.core.widget.NestedScrollView contentScrollView;

    // ▼▼▼ НОВЫЕ ПОЛЯ ДЛЯ ОБРАБОТКИ КЛАВИАТУРЫ ▼▼▼
    private ViewTreeObserver.OnGlobalLayoutListener keyboardListener;
    private View rootView; // Это будет наш ScrollView
    private boolean isKeyboardOpen = false;
    private int keyboardHeight = 0;

    private com.google.android.material.timepicker.MaterialTimePicker timePickerInstance = null;
    // ▲▲▲ КОНЕЦ НОВЫХ ПОЛЕЙ ▲▲▲

    protected abstract int getLayoutResId();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(getLayoutResId(), container, false);

        // ▼▼▼ ИНИЦИАЛИЗАЦИЯ ROOTVIEW ▼▼▼
        rootView = view; // Сохраняем ссылку на корневой ScrollView
        // ▲▲▲ КОНЕЦ ИНИЦИАЛИЗАЦИИ ▲▲▲

        Bundle args = getArguments();
        if (args != null) {
            isDraftMode = args.getBoolean("is_draft", false);
            category = args.getString("category", "custom");
            if (!isDraftMode) {
                templateId = args.getString("template_id");
            }
        } else {
            getParentFragmentManager().popBackStack();
            return view;
        }
        initializeViews(view);
        setupListeners(view);
        loadTasks();
        return view;
    }

    // ▼▼▼ НОВЫЙ МЕТОД (для клавиатуры) ▼▼▼
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupKeyboardListener();
    }

    // ▼▼▼ НОВЫЙ МЕТОД (для клавиатуры) ▼▼▼
    @Override
    public void onDestroyView() {
        super.onDestroyView();

        // ▼▼▼ НАЧАЛО ИСПРАВЛЕНИЯ: Принудительно закрываем TimePicker ▼▼▼
        // Принудительно закрываем TimePicker, если он еще открыт
        if (timePickerInstance != null && timePickerInstance.isVisible()) {
            timePickerInstance.dismissAllowingStateLoss();
            timePickerInstance = null;
        }
        // ▲▲▲ КОНЕЦ ИСПРАВЛЕНИЯ ▲▲▲

        // Удаляем слушатель, чтобы избежать утечки памяти
        if (rootView != null && keyboardListener != null) {
            rootView.getViewTreeObserver().removeOnGlobalLayoutListener(keyboardListener);
        }
        rootView = null;
    }

    private void setupKeyboardListener() {
        keyboardListener = () -> {
            if (rootView == null) return;

            Rect r = new Rect();
            rootView.getWindowVisibleDisplayFrame(r);
            int screenHeight = rootView.getRootView().getHeight();
            int keypadHeight = screenHeight - r.bottom;

            if (keypadHeight > screenHeight * 0.15) {
                // --- Клавиатура ОТКРЫЛАСЬ ---
                if (!isKeyboardOpen) {
                    isKeyboardOpen = true;
                    keyboardHeight = keypadHeight;

                    // Если фокус уже стоит на поле ввода названия -> центрируем
                    if (etNewTitle != null && etNewTitle.hasFocus()) {
                        scrollToShowForm();
                    }
                }
            } else {
                // --- Клавиатура ЗАКРЫЛАСЬ ---
                if (isKeyboardOpen) {
                    isKeyboardOpen = false;
                    keyboardHeight = 0;
                }
            }
        };
        rootView.getViewTreeObserver().addOnGlobalLayoutListener(keyboardListener);
    }

    /**
     * Умный скролл: Центрирует форму добавления в доступном месте над клавиатурой.
     */
    private void scrollToShowForm() {
        if (contentScrollView == null || addFormLayout == null) return;

        contentScrollView.post(() -> {
            try {
                // 1. Координаты Скролла
                int[] scrollLoc = new int[2];
                contentScrollView.getLocationOnScreen(scrollLoc);

                // 2. Координаты Формы
                int[] formLoc = new int[2];
                addFormLayout.getLocationOnScreen(formLoc);

                // 3. Позиция верха формы внутри контента
                // (formY - scrollY_on_screen + current_scroll)
                int relativeTopY = formLoc[1] - scrollLoc[1] + contentScrollView.getScrollY();

                // 4. Высота видимой области (Экран - Клавиатура)
                int viewportHeight = contentScrollView.getHeight();
                if (isKeyboardOpen && keyboardHeight > 0) {
                    // Если клавиатура открыта, вычитаем её высоту, если view не сжалась сама
                    // Но NestedScrollView обычно сам меняет размер, если в манифесте adjustResize
                    // Проверка на всякий случай:
                    Rect r = new Rect();
                    contentScrollView.getWindowVisibleDisplayFrame(r);
                    viewportHeight = r.bottom - r.top;
                }

                // --- ЛОГИКА ЦЕНТРИРОВАНИЯ ---
                int viewHeight = addFormLayout.getHeight();

                // Отступ сверху = (Свободное место - Высота блока) / 2
                int availableSpace = viewportHeight - viewHeight;
                int topPadding = availableSpace / 2;

                // Минимальный отступ 20dp, чтобы не прилипало к верху
                int minPadding = (int) (20 * getResources().getDisplayMetrics().density);
                if (topPadding < minPadding) {
                    topPadding = minPadding;
                }

                // Целевая точка скролла
                int targetScrollY = relativeTopY - topPadding;

                // 5. Плавный скролл
                contentScrollView.smoothScrollTo(0, Math.max(0, targetScrollY));

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void initializeViews(View view) {
        // Находим наш новый NestedScrollView по ID
        contentScrollView = view.findViewById(R.id.template_scroll_view);

        addFormLayout = view.findViewById(R.id.add_form_layout);
        etNewTitle = view.findViewById(R.id.et_new_title);
        etNewTaskTime = view.findViewById(R.id.et_new_task_time);

        // ▼▼▼ КРИТИЧЕСКИ ВАЖНОЕ ИСПРАВЛЕНИЕ ДЛЯ КЛАВИАТУРЫ ▼▼▼
        // Без этого imeOptions="actionDone" в XML может игнорироваться
        if (etNewTitle != null) {
            etNewTitle.setImeOptions(EditorInfo.IME_ACTION_DONE);
            etNewTitle.setRawInputType(android.text.InputType.TYPE_CLASS_TEXT);
        }
        // ▲▲▲ КОНЕЦ ИСПРАВЛЕНИЯ ▲▲▲

        recyclerTasksNormal = view.findViewById(R.id.recycler_tasks_normal);
        recyclerTasksNormal.setLayoutManager(new LinearLayoutManager(getContext()));

        // ВАЖНО: Отключаем вложенную прокрутку, чтобы список не схлопывался
        recyclerTasksNormal.setNestedScrollingEnabled(false);

        if (recyclerTasksNormal.getItemAnimator() instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) recyclerTasksNormal.getItemAnimator()).setSupportsChangeAnimations(false);
        }
        normalTaskAdapter = new NormalTaskAdapter(taskList, this);
        recyclerTasksNormal.setAdapter(normalTaskAdapter);
    }
    private DocumentReference getDraftDocRef() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return null;
        return FirebaseFirestore.getInstance().collection("template_drafts").document(user.getUid());
    }

    // ▼▼▼ ОБНОВЛЕННЫЙ МЕТОД ▼▼▼
    private void setupListeners(View view) {
        ImageView backButton = view.findViewById(R.id.iv_back);
        backButton.setOnClickListener(v -> {
            if (isDeleteMode) {
                exitDeleteMode();
            } else {
                if (isDraftMode) saveTasksToDraft(true);
                getParentFragmentManager().popBackStack();
            }
        });

        View addScheduleContainer = view.findViewById(R.id.add_schedule_container);
        addScheduleContainer.setOnClickListener(v -> {
            DateSelectionFragment dateSelectionFragment = new DateSelectionFragment();
            Bundle newArgs = new Bundle();
            if (isDraftMode) {
                saveTasksToDraft(false);
                newArgs.putBoolean("is_from_draft", true);
            } else {
                saveTasksToFirestore();
                newArgs.putString("template_id", templateId);
            }
            dateSelectionFragment.setArguments(newArgs);
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, dateSelectionFragment)
                    .addToBackStack(null).commit();
        });

        View addTaskContainer = view.findViewById(R.id.add_task_container);
        View deleteTaskContainer = view.findViewById(R.id.delete_task_container);
        Button btnSubmitAdd = view.findViewById(R.id.btn_submit_add);

        // --- ЛОГИКА РАСКРЫТИЯ ФОРМЫ ---
        addTaskContainer.setOnClickListener(v -> toggleAddForm());

        deleteTaskContainer.setOnClickListener(v -> { if (isDeleteMode) exitDeleteMode(); else enterDeleteMode(); });

        // --- ЛОГИКА ПОЛЯ ВРЕМЕНИ ---
        // При нажатии: скрываем клавиатуру, убираем фокус с названия, открываем часы
        etNewTaskTime.setOnClickListener(v -> {
            if (getActivity() != null) {
                InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(etNewTitle.getWindowToken(), 0);
                }
            }
            etNewTitle.clearFocus();
            showTimePicker(etNewTaskTime);
        });

        // --- КНОПКА ДОБАВИТЬ ---
        btnSubmitAdd.setOnClickListener(v -> addNewTask());

        // --- ЛОГИКА ПОЛЯ НАЗВАНИЯ ---

        // 1. Обработка нажатия Enter (Галочка "Готово" на клавиатуре)
        etNewTitle.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT) {
                // Скрываем клавиатуру
                if (getActivity() != null) {
                    InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                    }
                }
                // Убираем фокус
                v.clearFocus();
                return true;
            }
            return false;
        });

        // 2. Обработка получения фокуса (если нажали на поле пальцем)
        etNewTitle.setOnFocusChangeListener((v, hasFocus) -> {
            // Если поле получило фокус и клавиатура открыта (или открывается) -> Скроллим
            if (hasFocus) {
                // Небольшая задержка, чтобы клавиатура успела начать выезжать, если она закрыта
                if (isKeyboardOpen) {
                    scrollToShowForm();
                } else {
                    // Если клавиатура была закрыта, она сейчас откроется.
                    // setupKeyboardListener поймает это событие и вызовет scrollToShowForm,
                    // так что здесь можно ничего не делать или продублировать вызов с задержкой.
                    v.postDelayed(this::scrollToShowForm, 300);
                }
            }
        });
    }

    private void saveTasksToDraft(boolean showToast) {
        DocumentReference draftRef = getDraftDocRef();
        if (draftRef == null) return;

        List<Map<String, String>> draftTasks = new ArrayList<>();
        for (Task task : taskList) {
            Map<String, String> taskMap = new HashMap<>();
            taskMap.put("title", task.getTitle());
            taskMap.put("time", task.getTime());
            draftTasks.add(taskMap);
        }

        Map<String, Object> draftData = new HashMap<>();
        draftData.put("tasks", draftTasks);
        draftRef.set(draftData);

        if (showToast) {
            if (taskList.isEmpty()) {
                Toast.makeText(getContext(), "Черновик очищен", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "Черновик обновлен", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loadTasks() {
        if (isDraftMode) loadTasksFromDraft();
        else loadTasksFromFirestore();
    }

    private void loadTasksFromDraft() {
        DocumentReference draftRef = getDraftDocRef();
        if (draftRef == null) return;

        draftRef.get().addOnCompleteListener(task -> {
            if (isAdded() && task.isSuccessful()) {
                DocumentSnapshot document = task.getResult();
                List<Task> newTasks = new ArrayList<>();
                if (document != null && document.exists()) {
                    List<Map<String, String>> taskMaps = (List<Map<String, String>>) document.get("tasks");
                    if (taskMaps != null) {
                        for (Map<String, String> map : taskMaps) {
                            String title = map.get("title");
                            String time = map.get("time");
                            if (title != null && time != null) {
                                newTasks.add(new Task(title, time));
                            }
                        }
                    }
                }
                newTasks.sort(Comparator.comparing(Task::getStartTime));
                updateTaskList(newTasks);
            } else {
                Log.e("BaseTemplateFragment", "Failed to load draft from Firestore", task.getException());
            }
        });
    }

    private void loadTasksFromFirestore() {
        if (templateId == null) return;
        FirebaseFirestore.getInstance().collection("templates").document(templateId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (isAdded() && documentSnapshot.exists()) {
                        List<Map<String, Object>> maps = (List<Map<String, Object>>) documentSnapshot.get("tasks");
                        List<Task> newTasks = new ArrayList<>();
                        if (maps != null && !maps.isEmpty()) {
                            for (Map<String, Object> map : maps) {
                                newTasks.add(Task.fromMap(map));
                            }
                        } else {
                            newTasks.addAll(initializeDefaultTasks());
                            if (!newTasks.isEmpty()) saveTasksToFirestore();
                        }
                        newTasks.sort(Comparator.comparing(Task::getStartTime));
                        updateTaskList(newTasks);
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        List<Task> defaultTasks = initializeDefaultTasks();
                        updateTaskList(defaultTasks);
                    }
                });
    }

    public void updateTaskList(List<Task> newList) {
        TaskDiffCallback diffCallback = new TaskDiffCallback(this.taskList, newList);
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(diffCallback);
        this.taskList.clear();
        this.taskList.addAll(newList);
        diffResult.dispatchUpdatesTo(normalTaskAdapter);
    }

    private void saveTasksToFirestore() {
        if (isDraftMode) return;
        if (templateId == null) return;
        List<Map<String, Object>> taskMaps = taskList.stream().map(Task::toMap).collect(Collectors.toList());
        Map<String, Object> data = new HashMap<>();
        data.put("tasks", taskMaps);
        FirebaseFirestore.getInstance().collection("templates").document(templateId).update(data);
    }

    private List<Task> initializeDefaultTasks() {
        List<Task> defaultList = new ArrayList<>();
        if (category == null) return defaultList;
        switch (category) {
            // ... (ваш код case "work":, "home": и т.д. остается без изменений) ...
            case "work":
                defaultList.add(new Task("Проверка почты и планирование дня", "09:00"));
                defaultList.add(new Task("Утренняя планерка с командой", "09:30"));
                defaultList.add(new Task("Работа над основным проектом", "10:00"));
                defaultList.add(new Task("Обеденный перерыв", "12:30"));
                defaultList.add(new Task("Встреча с клиентом", "13:30"));
                defaultList.add(new Task("Выполнение текущих задач", "14:30"));
                defaultList.add(new Task("Составление отчета", "16:00"));
                defaultList.add(new Task("Ответы на email и сообщения", "16:30"));
                defaultList.add(new Task("Подведение итогов дня", "17:30"));
                defaultList.add(new Task("Профессиональное развитие/Обучение", "18:00"));
                break;
            case "home":
                defaultList.add(new Task("Приготовление завтрака", "07:30"));
                defaultList.add(new Task("Быстрая уборка на кухне", "08:00"));
                defaultList.add(new Task("Запустить стиральную машину", "09:00"));
                defaultList.add(new Task("Поход за продуктами", "11:00"));
                defaultList.add(new Task("Влажная уборка", "13:00"));
                defaultList.add(new Task("Приготовление ужина", "17:30"));
                defaultList.add(new Task("Выгул собаки", "18:30"));
                defaultList.add(new Task("Полить комнатные растения", "19:00"));
                defaultList.add(new Task("Разобрать почту и счета", "20:00"));
                defaultList.add(new Task("Подготовка одежды на завтра", "21:00"));
                defaultList.add(new Task("Вынос мусора", "21:15"));
                break;
            case "self_care":
                defaultList.add(new Task("Утренняя медитация", "07:00"));
                defaultList.add(new Task("Физическая зарядка или йога", "07:15"));
                defaultList.add(new Task("Сбалансированный завтрак", "08:00"));
                defaultList.add(new Task("Утренний уход за кожей", "08:30"));
                defaultList.add(new Task("Прогулка на свежем воздухе", "13:00"));
                defaultList.add(new Task("Чтение книги", "16:00"));
                defaultList.add(new Task("Занятие хобби (творчество, музыка)", "18:00"));
                defaultList.add(new Task("Расслабляющая ванна или душ", "20:30"));
                defaultList.add(new Task("Вечерний уход за кожей", "21:00"));
                defaultList.add(new Task("Ведение дневника благодарности", "21:15"));
                defaultList.add(new Task("Время без гаджетов перед сном", "22:00"));
                break;
            case "children":
                defaultList.add(new Task("Подъем, умывание, одевание", "07:00"));
                defaultList.add(new Task("Совместный завтрак", "07:30"));
                defaultList.add(new Task("Сборы и выход в школу/сад", "08:00"));
                defaultList.add(new Task("Отвести в школу/сад", "08:30"));
                defaultList.add(new Task("Забрать из школы/сада", "16:00"));
                defaultList.add(new Task("Полдник и отдых после учебы", "16:30"));
                defaultList.add(new Task("Прогулка или активные игры", "17:00"));
                defaultList.add(new Task("Помощь с домашним заданием", "18:00"));
                defaultList.add(new Task("Семейный ужин", "19:00"));
                defaultList.add(new Task("Спокойные игры, творчество", "19:30"));
                defaultList.add(new Task("Подготовка ко сну (ванна, пижама)", "20:30"));
                defaultList.add(new Task("Чтение сказки на ночь", "21:00"));
                break;
        }
        return defaultList;
    }

    private void addNewTask() {
        String title = etNewTitle.getText().toString().trim();
        String time = etNewTaskTime.getText().toString().trim();
        if (title.isEmpty() || time.isEmpty()) return;
        Task newTask = new Task(title, time);
        List<Task> newList = new ArrayList<>(taskList);
        newList.add(newTask);
        newList.sort(Comparator.comparing(Task::getStartTime));
        updateTaskList(newList);
        int finalPosition = newList.indexOf(newTask);
        if (finalPosition != -1) recyclerTasksNormal.smoothScrollToPosition(finalPosition);
        etNewTitle.setText("");
        etNewTaskTime.setText("");
    }

    private void toggleAddForm() {
        if (addFormLayout.getVisibility() == View.VISIBLE) {
            // --- СВОРАЧИВАЕМ ---
            collapseAddForm();

            // При сворачивании прячем клавиатуру и убираем фокус
            if (getActivity() != null) {
                InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(etNewTitle.getWindowToken(), 0);
                }
            }
            etNewTitle.clearFocus();

        } else {
            // --- РАСКРЫВАЕМ ---
            expandAddForm();

            // Ждем пока начнется анимация и скроллим форму в центр
            if (contentScrollView != null) {
                // Задержка чуть больше, чтобы анимация успела пройти
                contentScrollView.postDelayed(this::scrollToShowForm, 350);
            }
        }
    }
    private void enterDeleteMode() { isDeleteMode = true; normalTaskAdapter.notifyDataSetChanged(); }
    private void exitDeleteMode() { isDeleteMode = false; normalTaskAdapter.notifyDataSetChanged(); }

    public void deleteTaskAt(int position) {
        if (position >= 0 && position < taskList.size()) {
            List<Task> newList = new ArrayList<>(taskList);
            newList.remove(position);
            updateTaskList(newList);
        }
    }

    // ▼▼▼ ЗАМЕНЕННЫЙ МЕТОД TimePicker ▼▼▼
    public void showTimePicker(TextInputEditText editText) {
        if (getContext() == null) return;

        Calendar calendar = Calendar.getInstance();
        int currentHour = calendar.get(Calendar.HOUR_OF_DAY);
        int currentMinute = calendar.get(Calendar.MINUTE);

        MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                .setTheme(R.style.App_MaterialTimePicker_Light) // Единый стиль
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
            editText.setText(String.format(Locale.getDefault(), "%02d:%02d", hour, minute));
        });

        timePicker.show(getChildFragmentManager(), "time_picker");
    }

    private void expandAddForm() {
        addFormLayout.measure(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        final int targetHeight = addFormLayout.getMeasuredHeight();
        addFormLayout.getLayoutParams().height = 0;
        addFormLayout.setVisibility(View.VISIBLE);
        ValueAnimator va = ValueAnimator.ofInt(0, targetHeight);
        va.addUpdateListener(animation -> {
            addFormLayout.getLayoutParams().height = (Integer) animation.getAnimatedValue();
            addFormLayout.requestLayout();
        });
        va.setDuration(500);
        va.start();
    }

    private void collapseAddForm() {
        final int initialHeight = addFormLayout.getMeasuredHeight();
        ValueAnimator va = ValueAnimator.ofInt(initialHeight, 0);
        va.addUpdateListener(animation -> {
            addFormLayout.getLayoutParams().height = (Integer) animation.getAnimatedValue();
            addFormLayout.requestLayout();
        });
        va.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                addFormLayout.setVisibility(View.GONE);
                addFormLayout.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            }
        });
        va.setDuration(500);
        va.start();
    }

    public static class TaskDiffCallback extends DiffUtil.Callback {
        private final List<Task> oldList;
        private final List<Task> newList;
        public TaskDiffCallback(List<Task> oldList, List<Task> newList) { this.oldList = oldList; this.newList = newList; }
        @Override public int getOldListSize() { return oldList.size(); }
        @Override public int getNewListSize() { return newList.size(); }
        @Override public boolean areItemsTheSame(int oldPos, int newPos) { return oldList.get(oldPos).getTitle().equals(newList.get(newPos).getTitle()); }
        @Override public boolean areContentsTheSame(int oldPos, int newPos) { return oldList.get(oldPos).equals(newList.get(newPos)); }
    }

    // ▼▼▼ КЛАСС АДАПТЕРА ОСТАЕТСЯ БЕЗ ИЗМЕНЕНИЙ, КРОМЕ ОДНОЙ СТРОКИ ▼▼▼
    public static class NormalTaskAdapter extends RecyclerView.Adapter<NormalTaskAdapter.ViewHolder> {
        private List<Task> tasks;
        private BaseTemplateFragment fragment;

        public NormalTaskAdapter(List<Task> tasks, BaseTemplateFragment fragment) {
            this.tasks = tasks;
            this.fragment = fragment;
        }

        @NonNull @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.template_task_item, parent, false));
        }

        @Override
        public int getItemCount() { return tasks.size(); }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Task task = tasks.get(position);
            holder.titleText.setText(task.getTitle());
            holder.timeText.setText(task.getTime());

            if (fragment.isDeleteMode) {
                holder.arrow.setVisibility(View.GONE);
                holder.deleteCross.setVisibility(View.VISIBLE);
                holder.expandableLayout.setVisibility(View.GONE);
                holder.taskMainRow.setOnClickListener(null);
                holder.deleteCross.setOnClickListener(v -> {
                    int currentPosition = holder.getAdapterPosition();
                    if (currentPosition != RecyclerView.NO_POSITION) {
                        fragment.deleteTaskAt(currentPosition);
                    }
                });
            } else {
                holder.arrow.setVisibility(View.VISIBLE);
                holder.deleteCross.setVisibility(View.GONE);
                holder.expandableLayout.setVisibility(View.GONE);
                holder.expandableLayout.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                holder.arrow.setRotation(0);
                holder.etTitle.setText(task.getTitle());
                holder.etTaskTime.setText(task.getTime());
                holder.taskMainRow.setOnClickListener(v -> {
                    boolean isExpanded = holder.expandableLayout.getVisibility() == View.VISIBLE;
                    if (isExpanded) {
                        collapseItem(holder.expandableLayout);
                    } else {
                        expandItem(holder.expandableLayout);
                    }
                    holder.arrow.animate().rotation(isExpanded ? 0 : 180).setDuration(400).start();
                });
            }

            // ▼▼▼ ИЗМЕНЕНИЕ: Используем новый TimePicker ▼▼▼
            holder.etTaskTime.setOnClickListener(v -> fragment.showTimePicker(holder.etTaskTime));
            // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

            holder.btnApply.setOnClickListener(v -> {
                String newTitle = holder.etTitle.getText().toString().trim();
                String newTime = holder.etTaskTime.getText().toString().trim();
                if (newTitle.isEmpty() || newTime.isEmpty()) return;
                collapseItem(holder.expandableLayout);
                holder.arrow.animate().rotation(0).setDuration(400).start();
                List<Task> newList = new ArrayList<>(tasks);
                int adapterPos = holder.getAdapterPosition();
                if (adapterPos != RecyclerView.NO_POSITION) {
                    Task updatedTask = new Task(newTitle, newTime);
                    newList.set(adapterPos, updatedTask);
                    newList.sort(Comparator.comparing(Task::getStartTime));
                    fragment.updateTaskList(newList);
                }
            });
        }

        // ... (методы expandItem и collapseItem без изменений) ...
        private void expandItem(final View v) {
            v.measure(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            final int targetHeight = v.getMeasuredHeight();
            v.getLayoutParams().height = 0;
            v.setVisibility(View.VISIBLE);
            ValueAnimator va = ValueAnimator.ofInt(0, targetHeight);
            va.addUpdateListener(animation -> {
                v.getLayoutParams().height = (Integer) animation.getAnimatedValue();
                v.requestLayout();
            });
            va.setDuration(400);
            va.start();
        }

        private void collapseItem(final View v) {
            final int initialHeight = v.getMeasuredHeight();
            ValueAnimator va = ValueAnimator.ofInt(initialHeight, 0);
            va.addUpdateListener(animation -> {
                v.getLayoutParams().height = (Integer) animation.getAnimatedValue();
                v.requestLayout();
            });
            va.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    v.setVisibility(View.GONE);
                    v.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                }
            });
            va.setDuration(400);
            va.start();
        }


        public static class ViewHolder extends RecyclerView.ViewHolder {
            LinearLayout taskMainRow;
            TextView titleText, timeText;
            ImageView deleteCross, arrow;
            LinearLayout expandableLayout;
            TextInputEditText etTitle, etTaskTime;
            Button btnApply;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                taskMainRow = itemView.findViewById(R.id.task_main_row);
                titleText = itemView.findViewById(R.id.title_text);
                timeText = itemView.findViewById(R.id.time_text);
                deleteCross = itemView.findViewById(R.id.delete_cross);
                arrow = itemView.findViewById(R.id.iv_arrow);
                expandableLayout = itemView.findViewById(R.id.item_expandable);
                etTitle = itemView.findViewById(R.id.et_title);
                etTaskTime = itemView.findViewById(R.id.et_task_time);
                btnApply = itemView.findViewById(R.id.btn_apply);
            }
        }
    }
}