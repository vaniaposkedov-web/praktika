package com.example.calendarfamely.events.util;

import androidx.recyclerview.widget.DiffUtil;

import com.example.calendarfamely.events.model.Event;

import java.util.List;

public class EventDiffCallback extends DiffUtil.Callback {

    private final List<Event> oldList;
    private final List<Event> newList;

    public EventDiffCallback(List<Event> oldList, List<Event> newList) {
        this.oldList = oldList;
        this.newList = newList;
    }

    @Override
    public int getOldListSize() {
        return oldList.size();
    }

    @Override
    public int getNewListSize() {
        return newList.size();
    }

    @Override
    public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
        return oldList.get(oldItemPosition).getId().equals(newList.get(newItemPosition).getId());
    }

    @Override
    public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        return oldList.get(oldItemPosition).equals(newList.get(newItemPosition));
    }
}