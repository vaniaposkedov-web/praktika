package com.example.calendarfamely.emotions.model;

public class EmotionItem {
    private String id; // Уникальный ID ("gnev", "radost")
    private int iconResId; // Локальный drawable ресурс
    private String name; // Отображаемое имя
    private int colorResId; // Ресурс ID цвета

    public EmotionItem(String id, int iconResId, String name, int colorResId) {
        this.id = id;
        this.iconResId = iconResId;
        this.name = name;
        this.colorResId = colorResId;
    }

    public String getId() {
        return id;
    }

    public int getIconResId() {
        return iconResId;
    }

    public String getName() {
        return name;
    }

    public int getColorResId() {
        return colorResId;
    }
}