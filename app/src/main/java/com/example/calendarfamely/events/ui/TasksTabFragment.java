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
import com.example.calendarfamely.events.ui.adapters.TaskAdapter;
import com.google.android.material.button.MaterialButton;

public class TasksTabFragment extends Fragment {

    private RecyclerView recyclerView;
    private LinearLayout emptyStateContainer;
    private TaskAdapter adapter;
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
    private MaterialButton btnGoToFamily;



    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_tasks_tab, container, false);

        recyclerView = view.findViewById(R.id.recycler_view_tab);
        emptyStateContainer = view.findViewById(R.id.empty_state_container);
        btnGoToFamily = view.findViewById(R.id.btn_go_to_family);

        EventFragment parent = (EventFragment) requireParentFragment();
        adapter = parent.getTaskAdapter();

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        // Отключаем встроенный скролл, так как это внутри NestedScrollView
        recyclerView.setNestedScrollingEnabled(false);

        // Регистрируем наблюдатель за изменениями данных
        if (adapter != null) {
            try {
                adapter.registerAdapterDataObserver(observer);
            } catch (IllegalStateException e) {
                // Наблюдатель уже зарегистрирован, игнорируем
            }
        }

        // Вызываем проверку сразу при создании, чтобы установить правильное состояние
        updateEmptyMessage();

        return view;
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Получаем SharedViewModel от Activity
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        // Назначаем слушателя на кнопку
        btnGoToFamily.setOnClickListener(v -> {
            if (sharedViewModel != null) {
                // Отправляем сигнал в ViewModel
                sharedViewModel.requestHighlight(HighlightTarget.FAMILY_MANAGEMENT);
            }
        });
    }

    private void updateEmptyMessage() {
        // Проверяем, пуст ли адаптер или null
        boolean isEmpty = (adapter == null || adapter.getItemCount() == 0);

        if (isEmpty) {
            // Скрываем список, показываем заглушку и кнопку
            recyclerView.setVisibility(View.GONE);
            emptyStateContainer.setVisibility(View.VISIBLE);
        } else {
            // Показываем список, скрываем заглушку и кнопку
            recyclerView.setVisibility(View.VISIBLE);
            emptyStateContainer.setVisibility(View.GONE);
        }

        // Заставляем родительский контейнер пересчитать высоту (важно для ViewPager2 внутри ScrollView)
        if (getView() != null && getView().getParent() instanceof View) {
            ((View) getView().getParent()).requestLayout();
        }
    }

    @Override
    public void onDestroyView() {
        // Обязательно отписываемся от обновлений, чтобы избежать утечек памяти и ошибок
        if (adapter != null) {
            try {
                adapter.unregisterAdapterDataObserver(observer);
            } catch (IllegalStateException e) {
                // Наблюдатель уже был удален
            }
        }
        super.onDestroyView();
    }
}