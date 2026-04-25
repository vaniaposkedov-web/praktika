package com.example.calendarfamely.events.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarfamely.R;
import com.example.calendarfamely.events.ui.adapters.EventAdapter;

public class EventsTabFragment extends Fragment {

    private TextView tvEmptyMessage;
    private EventAdapter adapter;
    private final RecyclerView.AdapterDataObserver observer = new RecyclerView.AdapterDataObserver() {
        @Override
        public void onChanged() {
            updateEmptyMessage();
        }
        @Override
        public void onItemRangeInserted(int positionStart, int itemCount) {
            updateEmptyMessage();
        }
        @Override
        public void onItemRangeRemoved(int positionStart, int itemCount) {
            updateEmptyMessage();
        }
    };

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_events_tab, container, false);
        RecyclerView recyclerView = view.findViewById(R.id.recycler_view_tab);
        tvEmptyMessage = view.findViewById(R.id.tv_empty_message);

        EventFragment parent = (EventFragment) requireParentFragment();
        adapter = parent.getPersonalEventAdapter(); // Получаем адаптер

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        // ▼▼▼ ДОБАВЛЕНА ЭТА СТРОКА ▼▼▼
        recyclerView.setNestedScrollingEnabled(false);

        adapter.registerAdapterDataObserver(observer); // Регистрируем observer
        updateEmptyMessage(); // Первоначальная проверка

        return view;
    }
    private void updateEmptyMessage() {
        if (adapter != null && adapter.getItemCount() == 0) {
            tvEmptyMessage.setVisibility(View.VISIBLE);
        } else {
            tvEmptyMessage.setVisibility(View.GONE);
        }
    }

    @Override
    public void onDestroyView() {
        // ИЗМЕНЕНИЕ: Отписываемся от observer, чтобы избежать утечек памяти
        if (adapter != null) {
            adapter.unregisterAdapterDataObserver(observer);
        }
        super.onDestroyView();
    }
}