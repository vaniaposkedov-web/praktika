package com.example.calendarfamely;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarfamely.events.model.Event;
import com.example.calendarfamely.events.ui.FullScreenImageFragment;
// ▼▼▼ ИЗМЕНЕНИЕ 1: Импорты ▼▼▼
// import com.example.calendarfamely.events.ui.EventFragment; // <-- ЭТОТ ИМПОРТ БОЛЬШЕ НЕ НУЖЕН
import com.example.calendarfamely.events.ui.adapters.OnTaskInteractionListener; // <-- ДОБАВЛЕН ЭТОТ ИМПОРТ
import com.example.calendarfamely.events.ui.adapters.TaskAdapter;
// ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

// ▼▼▼ ИЗМЕНЕНИЕ 2: Объявление класса ▼▼▼
// Мы реализуем наш новый, глобальный интерфейс
public class MyTasksHistoryFragment extends Fragment implements OnTaskInteractionListener {
// ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

    private static final String TAG = "MyTasksHistoryFragment";

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView tvEmptyState;

    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    private TaskAdapter taskAdapter;
    private ListenerRegistration tasksListener;

    public MyTasksHistoryFragment() {
        // Обязательный пустой конструктор
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // 1. "Надуваем" наш универсальный макет
        View view = inflater.inflate(R.layout.fragment_task_history_list, container, false);

        // 2. Инициализируем Firebase
        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        // 3. Находим View
        recyclerView = view.findViewById(R.id.rv_task_history_list);
        progressBar = view.findViewById(R.id.progress_bar);
        tvEmptyState = view.findViewById(R.id.tv_empty_state);

        // 4. Настраиваем RecyclerView
        setupRecyclerView();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 5. Загружаем данные (после того, как View создано)
        if (currentUser == null) {
            Log.e(TAG, "Пользователь не авторизован!");
            Toast.makeText(getContext(), "Ошибка: пользователь не найден", Toast.LENGTH_SHORT).show();
            showEmptyState("Ошибка: пользователь не найден");
        } else {
            loadTasks();
        }
    }

    private void setupRecyclerView() {
        // ▼▼▼ ИЗМЕНЕНИЕ 3: Передаем 'this' (Fragment) в TaskAdapter ▼▼▼
        // TaskAdapter(null) вызовет NullPointerException
        taskAdapter = new TaskAdapter(this);
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(taskAdapter);
    }

    private void loadTasks() {
        showLoading(true);

        // Запрос: Ищем все задачи ("type" == "task")
        // ГДЕ "userId" (кому) равен ID текущего пользователя.
        // Сортируем по дате, чтобы новые были сверху.
        Query query = db.collection("event_family")
                .whereEqualTo("type", "task")
                .whereEqualTo("userId", currentUser.getUid())
                .orderBy("date", Query.Direction.DESCENDING);

        tasksListener = query.addSnapshotListener((snapshots, e) -> {
            if (e != null) {
                Log.w(TAG, "Ошибка при прослушивании задач", e);
                showEmptyState("Ошибка загрузки");
                return;
            }

            if (snapshots == null) {
                showEmptyState("Нет данных");
                return;
            }

            List<Event> tasks = new ArrayList<>();
            for (QueryDocumentSnapshot doc : snapshots) {
                Event task = doc.toObject(Event.class);
                task.setId(doc.getId());
                tasks.add(task);
            }

            if (tasks.isEmpty()) {
                showEmptyState("Вам еще не выдавали задач");
            } else {
                showLoading(false);
                tvEmptyState.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);
                taskAdapter.updateTasks(tasks);
            }
        });
    }

    private void showLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isLoading ? View.GONE : View.VISIBLE);
        tvEmptyState.setVisibility(View.GONE);
    }

    private void showEmptyState(String message) {
        progressBar.setVisibility(View.GONE);
        recyclerView.setVisibility(View.GONE);
        tvEmptyState.setVisibility(View.VISIBLE);
        tvEmptyState.setText(message);
    }

    @Override
    public void onStop() {
        super.onStop();
        // Обязательно отписываемся от слушателя, чтобы избежать утечек
        if (tasksListener != null) {
            tasksListener.remove();
        }
    }

    // ▼▼▼ ИЗМЕНЕНИЕ 4: Реализация OnTaskInteractionListener ▼▼▼
    // Мы удалили onEventDeleted() и showEditEventDialog(),
    // так как они не являются частью нового интерфейса OnTaskInteractionListener.
    // Оставляем только те два метода, которые требует интерфейс.

    @Override
    public void onAddPhotoClicked(Event event) {
        // В истории мы не добавляем фото
    }

    // (в MyTasksHistoryFragment.java)

    // ▼▼▼ ИЗМЕНЕНИЕ: Реализуем открытие фото ▼▼▼
    @Override
    public void onPhotoClicked(String imageUrl) {
        // Используем ваш FullScreenImageFragment, как в GalleryFragment
        if (getChildFragmentManager() != null) {
            FullScreenImageFragment.newInstance(imageUrl)
                    .show(getChildFragmentManager(), "full_screen_task_photo");
        }
    }
    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
}