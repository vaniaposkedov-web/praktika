package com.example.calendarfamely; // Убедитесь, что пакет указан верно

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class SettingsViewModel extends ViewModel {

    // Приватные MutableLiveData для внутреннего использования
    private final MutableLiveData<List<CustomTask>> _tasks = new MutableLiveData<>(new ArrayList<>());

    // Публичные LiveData, на которые будет подписываться UI
    public final LiveData<List<CustomTask>> tasks = _tasks;

    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

    public void addTask(String title, String startTimeStr, String endTimeStr) {
        try {
            LocalTime startTime = LocalTime.parse(startTimeStr, timeFormatter);
            LocalTime endTime = LocalTime.parse(endTimeStr, timeFormatter);

            CustomTask newTask = new CustomTask(title, startTime, endTime);

            // Получаем текущий список, чтобы не потерять его
            List<CustomTask> currentTasks = new ArrayList<>(_tasks.getValue());
            currentTasks.add(newTask);

            // Сортируем список по времени начала
            Collections.sort(currentTasks, Comparator.comparing(CustomTask::getStartTime));

            // Обновляем LiveData. Все подписчики получат отсортированный список.
            _tasks.setValue(currentTasks);

        } catch (Exception e) {
            // Можно добавить обработку ошибок, если формат времени неверный
            e.printStackTrace();
        }
    }
}