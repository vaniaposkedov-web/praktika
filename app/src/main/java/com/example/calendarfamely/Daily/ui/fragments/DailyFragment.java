package com.example.calendarfamely.Daily.ui.fragments;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.viewpager2.widget.ViewPager2;

import com.example.calendarfamely.UserActivityLogger;
import com.example.calendarfamely.wishmap.WishListFragment;
import com.example.calendarfamely.MyApplication;
import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.example.calendarfamely.Daily.ui.adapters.DailyMonthPagerAdapter;
import com.example.calendarfamely.Daily.ui.adapters.DailyTaskAdapter;
import com.example.calendarfamely.Daily.ui.adapters.Task;
import com.example.calendarfamely.Daily.ui.views.DailyCalendarView;
import com.example.calendarfamely.wishmap.ViewWishMapFragment;
import com.example.calendarfamely.wishmap.WishMapFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class DailyFragment extends Fragment implements DailyTaskAdapter.OnTaskCompletedListener, DailyCalendarInteractionListener {

    private static final String TAG = "DailyFragment";

    private static class SubGoal {
        String docId;
        String date;
        String text;
        boolean isCompleted;
        SubGoal(String docId, String date, String text, boolean isCompleted) {
            this.docId = docId;
            this.date = date; this.text = text; this.isCompleted = isCompleted;
        }
    }

    private static class MainGoalData {
        String docId;
        String text;
        boolean isCompleted;
        List<SubGoal> relatedSubGoals;
        MainGoalData(String docId, String text, boolean isCompleted, List<SubGoal> relatedSubGoals) {
            this.docId = docId;
            this.text = text;
            this.isCompleted = isCompleted;
            this.relatedSubGoals = relatedSubGoals;
        }
    }

    private ViewPager2 calendarViewPager;
    private DailyMonthPagerAdapter calendarPagerAdapter;

    private TextView monthYearText;
    private ImageView monthBackgroundImage;
    private ImageView prevMonthButton, nextMonthButton;

    private Calendar currentDisplayedDate = Calendar.getInstance();
    private Calendar currentSelectedDate = Calendar.getInstance();

    private MaterialCardView settingsCreateCard, settingsEditCard, settingsDeleteCard;
    private CardView searchCard;
    private LinearLayout createGoalLayout, displayGoalLayout, tasksContainer;
    private TextView displayGoalText, tvNoTasks;
    private RecyclerView recyclerTasks;
    private DailyTaskAdapter tasksAdapter;
    private List<Task> dailyTasks = new ArrayList<>();
    private String currentPlannerId;

    private CardView subGoalDisplayCard;
    private TextView subGoalDisplayText;
    private MaterialCardView mainGoalDisplayCard;
    private TextView mainGoalDisplayText;
    private MaterialButton btnCompleteMainGoal;

    private Map<String, SubGoal> activeSubGoalsMap = new HashMap<>();
    private Map<String, MainGoalData> activeMainGoalsMap = new HashMap<>();

    private SharedViewModel sharedViewModel;
    private SwipeRefreshLayout swipeRefreshLayout;

    private final SimpleDateFormat fullDateFormatter = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    private static final String[] MONTHS_CAPITALIZED = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_daily, container, false);
        initializeViews(view);
        setupHeaderListeners();
        setupClickListeners();
        return view;
    }

    private void initializeViews(View view) {
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_layout);
        calendarViewPager = view.findViewById(R.id.daily_calendar_view_pager);
        monthYearText = view.findViewById(R.id.month_year_text);
        monthBackgroundImage = view.findViewById(R.id.month_background_image);
        prevMonthButton = view.findViewById(R.id.prev_month_button);
        nextMonthButton = view.findViewById(R.id.next_month_button);

        if (monthBackgroundImage != null) monthBackgroundImage.setImageDrawable(null);

        settingsCreateCard = view.findViewById(R.id.settings_create_card);
        settingsEditCard = view.findViewById(R.id.settings_edit_card);
        settingsDeleteCard = view.findViewById(R.id.settings_delete_card);
        tasksContainer = view.findViewById(R.id.tasks_container);
        recyclerTasks = view.findViewById(R.id.recycler_tasks);
        tvNoTasks = view.findViewById(R.id.tv_no_tasks);
        searchCard = view.findViewById(R.id.search_card);
        createGoalLayout = view.findViewById(R.id.create_goal_layout);
        displayGoalLayout = view.findViewById(R.id.display_goal_layout);
        displayGoalText = view.findViewById(R.id.display_goal_text);
        subGoalDisplayCard = view.findViewById(R.id.sub_goal_display_card);
        subGoalDisplayText = view.findViewById(R.id.sub_goal_display_text);
        mainGoalDisplayCard = view.findViewById(R.id.main_goal_display_card);
        mainGoalDisplayText = view.findViewById(R.id.main_goal_display_text);
        btnCompleteMainGoal = view.findViewById(R.id.btn_complete_main_goal);

        recyclerTasks.setLayoutManager(new LinearLayoutManager(getContext()));
        tasksAdapter = new DailyTaskAdapter(this);
        recyclerTasks.setAdapter(tasksAdapter);
    }

    private void setupHeaderListeners(){
        prevMonthButton.setOnClickListener(v -> {
            changeMonth(-1);
        });

        nextMonthButton.setOnClickListener(v -> {
            changeMonth(1);
        });
    }

    private void setupClickListeners(){
        settingsCreateCard.setOnClickListener(v -> navigateToFragment(new SettingsFragment()));
        settingsEditCard.setOnClickListener(v -> navigateToFragment(new EditDailyFragment()));
        settingsDeleteCard.setOnClickListener(v -> deleteUserDailyPlanners());
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        MyApplication myApp = (MyApplication) requireActivity().getApplication();
        sharedViewModel = myApp.sharedViewModel;

        if (getContext() != null) {
            swipeRefreshLayout.setColorSchemeResources(R.color.tab_color_daily);
        }

        setupCalendarViewPager();
        updateCalendarHeader(currentDisplayedDate);
        sharedViewModel.setSelectedDate(currentSelectedDate);
        loadWishMapDataForCalendar();

        swipeRefreshLayout.setOnRefreshListener(() -> {
            sharedViewModel.forceRefreshDailyData();
            loadWishMapDataForCalendar();
        });

        checkWishMapState();
        observeViewModel();
        showTasksForDate();
    }

    private void setupCalendarViewPager() {
        calendarPagerAdapter = new DailyMonthPagerAdapter(this);
        calendarViewPager.setAdapter(calendarPagerAdapter);
        calendarViewPager.setCurrentItem(DailyMonthPagerAdapter.START_POSITION, false);
        calendarViewPager.setOffscreenPageLimit(2);

        RecyclerView calendarRecyclerView = (RecyclerView) calendarViewPager.getChildAt(0);
        calendarRecyclerView.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
                boolean canScrollHorizontally = rv.canScrollHorizontally(1) || rv.canScrollHorizontally(-1);
                int action = e.getAction();
                switch (action) {
                    case MotionEvent.ACTION_DOWN:
                        if (canScrollHorizontally) {
                            rv.getParent().requestDisallowInterceptTouchEvent(true);
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        rv.getParent().requestDisallowInterceptTouchEvent(false);
                        break;
                }
                return false;
            }
            @Override
            public void onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {}
            @Override
            public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {}
        });

        calendarViewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                Calendar newDate = Calendar.getInstance();
                newDate.add(Calendar.MONTH, position - DailyMonthPagerAdapter.START_POSITION);
                currentDisplayedDate = newDate;
                updateCalendarHeader(currentDisplayedDate);
            }
        });
    }

    private void changeMonth(int monthOffset) {
        int currentItem = calendarViewPager.getCurrentItem();
        calendarViewPager.setCurrentItem(currentItem + monthOffset, true);
    }

    private void updateCalendarHeader(Calendar date) {
        if (getContext() == null || monthYearText == null || monthBackgroundImage == null) return;
        String monthName = getMonthName(date.get(Calendar.MONTH));
        String year = String.valueOf(date.get(Calendar.YEAR));
        monthYearText.setText(monthName + " " + year);
        monthBackgroundImage.setImageDrawable(null);
        monthBackgroundImage.setBackgroundColor(getResources().getColor(R.color.tab_color_daily, null));
    }

    private String getMonthName(int monthIndex) {
        return MONTHS_CAPITALIZED[monthIndex];
    }

    private void observeViewModel() {
        sharedViewModel.isLoading.observe(getViewLifecycleOwner(), isLoading -> {
            if (isLoading != null && !isLoading) {
                if (swipeRefreshLayout.isRefreshing()) {
                    swipeRefreshLayout.setRefreshing(false);
                }
            }
        });

        sharedViewModel.dailyPlannerExists.observe(getViewLifecycleOwner(), exists -> {
            if (exists != null && isAdded()) {
                settingsCreateCard.setVisibility(exists ? View.GONE : View.VISIBLE);
                settingsEditCard.setVisibility(exists ? View.VISIBLE : View.GONE);
                settingsDeleteCard.setVisibility(exists ? View.VISIBLE : View.GONE);
                if (!exists) {
                    tasksContainer.setVisibility(View.GONE);
                    sharedViewModel.setAllTaskDates(new HashSet<>());
                }
            }
        });

        sharedViewModel.currentPlannerId.observe(getViewLifecycleOwner(), plannerId -> {
            this.currentPlannerId = plannerId;
            if (isAdded()) {
                showTasksForDate();
            }
        });

        sharedViewModel.wishMapCreatedEvent.observe(getViewLifecycleOwner(), created -> {
            if (created != null && created) {
                checkWishMapState();
                loadWishMapDataForCalendar();
                sharedViewModel.wishMapCreatedEvent.setValue(false);
            }
        });
        sharedViewModel.wishMapDeletedEvent.observe(getViewLifecycleOwner(), deleted -> {
            if (deleted != null && deleted && isAdded()) {
                checkWishMapState();
                loadWishMapDataForCalendar();
                sharedViewModel.wishMapDeletedEvent.setValue(false);
            }
        });
        sharedViewModel.shouldRefreshWishMapData.observe(getViewLifecycleOwner(), shouldRefresh -> {
            if (shouldRefresh != null && shouldRefresh) {
                checkWishMapState();
                loadWishMapDataForCalendar();
                sharedViewModel.shouldRefreshWishMapData.setValue(false);
            }
        });
        sharedViewModel.subGoalsAddedEvent.observe(getViewLifecycleOwner(), added -> {
            if (added != null && added) {
                loadWishMapDataForCalendar();
                sharedViewModel.subGoalsAddedEvent.setValue(false);
            }
        });
    }

    private void navigateToFragment(Fragment fragment) {
        if (getActivity() != null) {
            getActivity().getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit();
        }
    }

    private void deleteUserDailyPlanners() {
        String plannerIdToDelete = sharedViewModel.currentPlannerId.getValue();
        if (plannerIdToDelete == null) {
            Toast.makeText(getContext(), "Ошибка: ежедневник не найден.", Toast.LENGTH_SHORT).show();
            return;
        }
        sharedViewModel.isLoading.setValue(true);
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference plannerRef = db.collection("daily_planners").document(plannerIdToDelete);
        db.collection("daily_tasks")
                .whereEqualTo("planner_id", plannerRef)
                .get()
                .addOnSuccessListener(tasksSnap -> {
                    WriteBatch batch = db.batch();
                    for (QueryDocumentSnapshot taskDoc : tasksSnap) {
                        batch.delete(taskDoc.getReference());
                    }
                    batch.commit().addOnCompleteListener(task -> {
                        plannerRef.delete().addOnCompleteListener(deletePlannerTask -> {
                            if (isAdded()) {
                                if (deletePlannerTask.isSuccessful()) {
                                    Toast.makeText(getContext(), "Ежедневник удален.", Toast.LENGTH_SHORT).show();
                                    sharedViewModel.forceRefreshDailyData();
                                } else {
                                    Toast.makeText(getContext(), "Ошибка при удалении ежедневника.", Toast.LENGTH_SHORT).show();
                                    sharedViewModel.isLoading.setValue(false);
                                }
                            }
                        });
                    });
                })
                .addOnFailureListener(e -> {
                    if(isAdded()) {
                        Toast.makeText(getContext(), "Ошибка при поиске задач для удаления.", Toast.LENGTH_SHORT).show();
                        sharedViewModel.isLoading.setValue(false);
                    }
                });
    }

    private void showTasksForDate() {
        String selectedDateString = fullDateFormatter.format(currentSelectedDate.getTime());
        if (currentPlannerId == null) {
            tasksContainer.setVisibility(View.GONE);
            return;
        }
        if (sharedViewModel.dailyPlannerExists.getValue() != null && sharedViewModel.dailyPlannerExists.getValue()) {
            tasksContainer.setVisibility(View.VISIBLE);
        }
        DocumentReference dateRef = FirebaseFirestore.getInstance().collection("daily_tasks").document(currentPlannerId + "_" + selectedDateString);
        dateRef.get().addOnCompleteListener(task -> {
            if (isAdded() && task.isSuccessful()) {
                DocumentSnapshot doc = task.getResult();
                dailyTasks.clear();
                if (doc.exists()) {
                    List<Map<String, Object>> maps = (List<Map<String, Object>>) doc.get("tasks");
                    if (maps != null) {
                        for (Map<String, Object> map : maps) {
                            Task currentTask = Task.fromMap(map);
                            dailyTasks.add(currentTask);
                        }
                    }
                }

                dailyTasks.sort((t1, t2) -> {
                    if (t1.isCompleted() == t2.isCompleted()) return 0;
                    return t1.isCompleted() ? 1 : -1;
                });

                tasksAdapter.updateTasks(dailyTasks);

                boolean isGoalCardVisible = (mainGoalDisplayCard.getVisibility() == View.VISIBLE) ||
                        (subGoalDisplayCard.getVisibility() == View.VISIBLE);

                if (dailyTasks.isEmpty()) {
                    recyclerTasks.setVisibility(View.GONE);
                    if (isGoalCardVisible) {
                        tvNoTasks.setVisibility(View.GONE);
                    } else {
                        tvNoTasks.setVisibility(View.VISIBLE);
                    }
                } else {
                    recyclerTasks.setVisibility(View.VISIBLE);
                    tvNoTasks.setVisibility(View.GONE);
                }
            }
        });
    }

    @Override
    public void onTaskCompleted(Task task, String emotionResourceName) {
        int taskIndex = dailyTasks.indexOf(task);
        if (taskIndex != -1) {
            dailyTasks.get(taskIndex).setCompleted(true);
            dailyTasks.sort((t1, t2) -> {
                if (t1.isCompleted() == t2.isCompleted()) return 0;
                return t1.isCompleted() ? 1 : -1;
            });
            tasksAdapter.updateTasks(dailyTasks);
        }

        String selectedDateString = fullDateFormatter.format(currentSelectedDate.getTime());
        if (currentPlannerId == null) return;
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference dateRef = db.collection("daily_tasks").document(currentPlannerId + "_" + selectedDateString);

        Map<String, Object> taskToAdd = new HashMap<>();
        taskToAdd.put("title", task.getTitle());
        taskToAdd.put("time", task.getTime());
        taskToAdd.put("completed", true);
        taskToAdd.put("emotion", emotionResourceName);
        taskToAdd.put("completedAt", new Date());

        db.runTransaction(transaction -> {
            DocumentSnapshot snapshot = transaction.get(dateRef);
            List<Map<String, Object>> tasks = (List<Map<String, Object>>) snapshot.get("tasks");
            if (tasks != null) {
                tasks.removeIf(t -> task.getTitle().equals(t.get("title")) && task.getTime().equals(t.get("time")));
                tasks.add(taskToAdd);
                transaction.update(dateRef, "tasks", tasks);
            }
            return null;
        }).addOnSuccessListener(aVoid -> {
            Toast.makeText(getContext(), "Задача \"" + task.getTitle() + "\" завершена!", Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e -> {
            Toast.makeText(getContext(), "Не удалось обновить задачу.", Toast.LENGTH_SHORT).show();
            if (taskIndex != -1) {
                dailyTasks.get(taskIndex).setCompleted(false);
                tasksAdapter.updateTasks(dailyTasks);
            }
        });
    }

    private void checkWishMapState() {
        createGoalLayout.setVisibility(View.GONE);
        displayGoalLayout.setVisibility(View.VISIBLE);
        displayGoalText.setText("Мои цели");

        searchCard.setOnClickListener(v -> {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) return;

            // Блокируем повторные нажатия, если нужно, или показываем мини-лоадер
            // Но для простоты делаем проверку:

            FirebaseFirestore.getInstance()
                    .collection("wish_family")
                    .document(user.getUid())
                    .collection("wish_maps")
                    .limit(1) // Нам достаточно узнать, есть ли хотя бы один документ
                    .get()
                    .addOnSuccessListener(snapshots -> {
                        if (getActivity() == null) return;

                        Fragment targetFragment;

                        // Если список НЕ пуст -> идем в список целей
                        if (!snapshots.isEmpty()) {
                            targetFragment = new WishListFragment();
                        }
                        // Если список пуст -> идем сразу на создание
                        else {
                            targetFragment = new WishMapFragment();
                        }

                        getActivity().getSupportFragmentManager().beginTransaction()
                                .setCustomAnimations(
                                        R.anim.nav_deep_enter,
                                        R.anim.nav_deep_exit,
                                        R.anim.nav_deep_pop_enter,
                                        R.anim.nav_deep_pop_exit
                                )
                                .replace(R.id.fragment_container, targetFragment)
                                .addToBackStack(null)
                                .commit();
                    })
                    .addOnFailureListener(e -> {
                        // В случае ошибки (например, нет интернета) лучше открыть список,
                        // там покажется ошибка или пустой экран
                        if (getActivity() != null) {
                            Toast.makeText(getContext(), "Ошибка проверки данных", Toast.LENGTH_SHORT).show();
                            getActivity().getSupportFragmentManager().beginTransaction()
                                    .replace(R.id.fragment_container, new WishListFragment())
                                    .addToBackStack(null)
                                    .commit();
                        }
                    });
        });
    }
    // --- ОБНОВЛЕННЫЙ МЕТОД ЗАГРУЗКИ ДАННЫХ КАЛЕНДАРЯ ---
    private void loadWishMapDataForCalendar() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("wish_family")
                .document(currentUser.getUid())
                .collection("wish_maps")
                .whereEqualTo("isActive", true)
                .get()
                .addOnCompleteListener(task -> {
                    if (isAdded() && task.isSuccessful() && task.getResult() != null) {

                        Set<String> completedDates = new HashSet<>();
                        Set<String> incompleteDates = new HashSet<>();
                        Map<String, List<Boolean>> mainGoalsStatusMap = new HashMap<>();

                        activeSubGoalsMap.clear();
                        activeMainGoalsMap.clear();

                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            String docId = doc.getId();
                            String mainDate = doc.getString("mainGoalDate");
                            String mainText = doc.getString("mainGoalText");

                            Boolean isMainCompleted = doc.getBoolean("isCompleted");
                            if (isMainCompleted == null) isMainCompleted = false;

                            if (!isMainCompleted) {
                                Boolean mainGoalCompletedFlag = doc.getBoolean("mainGoalCompleted");
                                if (mainGoalCompletedFlag != null && mainGoalCompletedFlag) {
                                    isMainCompleted = true;
                                }
                            }

                            // --- КЛЮЧЕВОЕ ИЗМЕНЕНИЕ: Если цель выполнена, пропускаем её ---
                            // Это уберет звезды из календаря для выполненных целей
                            if (isMainCompleted) {
                                continue;
                            }
                            // -------------------------------------------------------------

                            List<Map<String, Object>> subGoalsList = (List<Map<String, Object>>) doc.get("subGoals");
                            List<SubGoal> docSubGoals = new ArrayList<>();

                            if (subGoalsList != null) {
                                for (Map<String, Object> sgMap : subGoalsList) {
                                    String date = (String) sgMap.get("date");
                                    String text = (String) sgMap.get("text");
                                    Boolean completed = (Boolean) sgMap.get("completed");
                                    if (completed == null) completed = false;

                                    SubGoal sg = new SubGoal(docId, date, text, completed);
                                    docSubGoals.add(sg);
                                    activeSubGoalsMap.put(date, sg);

                                    if (completed) completedDates.add(date);
                                    else incompleteDates.add(date);
                                }
                            }

                            if (mainDate != null) {
                                MainGoalData mgData = new MainGoalData(docId, mainText, isMainCompleted, docSubGoals);
                                activeMainGoalsMap.put(mainDate, mgData);

                                if (!mainGoalsStatusMap.containsKey(mainDate)) {
                                    mainGoalsStatusMap.put(mainDate, new ArrayList<>());
                                }
                                mainGoalsStatusMap.get(mainDate).add(isMainCompleted);
                            }
                        }

                        sharedViewModel.setWishMapData(
                                mainGoalsStatusMap,
                                incompleteDates,
                                completedDates
                        );

                        if (currentSelectedDate != null) {
                            String selectedDateString = fullDateFormatter.format(currentSelectedDate.getTime());
                            showSubGoalForDate(selectedDateString);
                            showMainGoalForDate(selectedDateString);
                        }
                    }
                });
    }

    private void showSubGoalForDate(String date) {
        if (activeSubGoalsMap.containsKey(date)) {
            SubGoal currentSubGoal = activeSubGoalsMap.get(date);
            subGoalDisplayCard.setVisibility(View.VISIBLE);
            subGoalDisplayText.setText(currentSubGoal.text);

            MaterialButton btn = subGoalDisplayCard.findViewById(R.id.btn_complete_sub_goal);
            if (btn != null) {
                boolean canComplete = !currentSubGoal.isCompleted && !isDateInFuture(date);
                btn.setVisibility(canComplete ? View.VISIBLE : View.GONE);
                btn.setOnClickListener(v -> animateStarToGoal(date, currentSubGoal.docId));
            }
        } else {
            subGoalDisplayCard.setVisibility(View.GONE);
        }
    }

    private void showMainGoalForDate(String date) {
        if (activeMainGoalsMap.containsKey(date)) {
            MainGoalData mgData = activeMainGoalsMap.get(date);

            if (mgData.isCompleted) {
                mainGoalDisplayCard.setVisibility(View.GONE);
                return;
            }

            mainGoalDisplayCard.setVisibility(View.VISIBLE);
            mainGoalDisplayText.setText(mgData.text);

            if (!isDateInFuture(date)) {
                boolean allSubGoalsDone = true;
                for (SubGoal sg : mgData.relatedSubGoals) {
                    if (!sg.isCompleted) { allSubGoalsDone = false; break; }
                }

                if (allSubGoalsDone) {
                    btnCompleteMainGoal.setVisibility(View.VISIBLE);
                    btnCompleteMainGoal.setEnabled(true);
                    btnCompleteMainGoal.setText("Закрыть");
                    btnCompleteMainGoal.setOnClickListener(v -> animateMainGoalToHeader(date, mgData.docId));
                } else {
                    mainGoalDisplayText.setText(mgData.text);
                    btnCompleteMainGoal.setVisibility(View.VISIBLE);
                    btnCompleteMainGoal.setEnabled(false);
                    btnCompleteMainGoal.setText("Этапы не закрыты");
                }
            } else {
                btnCompleteMainGoal.setVisibility(View.GONE);
            }
        } else {
            mainGoalDisplayCard.setVisibility(View.GONE);
        }
    }

    private ImageView findStarInViewPager(String dateKey, boolean isMainGoal) {
        if (getChildFragmentManager() == null || calendarViewPager == null) return null;
        Fragment currentFragment = getChildFragmentManager().findFragmentByTag("f" + calendarViewPager.getCurrentItem());

        if (currentFragment instanceof DailyMonthFragment) {
            DailyMonthFragment monthFragment = (DailyMonthFragment) currentFragment;
            View fragmentView = monthFragment.getView();
            if (fragmentView != null) {
                DailyCalendarView cv = fragmentView.findViewById(R.id.daily_calendar_view_page);
                if (cv != null) {
                    if (isMainGoal) {
                        return cv.findMainGoalStarForDate(dateKey);
                    } else {
                        return cv.findSubGoalStarForDate(dateKey);
                    }
                }
            }
        }
        return null;
    }

    private void animateMainGoalToHeader(String dateKey, String docId) {
        ImageView starInCalendar = findStarInViewPager(dateKey, true);
        if (starInCalendar == null || getActivity() == null || getContext() == null) {
            closeMainGoalInFirebase_NEW(docId);
            return;
        }
        final ImageView flyingStar = new ImageView(getContext());
        flyingStar.setImageResource(R.drawable.ic_star);
        flyingStar.setLayoutParams(new ViewGroup.LayoutParams(starInCalendar.getWidth(), starInCalendar.getHeight()));
        int[] startLocation = new int[2];
        starInCalendar.getLocationOnScreen(startLocation);
        int[] endLocation = new int[2];
        searchCard.getLocationOnScreen(endLocation);
        int endX = endLocation[0] + searchCard.getWidth() / 2 - starInCalendar.getWidth() / 2;
        int endY = endLocation[1] + searchCard.getHeight() / 2 - starInCalendar.getHeight() / 2;
        ViewGroup rootView = (ViewGroup) getActivity().getWindow().getDecorView().findViewById(android.R.id.content);
        rootView.addView(flyingStar);
        flyingStar.setX(startLocation[0]);
        flyingStar.setY(startLocation[1]);
        starInCalendar.setVisibility(View.INVISIBLE);
        ObjectAnimator animX = ObjectAnimator.ofFloat(flyingStar, "translationX", startLocation[0], endX);
        ObjectAnimator animY = ObjectAnimator.ofFloat(flyingStar, "translationY", startLocation[1], endY);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(flyingStar, "scaleX", 1f, 0.1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(flyingStar, "scaleY", 1f, 0.1f);
        AnimatorSet animSet = new AnimatorSet();
        animSet.playTogether(animX, animY, scaleX, scaleY);
        animSet.setDuration(800);
        animSet.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (rootView != null) {
                    rootView.removeView(flyingStar);
                }
                closeMainGoalInFirebase_NEW(docId);
            }
        });
        animSet.start();
    }

    private void closeMainGoalInFirebase_NEW(String docId) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        FirebaseFirestore.getInstance()
                .collection("wish_family")
                .document(user.getUid())
                .collection("wish_maps")
                .document(docId)
                .update("isCompleted", true, "mainGoalCompleted", true)
                .addOnSuccessListener(a -> {
                    Toast.makeText(getContext(), "Цель достигнута!", Toast.LENGTH_SHORT).show();
                    loadWishMapDataForCalendar();
                    UserActivityLogger.logActivity(user.getUid(), UserActivityLogger.LOG_TYPE_WISH, "Главная цель выполнена! (ID: " + docId + ")");
                });
    }

    private boolean isDateInFuture(String dateStr) {
        try {
            Date date = fullDateFormatter.parse(dateStr);
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);
            return date.after(today.getTime());
        } catch (Exception e) {
            return false;
        }
    }

    private void animateStarToGoal(String dateKey, String docId) {
        ImageView starInCalendar = findStarInViewPager(dateKey, false);
        if (starInCalendar == null || getActivity() == null || getContext() == null) {
            updateSubGoalInFirebase(dateKey, docId);
            return;
        }
        final ImageView flyingStar = new ImageView(getContext());
        flyingStar.setImageResource(R.drawable.ic_star_small);
        flyingStar.setLayoutParams(new ViewGroup.LayoutParams(starInCalendar.getWidth(), starInCalendar.getHeight()));
        int[] startLocation = new int[2];
        starInCalendar.getLocationOnScreen(startLocation);
        int[] endLocation = new int[2];
        searchCard.getLocationOnScreen(endLocation);
        int endX = endLocation[0] + searchCard.getWidth() / 2 - starInCalendar.getWidth() / 2;
        int endY = endLocation[1] + searchCard.getHeight() / 2 - starInCalendar.getHeight() / 2;
        ViewGroup rootView = (ViewGroup) getActivity().getWindow().getDecorView().findViewById(android.R.id.content);
        rootView.addView(flyingStar);
        flyingStar.setX(startLocation[0]);
        flyingStar.setY(startLocation[1]);
        ObjectAnimator animX = ObjectAnimator.ofFloat(flyingStar, "translationX", startLocation[0], endX);
        ObjectAnimator animY = ObjectAnimator.ofFloat(flyingStar, "translationY", startLocation[1], endY);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(flyingStar, "scaleX", 1f, 0.1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(flyingStar, "scaleY", 1f, 0.1f);
        AnimatorSet animSet = new AnimatorSet();
        animSet.playTogether(animX, animY, scaleX, scaleY);
        animSet.setDuration(800);
        animSet.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (rootView != null) {
                    rootView.removeView(flyingStar);
                }
                updateSubGoalInFirebase(dateKey, docId);
            }
        });
        animSet.start();
    }

    private void updateSubGoalInFirebase(String dateKey, String docId) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference docRef = db.collection("wish_family")
                .document(user.getUid())
                .collection("wish_maps")
                .document(docId);

        docRef.get().addOnSuccessListener(snapshot -> {
            if (!snapshot.exists()) return;
            List<Map<String, Object>> subGoals = (List<Map<String, Object>>) snapshot.get("subGoals");
            if (subGoals != null) {
                boolean changed = false;
                for (Map<String, Object> sg : subGoals) {
                    if (dateKey.equals(sg.get("date"))) {
                        sg.put("completed", true);
                        changed = true;
                        break;
                    }
                }
                if (changed) {
                    docRef.update("subGoals", subGoals)
                            .addOnSuccessListener(a -> {
                                Toast.makeText(getContext(), "Подцель выполнена!", Toast.LENGTH_SHORT).show();
                                loadWishMapDataForCalendar();
                                UserActivityLogger.logActivity(user.getUid(), UserActivityLogger.LOG_TYPE_WISH, "Выполнена подцель (карта " + docId + ")");
                            })
                            .addOnFailureListener(e -> Toast.makeText(getContext(), "Ошибка обновления.", Toast.LENGTH_SHORT).show());
                }
            }
        });
    }

    @Override
    public Calendar getCurrentSelectedDate() {
        return this.currentSelectedDate;
    }

    @Override
    public void onDateChanged(Calendar newDate) {
        currentSelectedDate = (Calendar) newDate.clone();
        sharedViewModel.setSelectedDate(currentSelectedDate);
        String selectedDateString = fullDateFormatter.format(currentSelectedDate.getTime());
        showTasksForDate();
        showSubGoalForDate(selectedDateString);
        showMainGoalForDate(selectedDateString);
    }
}