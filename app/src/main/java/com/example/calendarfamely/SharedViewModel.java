package com.example.calendarfamely;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.calendarfamely.Daily.ui.adapters.Task;
import com.example.calendarfamely.events.ui.view.CustomCalendarView;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class SharedViewModel extends ViewModel {

    private static final String TAG = "SharedViewModel";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainThreadHandler = new Handler(Looper.getMainLooper());

    private final MutableLiveData<List<String>> _calendarHeaderUrls = new MutableLiveData<>();
    public final LiveData<List<String>> calendarHeaderUrls = _calendarHeaderUrls;
    public final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    public final MutableLiveData<Boolean> wishMapDeletedEvent = new MutableLiveData<>();
    public final MutableLiveData<Boolean> wishMapCreatedEvent = new MutableLiveData<>();
    public final MutableLiveData<Boolean> shouldRefreshWishMapData = new MutableLiveData<>();
    public final MutableLiveData<Boolean> subGoalsAddedEvent = new MutableLiveData<>();
    public final MutableLiveData<Boolean> calendarSettingsChanged = new MutableLiveData<>();

    public final MutableLiveData<String> currentPlannerId = new MutableLiveData<>(null);
    public final MutableLiveData<Set<String>> allTaskDates = new MutableLiveData<>(new HashSet<>());
    public final MutableLiveData<Boolean> dailyPlannerExists = new MutableLiveData<>(false);
    public final MutableLiveData<Boolean> isAvatarLoading = new MutableLiveData<>(false);

    private final MutableLiveData<Map<String, Set<CustomCalendarView.CalendarMarker>>> eventMarkers = new MutableLiveData<>();
    private final MutableLiveData<Calendar> selectedDate = new MutableLiveData<>();

    private final MutableLiveData<HighlightTarget> highlightRequest = new MutableLiveData<>(HighlightTarget.NONE);
    private final MutableLiveData<Boolean> highlightEmotionWidget = new MutableLiveData<>(false);

    // --- User Status ---
    private final MutableLiveData<Boolean> isChildAccount = new MutableLiveData<>(false);
    public final MutableLiveData<String> userAvatarUrl = new MutableLiveData<>();
    private ListenerRegistration userListener;
    private final MutableLiveData<Boolean> navigateToCalendar = new MutableLiveData<>(false);

    // --- ДАННЫЕ WISH MAP (ИСПРАВЛЕНО) ---
    // Ключ: Дата, Значение: Список статусов (true=выполнена)
    public MutableLiveData<Map<String, List<Boolean>>> mainGoalsMap = new MutableLiveData<>(new HashMap<>());

    public MutableLiveData<HashSet<String>> incompleteSubGoalDates = new MutableLiveData<>(new HashSet<>());
    public MutableLiveData<HashSet<String>> completedSubGoalDates = new MutableLiveData<>(new HashSet<>());

    // Метод установки данных
    public void setWishMapData(Map<String, List<Boolean>> mainGoals,
                               Set<String> incomplete,
                               Set<String> completed) {
        mainGoalsMap.setValue(mainGoals != null ? mainGoals : new HashMap<>());
        incompleteSubGoalDates.setValue(new HashSet<>(incomplete));
        completedSubGoalDates.setValue(new HashSet<>(completed));
    }

    // --- Методы User Role ---
    public LiveData<Boolean> isChildAccount() {
        return isChildAccount;
    }

    public void clearUserRole() {
        isChildAccount.setValue(false);
        userAvatarUrl.setValue(null);
        if (userListener != null) {
            userListener.remove();
            userListener = null;
        }
    }

    private void startUserDataListener() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            isChildAccount.postValue(false);
            return;
        }
        if (userListener != null) {
            userListener.remove();
        }
        userListener = FirebaseFirestore.getInstance().collection("users_family").document(currentUser.getUid())
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Error listening to user data", e);
                        return;
                    }
                    if (snapshot != null && snapshot.exists()) {
                        Boolean isChild = snapshot.getBoolean("isChild");
                        isChildAccount.postValue(isChild != null && isChild);
                        String photoUrl = snapshot.getString("photoUrl");
                        userAvatarUrl.postValue(photoUrl);
                    }
                });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (userListener != null) {
            userListener.remove();
        }
    }

    // --- Геттеры/Сеттеры ---
    public LiveData<HighlightTarget> getHighlightRequest() { return highlightRequest; }
    public void requestHighlight(HighlightTarget target) { highlightRequest.setValue(target); }
    public void clearHighlightRequest() { highlightRequest.setValue(HighlightTarget.NONE); }
    public void setSelectedDate(Calendar date) { selectedDate.setValue(date); }
    public LiveData<Calendar> getSelectedDate() { return selectedDate; }
    public LiveData<Map<String, Set<CustomCalendarView.CalendarMarker>>> getEventMarkers() { return eventMarkers; }
    public void setEventMarkers(Map<String, Set<CustomCalendarView.CalendarMarker>> markers) { eventMarkers.setValue(markers); }
    public LiveData<Boolean> getHighlightEmotionWidget() { return highlightEmotionWidget; }
    public void requestHighlightEmotionWidget() { highlightEmotionWidget.setValue(true); }
    public void clearHighlightEmotionWidget() { highlightEmotionWidget.setValue(false); }

    public SharedViewModel() {
        selectedDate.setValue(Calendar.getInstance());
        loadDailyPlannerState();
        startUserDataListener();
    }

    public void forceRefreshDailyData() {
        loadDailyPlannerState();
        startUserDataListener();
    }

    public void resetDailyPlannerState() {
        currentPlannerId.postValue(null);
        allTaskDates.postValue(new HashSet<>());
        dailyPlannerExists.postValue(false);
        clearUserRole();
    }

    public void deleteTasksForDates(Set<String> datesToDelete) {
        String plannerId = currentPlannerId.getValue();
        if (plannerId == null || datesToDelete == null || datesToDelete.isEmpty()) {
            return;
        }
        isLoading.setValue(true);
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        WriteBatch batch = db.batch();
        for (String date : datesToDelete) {
            DocumentReference dateRef = db.collection("daily_tasks").document(plannerId + "_" + date);
            batch.update(dateRef, "tasks", new ArrayList<>());
        }
        batch.commit().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                forceRefreshDailyData();
            } else {
                isLoading.setValue(false);
            }
        });
    }

    public void requestCalendarNavigation() { navigateToCalendar.setValue(true); }
    public LiveData<Boolean> getNavigateToCalendar() { return navigateToCalendar; }
    public void clearCalendarNavigation() { navigateToCalendar.setValue(false); }
    public void setAllTaskDates(Set<String> dates) { allTaskDates.setValue(dates); }

    public void addDateToLocalCache(String date) {
        if (date == null) return;
        Set<String> currentDates = allTaskDates.getValue();
        if (currentDates != null && !currentDates.contains(date)) {
            Set<String> newDates = new HashSet<>(currentDates);
            newDates.add(date);
            allTaskDates.setValue(newDates);
        }
    }

    public void saveTasksForDate(String plannerId, String date, List<Task> tasks) {
        addDateToLocalCache(date);
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference dateRef = db.collection("daily_tasks").document(plannerId + "_" + date);
        List<Map<String, Object>> taskMaps = new ArrayList<>();
        for (Task task : tasks) {
            taskMaps.add(task.toMap());
        }
        Map<String, Object> dataToUpdate = new HashMap<>();
        dataToUpdate.put("tasks", taskMaps);
        dataToUpdate.put("planner_id", db.document("daily_planners/" + plannerId));
        dataToUpdate.put("date", date);
        dateRef.set(dataToUpdate, SetOptions.merge())
                .addOnSuccessListener(aVoid -> Log.d("SharedViewModel", "Задачи сохранены"))
                .addOnFailureListener(e -> Log.e("SharedViewModel", "Ошибка сохранения задач", e));
    }

    public void deleteSingleTask(String date, Task taskToDelete) {
        String plannerId = currentPlannerId.getValue();
        if (plannerId == null || date == null || taskToDelete == null) {
            return;
        }
        isLoading.setValue(true);
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference dateRef = db.collection("daily_tasks").document(plannerId + "_" + date);
        db.runTransaction(transaction -> {
                    DocumentSnapshot snapshot = transaction.get(dateRef);
                    List<Map<String, Object>> tasksOnDate = (List<Map<String, Object>>) snapshot.get("tasks");
                    if (tasksOnDate != null) {
                        List<Task> taskObjects = tasksOnDate.stream().map(Task::fromMap).collect(Collectors.toList());
                        taskObjects.remove(taskToDelete);
                        List<Map<String, Object>> updatedTasksMap = taskObjects.stream().map(Task::toMap).collect(Collectors.toList());
                        transaction.update(dateRef, "tasks", updatedTasksMap);
                    }
                    return null;
                }).addOnSuccessListener(aVoid -> forceRefreshDailyData())
                .addOnFailureListener(e -> isLoading.setValue(false));
    }

    private void loadDailyPlannerState() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            dailyPlannerExists.postValue(false);
            currentPlannerId.postValue(null);
            isLoading.postValue(false);
            return;
        }
        String userId = currentUser.getUid();
        FirebaseFirestore.getInstance().collection("daily_planners")
                .whereEqualTo("user_id", userId)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                        String plannerId = task.getResult().getDocuments().get(0).getId();
                        currentPlannerId.postValue(plannerId);
                        dailyPlannerExists.postValue(true);
                        loadTaskDatesForPlanner(plannerId);
                    } else {
                        currentPlannerId.postValue(null);
                        dailyPlannerExists.postValue(false);
                        allTaskDates.postValue(new HashSet<>());
                        isLoading.postValue(false);
                    }
                });
    }

    private void loadTaskDatesForPlanner(String plannerId) {
        DocumentReference plannerRef = FirebaseFirestore.getInstance().document("daily_planners/" + plannerId);
        FirebaseFirestore.getInstance().collection("daily_tasks")
                .whereEqualTo("planner_id", plannerRef)
                .get()
                .addOnCompleteListener(task -> {
                    executor.execute(() -> {
                        Set<String> datesFromFirestore = new HashSet<>();
                        if (task.isSuccessful() && task.getResult() != null) {
                            for (QueryDocumentSnapshot doc : task.getResult()) {
                                List<Map<String, Object>> tasks = (List<Map<String, Object>>) doc.get("tasks");
                                if (tasks != null && !tasks.isEmpty()) {
                                    datesFromFirestore.add(doc.getString("date"));
                                }
                            }
                        }
                        mainThreadHandler.post(() -> {
                            allTaskDates.postValue(datesFromFirestore);
                            isLoading.postValue(false);
                        });
                    });
                });
    }

    public void loadCalendarHeaderUrls() {
        if (_calendarHeaderUrls.getValue() != null && !_calendarHeaderUrls.getValue().isEmpty()) {
            return;
        }
        FirebaseStorage storage = FirebaseStorage.getInstance();
        StorageReference headersRef = storage.getReference().child("calendar_headers");
        List<com.google.android.gms.tasks.Task<Uri>> downloadUrlTasks = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            String fileName = "month_" + i + ".jpg";
            downloadUrlTasks.add(headersRef.child(fileName).getDownloadUrl());
        }
        Tasks.whenAllSuccess(downloadUrlTasks).addOnSuccessListener(results -> {
            List<String> urls = new ArrayList<>();
            for (Object result : results) {
                urls.add(((Uri) result).toString());
            }
            _calendarHeaderUrls.postValue(urls);
        }).addOnFailureListener(e -> Log.e("SharedViewModel", "Failed to load calendar header URLs", e));
    }
}