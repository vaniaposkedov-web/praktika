package com.example.calendarfamely.events.ui;

import java.util.List;

public class WidgetItem {
    private final int iconResId;
    private final String text;
    private final int backgroundImageResId;

    // НОВОЕ ПОЛЕ: Список URL фотографий для "живого" виджета
    private List<String> photoUrls;

    public WidgetItem(int iconResId, String text, int backgroundImageResId) {
        this.iconResId = iconResId;
        this.text = text;
        this.backgroundImageResId = backgroundImageResId;
    }

    public int getIconResId() {
        return iconResId;
    }

    public String getText() {
        return text;
    }

    public int getBackgroundImageResId() {
        return backgroundImageResId;
    }

    // Геттер и сеттер для фото
    public List<String> getPhotoUrls() {
        return photoUrls;
    }

    public void setPhotoUrls(List<String> photoUrls) {
        this.photoUrls = photoUrls;
    }
}