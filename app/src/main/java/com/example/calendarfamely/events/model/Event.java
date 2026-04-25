package com.example.calendarfamely.events.model;

import android.graphics.Color;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.PropertyName;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Event implements Serializable {
    private String id;
    private String category;
    private String name;
    private String time;
    private String description;
    private String date;
    private String userId;
    private List<String> imageUrls = new ArrayList<>();
    private String groupId;
    private int groupColor = Color.WHITE;
    @Exclude
    private boolean isExpanded = false; // Помечаем Exclude, чтобы Firestore не сохранял состояние UI
    private String type = "event";
    private String taskId;
    private String assignerId;
    private String reward;
    private String assignerUsername;
    private int eventColor;

    // ИЗМЕНЕНИЕ: Добавляем 'transient', чтобы исключить это поле из сериализации
    private transient Timestamp creationTimestamp;

    // --- НОВЫЕ ПОЛЯ ДЛЯ ГРУППОВЫХ СОБЫТИЙ ---
    private String creatorId;
    private String creatorName;
    private String groupName;
    private boolean forAll;
    private List<String> participants;

    // --- ИСПРАВЛЕНИЕ: ДОБАВЛЕНЫ НЕДОСТАЮЩИЕ ПОЛЯ ЗАДАЧ ---
    private String status = "pending";
    private boolean photoReportRequired = false;
    // --- КОНЕЦ ИСПРАВЛЕНИЯ ---


    public Event() {}

    // ✨✨✨ СОВМЕСТИМОСТЬ СТАРЫХ И НОВЫХ ПОЛЕЙ ФОТОГРАФИЙ ✨✨✨
    @PropertyName("imageUrls")
    public List<String> getImageUrls() { return imageUrls; }

    @PropertyName("imageUrls")
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }

    @PropertyName("imageUrl")
    public void setImageUrl(String url) {
        if (url != null && !url.isEmpty() && !this.imageUrls.contains(url)) {
            this.imageUrls.add(url);
        }
    }

    @Exclude
    public String getImageUrl() {
        return (imageUrls != null && !imageUrls.isEmpty()) ? imageUrls.get(0) : null;
    }

    @Exclude
    private String eventId;

    @Exclude
    public String getEventId() {
        return eventId;
    }

    @Exclude
    public void setEventId(String eventId) {
        this.eventId = eventId;
    }
    // ✨✨✨ КОНЕЦ БЛОКА СОВМЕСТИМОСТИ ✨✨✨

    // --- ГЕТТЕРЫ И СЕТТЕРЫ ДЛЯ НОВЫХ ПОЛЕЙ ---
    public String getCreatorId() { return creatorId; }
    public void setCreatorId(String creatorId) { this.creatorId = creatorId; }
    public String getCreatorName() { return creatorName; }
    public void setCreatorName(String creatorName) { this.creatorName = creatorName; }
    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
    public boolean isForAll() { return forAll; }
    public void setForAll(boolean forAll) { this.forAll = forAll; }
    public List<String> getParticipants() { return participants; }
    public void setParticipants(List<String> participants) { this.participants = participants; }

    // --- ИСПРАВЛЕНИЕ: ГЕТТЕРЫ/СЕТТЕРЫ ДЛЯ НОВЫХ ПОЛЕЙ ЗАДАЧ ---
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isPhotoReportRequired() { return photoReportRequired; }
    public void setPhotoReportRequired(boolean photoReportRequired) { this.photoReportRequired = photoReportRequired; }
    // --- КОНЕЦ ИСПРАВЛЕНИЯ ---

    // --- СУЩЕСТВУЮЩИЕ ГЕТТЕРЫ И СЕТТЕРЫ ---
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public int getEventColor() { return eventColor; }
    public void setEventColor(int eventColor) { this.eventColor = eventColor; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getGroupId() { return groupId; }
    public void setGroupId(String groupId) { this.groupId = groupId; }
    public int getGroupColor() { return groupColor; }
    public void setGroupColor(int groupColor) { this.groupColor = groupColor; }
    @Exclude
    public boolean isExpanded() { return isExpanded; }
    @Exclude
    public void setExpanded(boolean expanded) { this.isExpanded = expanded; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }
    public String getAssignerId() { return assignerId; }
    public void setAssignerId(String assignerId) { this.assignerId = assignerId; }
    public String getReward() { return reward; }
    public void setReward(String reward) { this.reward = reward; }
    public String getAssignerUsername() { return assignerUsername; }
    public void setAssignerUsername(String assignerUsername) { this.assignerUsername = assignerUsername; }
    public Timestamp getCreationTimestamp() { return creationTimestamp; }
    public void setCreationTimestamp(Timestamp creationTimestamp) { this.creationTimestamp = creationTimestamp; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Event event = (Event) o;
        return Objects.equals(id, event.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}