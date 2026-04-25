package com.example.calendarfamely.Daily.ui.fragments;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.widget.NestedScrollView;

import android.content.Context;
import android.graphics.Rect;
import android.view.ViewTreeObserver;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import androidx.core.widget.NestedScrollView; // <-- Убедитесь, что это есть
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.calendarfamely.Daily.ui.adapters.DeletableTaskAdapter;
import com.example.calendarfamely.Daily.ui.adapters.SelectedDatesAdapter;
import com.example.calendarfamely.Daily.ui.adapters.Task;
import com.example.calendarfamely.Daily.ui.views.DailyCalendarView;
import com.example.calendarfamely.Daily.ui.views.DeletionCalendarView;
import com.example.calendarfamely.MyApplication;
import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class EditDailyFragment extends Fragment {

    private enum MainMode { EDIT, DELETE }
    private MainMode currentMainMode = MainMode.EDIT;

    private enum DeleteSubMode { NONE, MULTI_DATE_CLEAR, SINGLE_DATE_EDIT }
    private DeleteSubMode currentDeleteSubMode = DeleteSubMode.NONE;

    private ProgressBar loadingProgressBar;
    private NestedScrollView contentScrollView;
    private View activeModeButton = null;
    private ImageView ivEditDateIcon, ivDeleteDateIcon;
    private TextView tvEditDateText, tvDeleteDateText;
    private DailyCalendarView calendarView;
    private CardView editCalendarContainer;
    private ImageView ivBack;
    private LinearLayout buttonsContainer, tasksContainer, addTaskExpandable;
    private View btnAddTask;
    private RecyclerView rvTasksEdit;
    private TextView tvNoTasksMessage, tvSelectDateMessage;
    private View btnEditDate, btnDeleteDate;
    private MaterialButton btnApplyAdd;
    private TextInputEditText etTitleAdd, etTaskTimeAdd; // ИЗМЕНЕНО
    private View btnApplyTemplateCard;

    private LinearLayout deleteModeContainer;
    private CardView deleteCalendarContainer;
    private TextView tvDeletePrompt;
    private DeletionCalendarView deletionCalendarView;
    private RecyclerView rvSelectedDates;
    private SelectedDatesAdapter selectedDatesAdapter;
    private MaterialButton btnActionDeleteDate, btnActionClearContent;
    private TextView tvSelectedDatesTitle;
    private LinearLayout singleTaskDeleteContainer;
    private RecyclerView rvDeletableTasks;
    private DeletableTaskAdapter deletableTaskAdapter;

    private SharedViewModel sharedViewModel;
    private String currentPlannerId = null;
    private String selectedDate = null;
    private Set<String> allTaskDates = new HashSet<>();
    private List<Task> editedTasks = new ArrayList<>();
    private NormalTaskAdapter tasksAdapter;
    private Set<String> datesForDeletion = new HashSet<>();
    private boolean isInitialContentShown = false;
    private Calendar displayedDate = Calendar.getInstance();

    // Новые View для шапки календаря "Редактора"
    private TextView editMonthYearText;
    private ImageView editMonthBackgroundImage;
    private ImageView editPrevMonthButton, editNextMonthButton;
    private View rootView; // Корневой view фрагмента
    private ViewTreeObserver.OnGlobalLayoutListener keyboardListener;
    private boolean isKeyboardOpen = false;
    private int keyboardHeight = 0;
    private com.google.android.material.timepicker.MaterialTimePicker timePickerInstance = null;


    // Массив для названий месяцев (нужен для шапки)
    private static final String[] MONTHS_CAPITALIZED = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };

    // Базовый путь в Storage (нужен для шапки)
    private static final String STORAGE_PATH_BASE = "gs://schoolproject-730ec.firebasestorage.app/daily_photo/";


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_edit_daily, container, false);

        // ▼▼▼ СОХРАНЯЕМ ROOT VIEW ▼▼▼
        rootView = view;

        initializeViews(view);
        setupClickListeners(view);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getActivity() != null) {
            MyApplication myApp = (MyApplication) getActivity().getApplication();
            sharedViewModel = myApp.sharedViewModel;
        }

        // ▼▼▼ ВКЛЮЧАЕМ СЛУШАТЕЛЬ КЛАВИАТУРЫ ▼▼▼
        setupKeyboardListener();

        observeViewModel();
        loadPlannerId();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        // ▼▼▼ ОЧИСТКА ▼▼▼
        if (timePickerInstance != null && timePickerInstance.isVisible()) {
            timePickerInstance.dismissAllowingStateLoss();
            timePickerInstance = null;
        }

        if (rootView != null && keyboardListener != null) {
            rootView.getViewTreeObserver().removeOnGlobalLayoutListener(keyboardListener);
        }
        rootView = null;
    }

    // EditDailyFragment.java
    private void observeViewModel() {
        if (sharedViewModel == null) return;
        sharedViewModel.allTaskDates.observe(getViewLifecycleOwner(), dates -> {
            if (dates != null) {
                allTaskDates = dates;
                // Мы передаем данные в оба календаря
                calendarView.setEventDates(allTaskDates);
                deletionCalendarView.setTaskDates(allTaskDates);

                // ВАЖНО: Мы НЕ вызываем updateCalendar() здесь.
                // Он будет вызван в switchMode или changeMonth
                // через updateHeaderAndCalendar()

                if (currentDeleteSubMode == DeleteSubMode.SINGLE_DATE_EDIT && selectedDate != null) {
                    showTasksForDeletion(selectedDate);
                }
            }
        });
    }

// EditDailyFragment.java

    // Сначала добавьте это поле в начало класса, если его там нет (или используйте локальную переменную)
    private View btnAddTaskCard;

    private void initializeViews(View view) {
        loadingProgressBar = view.findViewById(R.id.loading_progress_bar);
        contentScrollView = view.findViewById(R.id.content_scroll_view);
        ivBack = view.findViewById(R.id.iv_back);
        calendarView = view.findViewById(R.id.edit_calendar_view);
        editCalendarContainer = view.findViewById(R.id.edit_calendar_container);
        buttonsContainer = view.findViewById(R.id.buttons_container);
        tasksContainer = view.findViewById(R.id.tasks_container);
        rvTasksEdit = view.findViewById(R.id.rv_tasks_edit);
        tvNoTasksMessage = view.findViewById(R.id.tv_no_tasks_message);
        tvSelectDateMessage = view.findViewById(R.id.tv_select_date_message);

        btnAddTaskCard = view.findViewById(R.id.btn_add_task_card);

        btnAddTask = view.findViewById(R.id.btn_add_task);
        btnApplyTemplateCard = view.findViewById(R.id.btn_apply_template_card);
        addTaskExpandable = view.findViewById(R.id.add_task_expandable);
        etTitleAdd = view.findViewById(R.id.et_title_add);
        etTaskTimeAdd = view.findViewById(R.id.et_task_time_add);
        btnApplyAdd = view.findViewById(R.id.btn_apply_add);
        btnEditDate = view.findViewById(R.id.btn_edit_date);
        btnDeleteDate = view.findViewById(R.id.btn_delete_date);
        ivEditDateIcon = view.findViewById(R.id.iv_edit_date_icon);
        tvEditDateText = view.findViewById(R.id.tv_edit_date_text);
        ivDeleteDateIcon = view.findViewById(R.id.iv_delete_date_icon);
        tvDeleteDateText = view.findViewById(R.id.tv_delete_date_text);
        deleteModeContainer = view.findViewById(R.id.delete_mode_container);
        deleteCalendarContainer = view.findViewById(R.id.delete_calendar_card_container);
        tvDeletePrompt = view.findViewById(R.id.tv_delete_prompt);
        deletionCalendarView = view.findViewById(R.id.delete_calendar_view);
        rvSelectedDates = view.findViewById(R.id.rv_selected_dates);
        btnActionDeleteDate = view.findViewById(R.id.btn_action_delete_date);
        btnActionClearContent = view.findViewById(R.id.btn_action_clear_content);
        tvSelectedDatesTitle = view.findViewById(R.id.tv_selected_dates_title);
        singleTaskDeleteContainer = view.findViewById(R.id.single_task_delete_container);
        rvDeletableTasks = view.findViewById(R.id.rv_deletable_tasks);

        editMonthYearText = view.findViewById(R.id.edit_month_year_text);
        editMonthBackgroundImage = view.findViewById(R.id.edit_month_background_image);
        editPrevMonthButton = view.findViewById(R.id.edit_prev_month_button);
        editNextMonthButton = view.findViewById(R.id.edit_next_month_button);

        // --- НАСТРОЙКА ПОЛЯ "НАЗВАНИЕ" (Кнопка Enter = Готово) ---
        if (etTitleAdd != null) {
            etTitleAdd.setImeOptions(EditorInfo.IME_ACTION_DONE);
            etTitleAdd.setRawInputType(android.text.InputType.TYPE_CLASS_TEXT);
        }

        // --- ▼▼▼ ГЛАВНОЕ ИСПРАВЛЕНИЕ: ОТКЛЮЧАЕМ ФОКУС У ВРЕМЕНИ ▼▼▼ ---
        // Это предотвратит открытие цифровой клавиатуры и прыжки экрана.
        if (etTaskTimeAdd != null) {
            etTaskTimeAdd.setFocusable(false);
            etTaskTimeAdd.setClickable(true);
            // Можно также добавить это, чтобы курсор не мигал
            etTaskTimeAdd.setCursorVisible(false);
            etTaskTimeAdd.setKeyListener(null);
        }
        // --- ▲▲▲ КОНЕЦ ИСПРАВЛЕНИЯ ▲▲▲ ---

        tasksAdapter = new NormalTaskAdapter(editedTasks, this);
        rvTasksEdit.setLayoutManager(new LinearLayoutManager(getContext()));
        rvTasksEdit.setAdapter(tasksAdapter);
        rvTasksEdit.setItemAnimator(new DefaultItemAnimator());

        selectedDatesAdapter = new SelectedDatesAdapter(date -> {
            datesForDeletion.remove(date);
            Set<String> updatedDates = new HashSet<>(datesForDeletion);
            deletionCalendarView.setSelectedDates(updatedDates);
            selectedDatesAdapter.updateDates(updatedDates);
            updateDeleteSelectionVisibility();
        });
        rvSelectedDates.setLayoutManager(new LinearLayoutManager(getContext()));
        rvSelectedDates.setAdapter(selectedDatesAdapter);

        deletableTaskAdapter = new DeletableTaskAdapter(task -> {
            if (selectedDate != null) {
                sharedViewModel.deleteSingleTask(selectedDate, task);
            }
        });
        rvDeletableTasks.setLayoutManager(new LinearLayoutManager(getContext()));
        rvDeletableTasks.setAdapter(deletableTaskAdapter);
    }

    /**
     * Умный скролл к элементу.
     * Центрирует элемент (задачу или форму) на экране для удобного редактирования.
     */
    /**
     * Умный скролл к элементу.
     * Разделяет логику для "Добавить задачу" и обычных элементов списка.
     */
    /**
     * Умный скролл к элементу.
     * Разделяет логику для "Добавить задачу" и обычных элементов списка.
     */
    public void scrollToShowView(View targetView) {
        if (contentScrollView == null) return;

        // Если view не передан, скроллим к форме добавления
        final View viewToScroll = (targetView != null) ? targetView : btnAddTaskCard;
        if (viewToScroll == null) return;

        contentScrollView.post(() -> {
            try {
                // 1. Координаты ScrollView
                int[] scrollScreenLoc = new int[2];
                contentScrollView.getLocationOnScreen(scrollScreenLoc);

                // 2. Координаты элемента
                int[] targetScreenLoc = new int[2];
                viewToScroll.getLocationOnScreen(targetScreenLoc);

                // 3. Абсолютная позиция ВЕРХА элемента внутри контента
                int relativeTopY = targetScreenLoc[1] - scrollScreenLoc[1] + contentScrollView.getScrollY();

                // 4. Высота видимой области (Экран минус клавиатура)
                int viewportHeight = contentScrollView.getHeight();
                if (isKeyboardOpen) {
                    viewportHeight -= keyboardHeight;
                }

                int targetScrollY;

                // ▼▼▼ ИЗМЕНЕННАЯ ЛОГИКА ТОЛЬКО ДЛЯ БЛОКА "ДОБАВИТЬ ЗАДАЧУ" ▼▼▼
                if (viewToScroll == btnAddTaskCard) {
                    // Мы хотим разместить блок ПО СЕРЕДИНЕ доступного пространства над клавиатурой.

                    int viewHeight = viewToScroll.getHeight();
                    // Учитываем раскрытую часть, если она есть, для точного центрирования
                    if (addTaskExpandable != null && addTaskExpandable.getVisibility() == View.VISIBLE) {
                        // viewHeight у CardView обычно уже включает содержимое, но на всякий случай
                        // берем текущую измеренную высоту, она должна быть актуальной
                    }

                    // Вычисляем отступ сверху: (Свободное место - Высота блока) / 2
                    int availableSpace = viewportHeight - viewHeight;
                    int topPadding = availableSpace / 2;

                    // Если места мало или блок очень большой, оставляем минимальный отступ сверху (например, 20dp),
                    // чтобы он не прилипал к самому верху.
                    int minPadding = (int) (20 * getResources().getDisplayMetrics().density);
                    if (topPadding < minPadding) {
                        topPadding = minPadding;
                    }

                    // Целевая позиция скролла = Позиция элемента - Вычисленный отступ
                    targetScrollY = relativeTopY - topPadding;

                } else {
                    // ▼▼▼ ЛОГИКА ДЛЯ ОБЫЧНОЙ ЗАДАЧИ В СПИСКЕ (ОСТАЛАСЬ БЕЗ ИЗМЕНЕНИЙ) ▼▼▼
                    // Её лучше центрировать или помещать в верхнюю треть
                    targetScrollY = relativeTopY - (viewportHeight / 3);
                }

                // 5. Скроллим
                contentScrollView.smoothScrollTo(0, Math.max(0, targetScrollY));

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }    private void setupKeyboardListener() {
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

                    // Проверяем, где сейчас фокус
                    View focusedView = getActivity().getCurrentFocus();
                    if (focusedView != null) {
                        // Если фокус на поле добавления
                        if (focusedView == etTitleAdd) {
                            scrollToShowForm();
                        }
                        // Если фокус внутри списка задач (это EditText)
                        else if (focusedView instanceof android.widget.EditText) {
                            // Находим родительскую карточку задачи (CardView)
                            View parentRow = (View) focusedView.getParent().getParent().getParent(); // EditText -> FrameLayout -> LinearLayout -> CardView
                            if (parentRow != null) {
                                scrollToShowView(parentRow);
                            }
                        }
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
     * Скроллит экран так, чтобы форма добавления (btnAddTaskCard + поля)
     * оказалась над клавиатурой.
     */
    /**
     * Умный скролл:
     * 1. Вычисляет, где должна быть форма.
     * 2. Если она уже там (в пределах погрешности), ничего не делает -> Экран не дергается.
     * 3. Если пользователь убрал её (листнул), скроллит обратно.
     */
    /**
     * Скроллит экран к форме добавления.
     * Теперь использует общую логику центрирования из scrollToShowView.
     */
    private void scrollToShowForm() {
        if (contentScrollView == null || btnAddTaskCard == null || keyboardHeight == 0) return;

        // Просто вызываем основной метод скролла для карточки добавления.
        // Это обеспечит одинаковое поведение (центрирование) и при фокусе, и при открытии клавиатуры.
        scrollToShowView(btnAddTaskCard);
    }


    @SuppressLint("ClickableViewAccessibility")
    private void setupClickListeners(View view) {
        // --- АНИМАЦИИ ---
        setupClickAnimations(btnEditDate);
        setupClickAnimations(btnDeleteDate);
        setupClickAnimations(btnAddTask);
        setupClickAnimations(btnApplyTemplateCard);
        setupClickAnimations(btnActionDeleteDate);
        setupClickAnimations(btnActionClearContent);
        setupClickAnimations(btnApplyAdd);

        if (editPrevMonthButton != null) setupClickAnimations(editPrevMonthButton);
        if (editNextMonthButton != null) setupClickAnimations(editNextMonthButton);

        // --- СЛУШАТЕЛИ ---

        ivBack.setOnClickListener(v -> {
            if (currentMainMode == MainMode.DELETE) {
                if (currentDeleteSubMode != DeleteSubMode.NONE) {
                    handleSubModeSwitch(DeleteSubMode.NONE);
                } else {
                    switchMode(btnEditDate);
                }
            } else {
                requireActivity().getSupportFragmentManager().popBackStack();
            }
        });

        btnEditDate.setOnClickListener(v -> switchMode(btnEditDate));
        btnDeleteDate.setOnClickListener(v -> switchMode(btnDeleteDate));

        if (editPrevMonthButton != null) {
            editPrevMonthButton.setOnClickListener(v -> changeMonth(-1));
        }
        if (editNextMonthButton != null) {
            editNextMonthButton.setOnClickListener(v -> changeMonth(1));
        }

        btnActionDeleteDate.setOnClickListener(v -> {
            if (currentDeleteSubMode == DeleteSubMode.NONE) {
                handleSubModeSwitch(DeleteSubMode.MULTI_DATE_CLEAR);
            } else {
                if (!datesForDeletion.isEmpty()) {
                    sharedViewModel.deleteTasksForDates(new HashSet<>(datesForDeletion));
                    Toast.makeText(getContext(), "Задачи очищены", Toast.LENGTH_SHORT).show();
                }
                handleSubModeSwitch(DeleteSubMode.NONE);
            }
        });

        btnActionClearContent.setOnClickListener(v -> {
            if (currentDeleteSubMode == DeleteSubMode.NONE) {
                handleSubModeSwitch(DeleteSubMode.SINGLE_DATE_EDIT);
            } else {
                handleSubModeSwitch(DeleteSubMode.NONE);
            }
        });

        deletionCalendarView.setOnSelectionChangedListener(dates -> {
            if (currentDeleteSubMode == DeleteSubMode.MULTI_DATE_CLEAR) {
                datesForDeletion = dates;
                selectedDatesAdapter.updateDates(dates);
                updateDeleteSelectionVisibility();
            } else if (currentDeleteSubMode == DeleteSubMode.SINGLE_DATE_EDIT) {
                if (!dates.isEmpty()) {
                    selectedDate = dates.iterator().next();
                    showTasksForDeletion(selectedDate);
                }
            }
        });

        calendarView.setOnDateSelectedListener(day -> {
            selectedDate = calendarView.getSelectedFullDate();
            calendarView.updateSelectionStatesOnly();
            if (tvSelectDateMessage != null) tvSelectDateMessage.setVisibility(View.GONE);
            showDateEditLayout();
        });

        etTaskTimeAdd.setOnClickListener(v -> {
            if (getActivity() != null) {
                InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(etTitleAdd.getWindowToken(), 0);
                }
            }
            etTitleAdd.clearFocus();
            showTimePicker(etTaskTimeAdd);
        });

        // ▼▼▼ ИСПРАВЛЕНО: Используем общий метод скролла ▼▼▼
        btnAddTask.setOnClickListener(v -> {
            if (addTaskExpandable.getVisibility() == View.VISIBLE) {
                // Закрываем
                if (getActivity() != null) {
                    InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                    }
                }
                etTitleAdd.clearFocus();
                collapseView(addTaskExpandable);
            } else {
                // Открываем
                expandView(addTaskExpandable);
                if (contentScrollView != null && btnAddTaskCard != null) {
                    contentScrollView.postDelayed(() -> {
                        // Вызываем наш умный метод с правильной математикой
                        scrollToShowView(btnAddTaskCard);
                    }, 300);
                }
            }
        });
        // ▲▲▲ КОНЕЦ ИСПРАВЛЕНИЯ ▲▲▲

        etTitleAdd.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT) {
                if (getActivity() != null) {
                    InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                    }
                }
                v.clearFocus();
                return true;
            }
            return false;
        });

        etTitleAdd.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && isKeyboardOpen) {
                // При фокусе тоже используем этот метод
                scrollToShowView(btnAddTaskCard);
            }
        });

        btnApplyAdd.setOnClickListener(v -> {
            String title = etTitleAdd.getText().toString().trim();
            String time = etTaskTimeAdd.getText().toString().trim();
            if (!title.isEmpty() && !time.isEmpty()) {
                Task newTask = new Task(title, time);

                if (editedTasks.isEmpty()) {
                    if (tvNoTasksMessage != null) tvNoTasksMessage.setVisibility(View.GONE);
                    if (btnApplyTemplateCard != null) btnApplyTemplateCard.setVisibility(View.GONE);
                    fadeIn(tasksContainer);
                    rvTasksEdit.setVisibility(View.VISIBLE);
                }

                editedTasks.add(newTask);
                editedTasks.sort(Comparator.comparing(Task::getStartTime));
                tasksAdapter.notifyDataSetChanged();

                saveChangesToFirestore();

                Toast.makeText(getContext(), "Сохранено", Toast.LENGTH_SHORT).show();

                etTitleAdd.setText("");
                etTaskTimeAdd.setText("");
                collapseView(addTaskExpandable);
            }
        });

        if (btnApplyTemplateCard != null) {
            btnApplyTemplateCard.setOnClickListener(v -> applyTemplateToDate());
        }
    }

    private void saveChangesToFirestore() {
        if (selectedDate == null || currentPlannerId == null) {
            Toast.makeText(getContext(), "Ошибка: дата или ежедневник не выбраны.", Toast.LENGTH_SHORT).show();
            return;
        }
        sharedViewModel.saveTasksForDate(currentPlannerId, selectedDate, new ArrayList<>(editedTasks));

        // ▼▼▼ ДОБАВЛЕНА ЭТА СТРОКА ▼▼▼
        updateCalendarHighlights(); // Немедленно обновляем выделение
        // ▲▲▲
    }
    private void switchMode(View clickedButton) {
        if (activeModeButton == clickedButton) return;
        hideAllOptionalViews();
        if (activeModeButton != null) {
            animateDeactivation((MaterialCardView) activeModeButton,
                    activeModeButton == btnEditDate ? ivEditDateIcon : ivDeleteDateIcon,
                    activeModeButton == btnEditDate ? tvEditDateText : tvDeleteDateText);
        }
        animateActivation((MaterialCardView) clickedButton,
                clickedButton == btnEditDate ? ivEditDateIcon : ivDeleteDateIcon,
                clickedButton == btnEditDate ? tvEditDateText : tvDeleteDateText);
        activeModeButton = clickedButton;
        currentMainMode = (clickedButton == btnEditDate) ? MainMode.EDIT : MainMode.DELETE;
        if (currentMainMode == MainMode.EDIT) {

            // ▼▼▼ ДОБАВЛЕН ВЫЗОВ ОБНОВЛЕНИЯ ▼▼▼
            // Сначала обновляем шапку и календарь
            updateHeaderAndCalendar();
            // ▲▲▲

            fadeIn(editCalendarContainer);
            if (selectedDate == null) {
                fadeIn(tvSelectDateMessage);
            } else {
                showDateEditLayout();
            }
        } else {
            handleSubModeSwitch(DeleteSubMode.NONE);
        }
    }

    /**
     * (НОВЫЙ МЕТОД)
     * Вызывается при нажатии на стрелки "<" или ">" в шапке.
     */
    /**
     * (ИСПРАВЛЕННЫЙ МЕТОД)
     * Вызывается при нажатии на стрелки "<" или ">" в шапке.
     */
    private void changeMonth(int offset) {
        if (getContext() == null || !isAdded()) return;

        displayedDate.add(Calendar.MONTH, offset);

        // 1. Сбрасываем выбранную дату при смене месяца
        selectedDate = null;

        // 2. Перерисовываем шапку и сам календарь
        // (Он остается видимым)
        updateHeaderAndCalendar();

        // 3. Прячем только те View, которые зависят от ВЫБРАННОЙ ДАТЫ
        //    (т.е. старый список задач, кнопки "Добавить" и т.д.)
        fadeOut(tvNoTasksMessage);
        fadeOut(tasksContainer);
        fadeOut(buttonsContainer);
        collapseView(addTaskExpandable);

        // 4. Показываем сообщение "Выберите дату"
        fadeIn(tvSelectDateMessage);

        // 5. Убеждаемся, что сам календарь (editCalendarContainer) виден.
        //    (Эта команда не навредит, если он и так виден,
        //    но гарантирует, что он не скрыт)
        fadeIn(editCalendarContainer);
    }
    /**
     * (НОВЫЙ МЕТОД)
     * Главный метод, который обновляет и шапку, и сам календарь "Редактора".
     * Он берет данные из полей класса (displayedDate, selectedDate, allTaskDates).
     */
    private void updateHeaderAndCalendar() {
        if (getContext() == null || !isAdded()) return;

        // --- 1. Обновление Шапки (текст) ---
        String monthName = getMonthName(displayedDate.get(Calendar.MONTH));
        String year = String.valueOf(displayedDate.get(Calendar.YEAR));
        if (editMonthYearText != null) {
            editMonthYearText.setText(monthName + " " + year);
        }

        // --- 2. Обновление Шапки (фоновое изображение) ---
        if (editMonthBackgroundImage != null) {
            int monthIndex = displayedDate.get(Calendar.MONTH);
            String monthFileName = "month_" + (monthIndex + 1) + ".png";
            String fullStoragePath = STORAGE_PATH_BASE + monthFileName;

            try {
                StorageReference ref = FirebaseStorage.getInstance().getReferenceFromUrl(fullStoragePath);
                Glide.with(requireContext())
                        .load(ref)
                        .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                        .placeholder(R.drawable.daily_placeholder)
                        .error(getFallbackDrawableForMonth(monthIndex))
                        .into(editMonthBackgroundImage);
            } catch (Exception e) {
                // В случае ошибки ставим запасное изображение
                editMonthBackgroundImage.setImageResource(getFallbackDrawableForMonth(monthIndex));
            }
        }

        // --- 3. Обновление Календаря "DailyCalendarView" ---

        // Получаем Calendar-объект для selectedDate (или null)
        Calendar selectedDateCalendar = null;
        if (selectedDate != null) {
            try {
                // Преобразуем String "yyyy-MM-dd" обратно в Calendar
                selectedDateCalendar = Calendar.getInstance();
                selectedDateCalendar.setTime(new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDate));
            } catch (Exception e) {
                selectedDateCalendar = null;
            }
        }

        // Устанавливаем даты в сам компонент
        calendarView.setDate(displayedDate, selectedDateCalendar);
        calendarView.setEventDates(allTaskDates);

        // И даем команду на полную перерисовку
        calendarView.updateCalendar();
    }

    /**
     * (НОВЫЙ МЕТОД)
     * Хелпер для получения названия месяца на русском.
     * (Скопировано из DailyFragment)
     */
    private String getMonthName(int monthIndex) {
        if (monthIndex < 0 || monthIndex >= MONTHS_CAPITALIZED.length) {
            return "Ошибка";
        }
        return MONTHS_CAPITALIZED[monthIndex];
    }

    /**
     * (НОВЫЙ МЕТОД)
     * Хелпер для получения запасного изображения месяца.
     * (Скопировано из DailyFragment)
     */
    private int getFallbackDrawableForMonth(int monthIndex) {
        switch (monthIndex) {
            case Calendar.JANUARY: return R.drawable.daily_january;
            case Calendar.FEBRUARY: return R.drawable.daily_february;
            case Calendar.MARCH: return R.drawable.daily_march;
            case Calendar.APRIL: return R.drawable.daily_april;
            case Calendar.MAY: return R.drawable.daily_may;
            case Calendar.JUNE: return R.drawable.daily_june;
            case Calendar.JULY: return R.drawable.daily_july;
            case Calendar.AUGUST: return R.drawable.daily_august;
            case Calendar.SEPTEMBER: return R.drawable.daily_september;
            case Calendar.OCTOBER: return R.drawable.daily_october;
            case Calendar.NOVEMBER: return R.drawable.daily_november;
            case Calendar.DECEMBER: return R.drawable.daily_december;
            default: return R.drawable.daily_placeholder;
        }
    }
    private void handleSubModeSwitch(DeleteSubMode newMode) {
        currentDeleteSubMode = newMode;
        datesForDeletion.clear();
        fadeIn(deleteModeContainer);

        fadeOut(deleteCalendarContainer);
        fadeOut(tvDeletePrompt);
        fadeOut(singleTaskDeleteContainer);
        fadeOut(tvSelectedDatesTitle);
        fadeOut(rvSelectedDates);

        if (newMode == DeleteSubMode.NONE) {
            fadeIn(btnActionDeleteDate);
            fadeIn(btnActionClearContent);
            btnActionDeleteDate.setText("Массовое удаление");
            btnActionDeleteDate.setIconResource(R.drawable.ic_delete_forever);
            btnActionClearContent.setText("Очистить дату");
            btnActionClearContent.setIconResource(R.drawable.ic_clear_all);
        } else if (newMode == DeleteSubMode.MULTI_DATE_CLEAR) {
            deletionCalendarView.setSingleSelectionMode(false);
            deletionCalendarView.setDatesClickable(true);
            deletionCalendarView.clearSelection();
            fadeIn(deleteCalendarContainer);
            fadeOut(btnActionDeleteDate);
            fadeOut(btnActionClearContent, () -> {
                fadeIn(btnActionDeleteDate);
                fadeIn(btnActionClearContent);
                btnActionDeleteDate.setText("Принять");
                btnActionDeleteDate.setIconResource(R.drawable.ic_check);
                btnActionClearContent.setText("Отмена");
                btnActionClearContent.setIconResource(R.drawable.ic_close);
            });
        } else if (newMode == DeleteSubMode.SINGLE_DATE_EDIT) {
            deletionCalendarView.setSingleSelectionMode(true);
            deletionCalendarView.setDatesClickable(true);
            deletionCalendarView.clearSelection();
            fadeOut(btnActionDeleteDate);
            fadeOut(btnActionClearContent);
            fadeIn(deleteCalendarContainer);
            fadeIn(tvDeletePrompt);
            tvDeletePrompt.setText("Выберите дату для очистки");
            selectedDate = null;
        }
    }

    private void showTasksForDeletion(String date) {
        if (date == null || currentPlannerId == null) {
            fadeOut(singleTaskDeleteContainer);
            return;
        }
        tvDeletePrompt.setText("Задачи на " + date + ":");

        DocumentReference dateRef = FirebaseFirestore.getInstance().collection("daily_tasks").document(currentPlannerId + "_" + date);
        dateRef.get().addOnSuccessListener(doc -> {
            if (isAdded() && doc.exists()) {
                List<Map<String, Object>> tasksMaps = (List<Map<String, Object>>) doc.get("tasks");
                List<Task> tasksOnDate = new ArrayList<>();
                if (tasksMaps != null) {
                    for (Map<String, Object> map : tasksMaps) {
                        tasksOnDate.add(Task.fromMap(map));
                    }
                }
                if (tasksOnDate.isEmpty()) {
                    fadeOut(singleTaskDeleteContainer);
                    Toast.makeText(getContext(), "На эту дату нет задач для удаления", Toast.LENGTH_SHORT).show();
                    handleSubModeSwitch(DeleteSubMode.NONE);
                } else {
                    tasksOnDate.sort(Comparator.comparing(Task::getStartTime));
                    deletableTaskAdapter.updateTasks(tasksOnDate);
                    fadeIn(singleTaskDeleteContainer);
                }
            } else {
                fadeOut(singleTaskDeleteContainer);
                Toast.makeText(getContext(), "На эту дату нет задач для удаления", Toast.LENGTH_SHORT).show();
                handleSubModeSwitch(DeleteSubMode.NONE);
            }
        });
    }

    private void hideAllOptionalViews() {
        if (getView() == null) return;
        fadeOut(editCalendarContainer);
        fadeOut(tvSelectDateMessage);
        fadeOut(tvNoTasksMessage);
        fadeOut(tasksContainer);
        fadeOut(buttonsContainer);
        fadeOut(deleteModeContainer);
        collapseView(addTaskExpandable);
    }

    private void updateDeleteSelectionVisibility() {
        boolean hasSelection = !datesForDeletion.isEmpty();
        if (tvSelectedDatesTitle.getVisibility() == View.VISIBLE && !hasSelection) {
            fadeOut(tvSelectedDatesTitle);
            fadeOut(rvSelectedDates);
        } else if (tvSelectedDatesTitle.getVisibility() == View.GONE && hasSelection) {
            fadeIn(tvSelectedDatesTitle);
            fadeIn(rvSelectedDates);
        }
    }

    private void expandView(final View v) {
        if (v == null || v.getVisibility() == View.VISIBLE) return;
        v.measure(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        final int targetHeight = v.getMeasuredHeight();
        v.getLayoutParams().height = 1;
        v.setVisibility(View.VISIBLE);
        ValueAnimator va = ValueAnimator.ofInt(1, targetHeight);
        va.addUpdateListener(animation -> {
            v.getLayoutParams().height = (int) animation.getAnimatedValue();
            v.requestLayout();
        });
        va.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                v.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            }
        });
        va.setDuration(300);
        va.start();
    }

    private void collapseView(final View v) {
        if (v == null || v.getVisibility() == View.GONE) return;
        final int initialHeight = v.getMeasuredHeight();
        ValueAnimator va = ValueAnimator.ofInt(initialHeight, 0);
        va.addUpdateListener(animation -> {
            v.getLayoutParams().height = (int) animation.getAnimatedValue();
            v.requestLayout();
        });
        va.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                v.setVisibility(View.GONE);
                v.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            }
        });
        va.setDuration(300);
        va.start();
    }

    public void showTimePicker(TextInputEditText editText) {
        if (getContext() == null) return;

        Calendar calendar = Calendar.getInstance();
        int currentHour = calendar.get(Calendar.HOUR_OF_DAY);
        int currentMinute = calendar.get(Calendar.MINUTE);

        MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                .setTheme(R.style.App_MaterialTimePicker_Light) // Используем ваш светлый стиль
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

    private void showContent() {
        if (getContext() == null || loadingProgressBar == null) return;
        fadeOut(loadingProgressBar, () -> {
            fadeIn(contentScrollView);
            if (!isInitialContentShown) {
                switchMode(btnEditDate);
                isInitialContentShown = true;
            }
        });
    }

    private void fadeIn(final View view) {
        if (view == null || view.getVisibility() == View.VISIBLE) return;
        view.setAlpha(0f);
        view.setVisibility(View.VISIBLE);
        view.animate().alpha(1f).setDuration(300).setListener(null);
    }

    private void fadeOut(final View view, final Runnable onEndAction) {
        if (view == null || view.getVisibility() == View.GONE) {
            if (onEndAction != null) onEndAction.run();
            return;
        }
        view.animate().alpha(0f).setDuration(300).setListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                view.setVisibility(View.GONE);
                if (onEndAction != null) onEndAction.run();
            }
        });
    }

    private void fadeOut(final View view) {
        fadeOut(view, null);
    }

    private void showDateEditLayout() {
        // ▼▼▼ ДОБАВЛЕНА ЭТА СТРОКА ▼▼▼
        fadeOut(tvSelectDateMessage); // Скрываем "Выберите дату..."
        // ▲▲▲

        if (selectedDate == null || currentPlannerId == null) return;
        DocumentReference dateRef = FirebaseFirestore.getInstance().collection("daily_tasks").document(currentPlannerId + "_" + selectedDate);
        dateRef.get().addOnCompleteListener(task -> {
            if (isAdded() && task.isSuccessful()) {
                DocumentSnapshot doc = task.getResult();
                editedTasks.clear();
                if (doc.exists()) {
                    List<Map<String, Object>> tasksMaps = (List<Map<String, Object>>) doc.get("tasks");
                    if (tasksMaps != null) {
                        for (Map<String, Object> map : tasksMaps) {
                            editedTasks.add(Task.fromMap(map));
                        }
                    }
                }
                editedTasks.sort(Comparator.comparing(Task::getStartTime));
                tasksAdapter.notifyDataSetChanged();

                if (editedTasks.isEmpty()) {
                    fadeIn(tvNoTasksMessage);
                    fadeIn(btnApplyTemplateCard);
                    fadeOut(tasksContainer);
                } else {
                    fadeOut(tvNoTasksMessage);
                    fadeOut(btnApplyTemplateCard);
                    fadeIn(tasksContainer);
                    rvTasksEdit.setVisibility(View.VISIBLE);
                }
                fadeIn(buttonsContainer);
            }
        });
    }
    @SuppressLint("ClickableViewAccessibility")
    private void setupClickAnimations(View view) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(150).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
                    break;
            }
            return false;
        });
    }

    private void animateActivation(MaterialCardView card, ImageView icon, TextView text) {
        if (getContext() == null) return;
        ValueAnimator cardAnimator = ValueAnimator.ofObject(new ArgbEvaluator(), ContextCompat.getColor(getContext(), android.R.color.white), ContextCompat.getColor(getContext(), R.color.tab_color_daily));
        cardAnimator.setDuration(300);
        cardAnimator.addUpdateListener(animator -> card.setCardBackgroundColor((int) animator.getAnimatedValue()));
        cardAnimator.start();
        ValueAnimator contentAnimator = ValueAnimator.ofObject(new ArgbEvaluator(), ContextCompat.getColor(getContext(), R.color.tab_color_daily), ContextCompat.getColor(getContext(), android.R.color.white));
        contentAnimator.setDuration(300);
        contentAnimator.addUpdateListener(animator -> {
            int color = (int) animator.getAnimatedValue();
            icon.setColorFilter(color);
            text.setTextColor(color);
        });
        contentAnimator.start();
    }

    private void animateDeactivation(MaterialCardView card, ImageView icon, TextView text) {
        if (getContext() == null) return;
        ValueAnimator cardAnimator = ValueAnimator.ofObject(new ArgbEvaluator(), ContextCompat.getColor(getContext(), R.color.tab_color_daily), ContextCompat.getColor(getContext(), android.R.color.white));
        cardAnimator.setDuration(300);
        cardAnimator.addUpdateListener(animator -> card.setCardBackgroundColor((int) animator.getAnimatedValue()));
        cardAnimator.start();
        ValueAnimator contentAnimator = ValueAnimator.ofObject(new ArgbEvaluator(), ContextCompat.getColor(getContext(), android.R.color.white), ContextCompat.getColor(getContext(), R.color.tab_color_daily));
        contentAnimator.setDuration(300);
        contentAnimator.addUpdateListener(animator -> {
            int color = (int) animator.getAnimatedValue();
            icon.setColorFilter(color);
            text.setTextColor(color);
        });
        contentAnimator.start();
    }

    private void loadPlannerId() {
        if (sharedViewModel == null) return;
        sharedViewModel.currentPlannerId.observe(getViewLifecycleOwner(), plannerId -> {
            if (plannerId != null) {
                currentPlannerId = plannerId;
                showContent();
            } else {
                sharedViewModel.dailyPlannerExists.observe(getViewLifecycleOwner(), exists -> {
                    if (exists != null && !exists && isAdded()) {
                        loadingProgressBar.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Ежедневник не найден", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

// EditDailyFragment.java

// EditDailyFragment.java

// EditDailyFragment.java

    private void applyTemplateToDate() {
        if (selectedDate == null || currentPlannerId == null) {
            Toast.makeText(getContext(), "Сначала выберите дату", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // 1. Загружаем ТЕКУЩИЙ ежедневник
        db.collection("daily_planners").document(currentPlannerId).get()
                .addOnSuccessListener(plannerDoc -> {
                    if (!isAdded() || !plannerDoc.exists()) return;

                    // 2. Ищем "привязанный" ID шаблона
                    DocumentReference templateRef = plannerDoc.getDocumentReference("template_id");

                    if (templateRef == null) {
                        Toast.makeText(getContext(), "К этому ежедневнику не привязан шаблон.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // 3. Загружаем "привязанный" шаблон
                    templateRef.get().addOnSuccessListener(templateDoc -> {
                        if (!isAdded() || !templateDoc.exists()) return;

                        // 4. Берем задачи из этого шаблона
                        List<Map<String, Object>> tasksToApplyMaps = (List<Map<String, Object>>) templateDoc.get("tasks");
                        if (tasksToApplyMaps == null) {
                            tasksToApplyMaps = new ArrayList<>();
                        }

                        // --- ОПТИМИСТИЧНОЕ ОБНОВЛЕНИЕ UI ---

                        List<Task> newTasks = new ArrayList<>();
                        for (Map<String, Object> map : tasksToApplyMaps) {
                            newTasks.add(Task.fromMap(map));
                        }
                        newTasks.sort(Comparator.comparing(Task::getStartTime));

                        // Скрываем все лишние сообщения и кнопку шаблона
                        if (tvNoTasksMessage != null) tvNoTasksMessage.setVisibility(View.GONE);
                        if (tvSelectDateMessage != null) tvSelectDateMessage.setVisibility(View.GONE);
                        if (btnApplyTemplateCard != null) btnApplyTemplateCard.setVisibility(View.GONE);

                        // Обновляем список задач
                        editedTasks.clear();
                        editedTasks.addAll(newTasks);
                        tasksAdapter.notifyDataSetChanged();

                        // Показываем контейнеры с задачами
                        fadeIn(tasksContainer);
                        rvTasksEdit.setVisibility(View.VISIBLE);
                        fadeIn(buttonsContainer);

                        // -------------------------------------

                        // 5. Сохраняем в Firestore
                        DocumentReference dateRef = db.collection("daily_tasks").document(currentPlannerId + "_" + selectedDate);
                        Map<String, Object> dateData = new HashMap<>();
                        dateData.put("planner_id", plannerDoc.getReference());
                        dateData.put("date", selectedDate);
                        dateData.put("tasks", tasksToApplyMaps);
                        dateData.put("updated_at", Calendar.getInstance().getTime());

                        dateRef.set(dateData, com.google.firebase.firestore.SetOptions.merge()).addOnSuccessListener(aVoid -> {
                            if (isAdded()) {
                                // УВЕДОМЛЕНИЕ УДАЛЕНО ПО ВАШЕЙ ПРОСЬБЕ

                                sharedViewModel.forceRefreshDailyData();
                                updateCalendarHighlights(); // Обновляем выделение в календаре
                            }
                        }).addOnFailureListener(e -> {
                            // Ошибку оставляем, это важно знать
                            if(isAdded()) Toast.makeText(getContext(), "Ошибка сохранения задач", Toast.LENGTH_SHORT).show();
                        });

                    }).addOnFailureListener(e -> {});

                }).addOnFailureListener(e -> {});
    }    private void updateCalendarHighlights() {
        if (allTaskDates != null && selectedDate != null) {
            // 1. Добавляем текущую дату в наш локальный список дат с задачами
            //    (даже если она там уже есть, Set<> справится)
            allTaskDates.add(selectedDate);
        }

        if (calendarView != null) {
            // 2. Передаем обновленный список в компонент календаря
            calendarView.setEventDates(allTaskDates);
            // 3. Даем команду немедленно перерисовать себя
            calendarView.updateCalendar();
        }
    }

    public class NormalTaskAdapter extends RecyclerView.Adapter<NormalTaskAdapter.ViewHolder> {
        private final List<Task> tasks;
        private final EditDailyFragment fragment;

        public NormalTaskAdapter(List<Task> tasks, EditDailyFragment fragment) {
            this.tasks = tasks;
            this.fragment = fragment;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.template_task_item, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Task task = tasks.get(position);

            holder.titleText.setText(task.getTitle());
            holder.timeText.setText(task.getTime());

            holder.deleteCross.setVisibility(View.GONE);
            holder.arrow.setVisibility(View.VISIBLE);
            holder.expandableLayout.setVisibility(View.GONE);
            holder.arrow.setRotation(0);

            // --- СЛУШАТЕЛЬ РАСКРЫТИЯ ---
            View.OnClickListener expandListener = v -> {
                boolean isExpanded = holder.expandableLayout.getVisibility() == View.VISIBLE;

                if (isExpanded) {
                    // Сворачиваем
                    collapseView(holder.expandableLayout);
                    holder.arrow.animate().rotation(0).setDuration(300).start();

                    // Убираем клавиатуру
                    if (getActivity() != null) {
                        InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (imm != null) imm.hideSoftInputFromWindow(holder.etTitle.getWindowToken(), 0);
                    }
                    holder.etTitle.clearFocus();
                } else {
                    // Раскрываем
                    holder.etTitle.setText(task.getTitle());
                    holder.etTaskTime.setText(task.getTime());

                    expandView(holder.expandableLayout);
                    holder.arrow.animate().rotation(180).setDuration(300).start();

                    // ▼▼▼ ВАЖНО: Запускаем скролл с задержкой, пока идет анимация ▼▼▼
                    holder.itemView.postDelayed(() -> {
                        fragment.scrollToShowView(holder.itemView);
                    }, 350); // 350мс (чуть больше длительности анимации 300мс)
                    // ▲▲▲
                }
            };

            holder.arrow.setOnClickListener(expandListener);
            holder.taskMainRow.setOnClickListener(expandListener);

            // --- TimePicker ---
            holder.etTaskTime.setFocusable(false);
            holder.etTaskTime.setClickable(true);
            holder.etTaskTime.setCursorVisible(false);
            holder.etTaskTime.setKeyListener(null);

            holder.etTaskTime.setOnClickListener(v -> {
                if (getActivity() != null) {
                    InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) imm.hideSoftInputFromWindow(holder.etTitle.getWindowToken(), 0);
                }
                holder.etTitle.clearFocus();
                fragment.showTimePicker(holder.etTaskTime);
            });

            // --- Enter и Focus ---
            holder.etTitle.setImeOptions(EditorInfo.IME_ACTION_DONE);
            holder.etTitle.setRawInputType(android.text.InputType.TYPE_CLASS_TEXT);

            holder.etTitle.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT) {
                    if (getActivity() != null) {
                        InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                    }
                    v.clearFocus();
                    return true;
                }
                return false;
            });

            // Если клавиатура открыта, подправляем скролл при фокусе
            holder.etTitle.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus && fragment.isKeyboardOpen) {
                    fragment.scrollToShowView(holder.itemView);
                }
            });

            // --- Кнопка Применить ---
            holder.btnApply.setOnClickListener(v -> {
                String newTitle = holder.etTitle.getText().toString().trim();
                String newTime = holder.etTaskTime.getText().toString().trim();

                if (!newTitle.isEmpty() && !newTime.isEmpty()) {
                    task.setTitle(newTitle);
                    task.setTime(newTime);

                    if (getActivity() != null) {
                        InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (imm != null) imm.hideSoftInputFromWindow(holder.etTitle.getWindowToken(), 0);
                    }
                    holder.etTitle.clearFocus();

                    // Сворачиваем после сохранения
                    collapseView(holder.expandableLayout);
                    holder.arrow.animate().rotation(0).setDuration(300).start();

                    fragment.editedTasks.sort(Comparator.comparing(Task::getStartTime));
                    notifyDataSetChanged();

                    fragment.saveChangesToFirestore();
                    Toast.makeText(getContext(), "Изменения сохранены", Toast.LENGTH_SHORT).show();
                }
            });
        }

        @Override
        public int getItemCount() { return tasks.size(); }

        public class ViewHolder extends RecyclerView.ViewHolder {
            TextView titleText, timeText;
            ImageView deleteCross, arrow;
            LinearLayout expandableLayout;
            TextInputEditText etTitle, etTaskTime;
            Button btnApply;
            LinearLayout taskMainRow;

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
    }}