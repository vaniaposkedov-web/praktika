package com.example.calendarfamely.events.ui.adapters;

import com.example.calendarfamely.events.model.Event;

/**
 * Глобальный интерфейс для TaskAdapter,
 * заменяет внутренний EventFragment.OnEventInteractionListener
 */
public interface OnTaskInteractionListener {
    // Эти два метода - единственные, которые TaskAdapter реально использует
    void onAddPhotoClicked(Event event);
    void onPhotoClicked(String imageUrl);
}