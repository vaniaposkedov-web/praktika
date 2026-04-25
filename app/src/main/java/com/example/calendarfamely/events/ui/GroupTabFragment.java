package com.example.calendarfamely.events.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.viewpager2.widget.ViewPager2;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarfamely.HighlightTarget;
import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.example.calendarfamely.events.ui.adapters.EventAdapter;
import com.google.android.material.button.MaterialButton;

public class GroupTabFragment extends Fragment {

    private RecyclerView recyclerView;
    private LinearLayout emptyStateContainer;
    private EventAdapter adapter;
    private final RecyclerView.AdapterDataObserver observer = new RecyclerView.AdapterDataObserver() {
        @Override
        public void onChanged() {
            super.onChanged();
            updateEmptyMessage();
        }

        @Override
        public void onItemRangeInserted(int positionStart, int itemCount) {
            super.onItemRangeInserted(positionStart, itemCount);
            updateEmptyMessage();
        }

        @Override
        public void onItemRangeRemoved(int positionStart, int itemCount) {
            super.onItemRangeRemoved(positionStart, itemCount);
            updateEmptyMessage();
        }
    };;

    private SharedViewModel sharedViewModel;
    private MaterialButton btnGoToGroups;



    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_group_tab, container, false);

        recyclerView = view.findViewById(R.id.recycler_view_tab);
        emptyStateContainer = view.findViewById(R.id.empty_state_container);
        btnGoToGroups = view.findViewById(R.id.btn_go_to_groups);

        EventFragment parent = (EventFragment) requireParentFragment();
        adapter = parent.getGroupEventAdapter();

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        // Отключаем встроенный скролл
        recyclerView.setNestedScrollingEnabled(false);

        // Регистрируем наблюдатель
        if (adapter != null) {
            try {
                adapter.registerAdapterDataObserver(observer);
            } catch (IllegalStateException e) {
                // Игнорируем, если уже зарегистрирован
            }
        }

        // Проверяем состояние сразу
        updateEmptyMessage();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Получаем SharedViewModel от Activity
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        // Назначаем слушателя на кнопку
        btnGoToGroups.setOnClickListener(v -> {
            if (sharedViewModel != null) {
                // Отправляем сигнал в ViewModel
                sharedViewModel.requestHighlight(HighlightTarget.GROUP_MANAGEMENT);
            }
        });
    }

    private void updateEmptyMessage() {
        // Проверяем, пуст ли адаптер
        boolean isEmpty = (adapter == null || adapter.getItemCount() == 0);

        if (isEmpty) {
            // Скрываем список, показываем текст и кнопку
            recyclerView.setVisibility(View.GONE);
            emptyStateContainer.setVisibility(View.VISIBLE);
        } else {
            // Показываем список, скрываем текст и кнопку
            recyclerView.setVisibility(View.VISIBLE);
            emptyStateContainer.setVisibility(View.GONE);
        }

        // Обновляем высоту контейнера
        if (getView() != null && getView().getParent() instanceof View) {
            ((View) getView().getParent()).requestLayout();
        }
    }

    @Override
    public void onDestroyView() {
        // Отписываемся от обновлений
        if (adapter != null) {
            try {
                adapter.unregisterAdapterDataObserver(observer);
            } catch (IllegalStateException e) {
                // Игнорируем ошибку
            }
        }
        super.onDestroyView();
    }
}