package com.example.calendarfamely.wishmap;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.PropertyName; // Важный импорт
import java.util.List;
import java.util.Map;

public class WishMapModel {
    private String id;
    private String mainGoalText;
    private String mainGoalDate;
    private boolean isActive;
    private boolean isCompleted;
    private boolean mainGoalCompleted; // Добавили поле из логов
    private List<Map<String, Object>> subGoals;
    private Timestamp createdAt;

    public WishMapModel() {
        // Пустой конструктор для Firestore
    }

    public WishMapModel(String id, String mainGoalText, String mainGoalDate, boolean isActive, boolean isCompleted, List<Map<String, Object>> subGoals, Timestamp createdAt) {
        this.id = id;
        this.mainGoalText = mainGoalText;
        this.mainGoalDate = mainGoalDate;
        this.isActive = isActive;
        this.isCompleted = isCompleted;
        this.subGoals = subGoals;
        this.createdAt = createdAt;
    }

    // Геттеры и сеттеры

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getMainGoalText() { return mainGoalText; }
    public void setMainGoalText(String mainGoalText) { this.mainGoalText = mainGoalText; }

    public String getMainGoalDate() { return mainGoalDate; }
    public void setMainGoalDate(String mainGoalDate) { this.mainGoalDate = mainGoalDate; }

    // --- ВАЖНЫЕ ИСПРАВЛЕНИЯ ДЛЯ FIRESTORE ---
    @PropertyName("isActive")
    public boolean isActive() { return isActive; }

    @PropertyName("isActive")
    public void setActive(boolean active) { isActive = active; }

    @PropertyName("isCompleted")
    public boolean isCompleted() { return isCompleted; }

    @PropertyName("isCompleted")
    public void setCompleted(boolean completed) { isCompleted = completed; }

    @PropertyName("mainGoalCompleted")
    public boolean isMainGoalCompleted() { return mainGoalCompleted; }

    @PropertyName("mainGoalCompleted")
    public void setMainGoalCompleted(boolean mainGoalCompleted) { this.mainGoalCompleted = mainGoalCompleted; }
    // -----------------------------------------

    public List<Map<String, Object>> getSubGoals() { return subGoals; }
    public void setSubGoals(List<Map<String, Object>> subGoals) { this.subGoals = subGoals; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}