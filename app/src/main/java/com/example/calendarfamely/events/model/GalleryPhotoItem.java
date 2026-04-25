package com.example.calendarfamely.events.model;

public class GalleryPhotoItem {
    private final String imageUrl;
    private final String eventName;

    public GalleryPhotoItem(String imageUrl, String eventName) {
        this.imageUrl = imageUrl;
        this.eventName = eventName;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getEventName() {
        return eventName;
    }
}