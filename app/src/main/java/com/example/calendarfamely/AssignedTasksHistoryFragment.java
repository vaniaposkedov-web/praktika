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
import com.example.calendarfamely.events.ui.adapters.OnTaskInteractionListener;
import com.example.calendarfamely.events.ui.adapters.TaskAdapter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class AssignedTasksHistoryFragment extends Fragment implements OnTaskInteractionListener {

    private static final String TAG = "AssignedTasksFragment";

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView tvEmptyState;

    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    private TaskAdapter taskAdapter;
    private ListenerRegistration tasksListener;

    public AssignedTasksHistoryFragment() {
        // Обязательный пустой конструктор
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_task_history_list, container, false);

        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        recyclerView = view.findViewById(R.id.rv_task_history_list);
        progressBar = view.findViewById(R.id.progress_bar);
        tvEmptyState = view.findViewById(R.id.tv_empty_state);

        setupRecyclerView();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // УБРАЛИ loadTasks() отсюда, чтобы не дублировать логику
    }

    // ▼▼▼ ВАЖНОЕ ИЗМЕНЕНИЕ: Запускаем слушатель в onStart ▼▼▼
    @Override
    public void onStart() {
        super.onStart();
        if (currentUser == null) {
            Log.e(TAG, "Пользователь не авторизован!");
            showEmptyState("Ошибка: пользователь не найден");
        } else {
            startListeningToTasks();
        }
    }

    // ▼▼▼ ВАЖНОЕ ИЗМЕНЕНИЕ: Останавливаем в onStop (как и было, но теперь это работает в паре с onStart) ▼▼▼
    @Override
    public void onStop() {
        super.onStop();
        if (tasksListener != null) {
            tasksListener.remove();
            tasksListener = null; // Зануляем, чтобы не было утечек
        }
    }

    private void setupRecyclerView() {
        taskAdapter = new TaskAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(taskAdapter);
    }

    private void startListeningToTasks() {
        // Если адаптер пуст, показываем загрузку.
        // Если там уже есть старые данные (при переключении табов), НЕ скрываем список, чтобы не было мерцания.
        if (taskAdapter.getItemCount() <= 1) { // <= 1 потому что у нас есть Header
            showLoading(true);
        }

        Query query = db.collection("event_family")
                .whereEqualTo("type", "task")
                .whereEqualTo("assignerId", currentUser.getUid())
                .orderBy("date", Query.Direction.DESCENDING);

        // Удаляем старый слушатель перед созданием нового (на всякий случай)
        if (tasksListener != null) {
            tasksListener.remove();
        }

        tasksListener = query.addSnapshotListener((snapshots, e) -> {
            if (e != null) {
                Log.w(TAG, "Ошибка при прослушивании задач", e);
                // Показываем ошибку только если список пуст, иначе оставляем старые данные
                if (taskAdapter.getItemCount() <= 1) {
                    showEmptyState("Ошибка загрузки");
                }
                return;
            }

            if (snapshots == null) {
                return;
            }

            List<Event> tasks = new ArrayList<>();
            for (QueryDocumentSnapshot doc : snapshots) {
                Event task = doc.toObject(Event.class);
                task.setId(doc.getId()); // Важно установить ID
                tasks.add(task);
            }

            // Скрываем загрузчик в любом случае при получении ответа
            showLoading(false);

            if (tasks.isEmpty()) {
                showEmptyState("Вы еще не выдавали задач");
                taskAdapter.updateTasks(new ArrayList<>()); // Очищаем адаптер
            } else {
                tvEmptyState.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);
                taskAdapter.updateTasks(tasks);
            }
        });
    }

    private void showLoading(boolean isLoading) {
        if (progressBar != null) {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
        // ▼▼▼ ИЗМЕНЕНИЕ: Мы НЕ скрываем RecyclerView при загрузке, если isLoading=true.
        // Это предотвращает визуальное "исчезновение" списка перед обновлением.
        // Скрываем его только явно в showEmptyState.
        if (!isLoading) {
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void showEmptyState(String message) {
        if (progressBar != null) progressBar.setVisibility(View.GONE);
        if (recyclerView != null) recyclerView.setVisibility(View.GONE);
        if (tvEmptyState != null) {
            tvEmptyState.setVisibility(View.VISIBLE);
            tvEmptyState.setText(message);
        }
    }

    // --- Реализация методов из OnTaskInteractionListener ---
    @Override
    public void onAddPhotoClicked(Event event) {
        // В истории выданных задач мы обычно не добавляем фото, но метод нужен интерфейсу
    }

    @Override
    public void onPhotoClicked(String imageUrl) {
        if (getChildFragmentManager() != null) {
            FullScreenImageFragment.newInstance(imageUrl)
                    .show(getChildFragmentManager(), "full_screen_task_photo");
        }
    }
}