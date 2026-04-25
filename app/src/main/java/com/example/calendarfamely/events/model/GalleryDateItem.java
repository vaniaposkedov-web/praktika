package com.example.calendarfamely.events.model;

import java.util.List;

public class GalleryDateItem {
    private final String date;
    private final List<GalleryPhotoItem> photos; // <-- ИЗМЕНЕНИЕ

    public GalleryDateItem(String date, List<GalleryPhotoItem> photos) { // <-- ИЗМЕНЕНИЕ
        this.date = date;
        this.photos = photos; // <-- ИЗМЕНЕНИЕ
    }

    public String getDate() {
        return date;
    }

    public List<GalleryPhotoItem> getPhotos() { // <-- ИЗМЕНЕНИЕ
        return photos;
    }
}