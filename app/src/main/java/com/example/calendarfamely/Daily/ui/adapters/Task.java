package com.example.calendarfamely.Daily.ui.adapters;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class Task {

    private String title;
    private String time; // Будет хранить ТОЛЬКО время начала, например "16:30"
    private boolean completed;
    private LocalTime startTime;

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    public Task(String title, String time) {
        this.title = title;
        // Новая логика: Очищаем и извлекаем только время начала при создании объекта
        this.time = sanitizeAndExtractStartTime(time);
        this.completed = false;
        parseAndSetStartTime(this.time);
    }

    // --- ГЕТТЕРЫ ---
    public String getTitle() { return title; }
    public String getTime() { return time; } // Теперь всегда возвращает чистое время
    public boolean isCompleted() { return completed; }
    public LocalTime getStartTime() { return this.startTime; }

    // --- СЕТТЕРЫ ---
    public void setTitle(String title) {
        this.title = title;
    }

    public void setTime(String time) {
        // Новая логика: Также очищаем время при его изменении
        this.time = sanitizeAndExtractStartTime(time);
        parseAndSetStartTime(this.time);
    }

    /**
     * НОВЫЙ МЕТОД: "Очищает" строку времени.
     * Он убирает скобки, пробелы и второе значение времени (если оно есть).
     * @param timeString Входящая строка, например "(16:30-17:00)" или "16:30"
     * @return Только время начала, например "16:30"
     */
    private String sanitizeAndExtractStartTime(String timeString) {
        if (timeString == null) return "00:00"; // Защита от null
        // 1. Убираем скобки и пробелы
        String cleanString = timeString.replaceAll("[()\\s]", "");
        // 2. Разделяем по тире
        String[] times = cleanString.split("-");
        // 3. Возвращаем только первую часть (время начала)
        if (times.length > 0 && !times[0].isEmpty()) {
            return times[0];
        }
        return "00:00"; // Возвращаем значение по умолчанию, если что-то пошло не так
    }


    private void parseAndSetStartTime(String timeString) {
        try {
            if (timeString != null && !timeString.isEmpty()) {
                this.startTime = LocalTime.parse(timeString, TIME_FORMATTER);
            } else {
                this.startTime = LocalTime.MIDNIGHT;
            }
        } catch (Exception e) {
            e.printStackTrace();
            this.startTime = LocalTime.MIDNIGHT;
        }
    }

    public static Task fromMap(Map<String, Object> map) {
        String title = (String) map.getOrDefault("title", "");
        String time = (String) map.getOrDefault("time", "00:00");
        // Конструктор теперь сам обработает старый формат
        Task task = new Task(title, time);
        task.completed = (boolean) map.getOrDefault("completed", false);
        return task;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("title", title);
        map.put("time", time);
        map.put("completed", completed);
        return map;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Task task = (Task) o;
        return completed == task.completed &&
                Objects.equals(title, task.title) &&
                Objects.equals(time, task.time);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, time, completed);
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}