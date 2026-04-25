package com.example.calendarfamely.events.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.util.List;
import java.util.ArrayList;

@IgnoreExtraProperties
public class HistoryLogItem { //

    private String logType;
    private String description;
    private Timestamp timestamp;
    private String eventDate;
    private int eventColor;

    private String imageUrl; // Старое поле (для совместимости)
    private List<String> imageUrls; // ▼▼▼ НОВОЕ ПОЛЕ (Список фото) ▼▼▼

    private String eventId;

    // Поле для UI
    @Exclude
    private boolean isExpanded = false;

    public HistoryLogItem() {}

    public String getLogType() { return logType; }
    public void setLogType(String logType) { this.logType = logType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }

    public String getEventDate() { return eventDate; }
    public void setEventDate(String eventDate) { this.eventDate = eventDate; }

    public int getEventColor() { return eventColor; }
    public void setEventColor(int eventColor) { this.eventColor = eventColor; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    // ▼▼▼ Геттер и Сеттер для списка ▼▼▼
    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }

    // Вспомогательный метод: возвращает единый список фото (объединяет старое и новое поле)
    @Exclude
    public List<String> getCombinedImages() {
        List<String> list = new ArrayList<>();
        if (imageUrls != null && !imageUrls.isEmpty()) {
            list.addAll(imageUrls);
        } else if (imageUrl != null && !imageUrl.isEmpty()) {
            list.add(imageUrl);
        }
        return list;
    }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

    @Exclude
    public boolean isExpanded() { return isExpanded; }
    @Exclude
    public void setExpanded(boolean expanded) { isExpanded = expanded; }
}