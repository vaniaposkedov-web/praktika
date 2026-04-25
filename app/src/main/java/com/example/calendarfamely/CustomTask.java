package com.example.calendarfamely; // Убедитесь, что пакет указан верно

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.UUID;

public class CustomTask {
    // Уникальный ID нужен для ListAdapter, чтобы правильно определять элементы
    private final String id;
    private String title;
    private LocalTime startTime;
    private LocalTime endTime;

    public CustomTask(String title, LocalTime startTime, LocalTime endTime) {
        this.id = UUID.randomUUID().toString();
        this.title = title;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getFormattedTime() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
        return String.format("(%s-%s)", startTime.format(formatter), endTime.format(formatter));
    }

    // Эти методы используются DiffUtil для определения, нужно ли перерисовывать элемент
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CustomTask that = (CustomTask) o;
        return id.equals(that.id) && title.equals(that.title) && startTime.equals(that.startTime) && endTime.equals(that.endTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, startTime, endTime);
    }
}