package com.example.calendarfamely.events.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast; // Добавлен Toast

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.R;
import com.example.calendarfamely.events.model.Event;
import com.example.calendarfamely.events.ui.adapters.GalleryAdapter;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import java.util.ArrayList;
import java.util.List;

public class GalleryFragment extends Fragment {

    private static final String TAG = "GalleryFragment"; // Лог тег

    private RecyclerView galleryRecyclerView;
    private ProgressBar progressBar;
    private TextView emptyTextView;
    private FirebaseFirestore db;
    private String userId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_gallery, container, false);

        db = FirebaseFirestore.getInstance();
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }

        galleryRecyclerView = view.findViewById(R.id.gallery_recycler_view);
        progressBar = view.findViewById(R.id.progress_bar);
        emptyTextView = view.findViewById(R.id.empty_text_view);
        ImageButton backButton = view.findViewById(R.id.back_button);

        galleryRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        backButton.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        loadPhotos();

        return view;
    }

    private void loadPhotos() {
        // Показываем загрузку, но НЕ скрываем список полностью, чтобы избежать "моргания"
        progressBar.setVisibility(View.VISIBLE);
        emptyTextView.setVisibility(View.GONE);

        // Загружаем личные события с фото
        Task<QuerySnapshot> personalEventsTask = db.collection("event_family")
                .whereEqualTo("userId", userId)
                .orderBy("date", Query.Direction.DESCENDING)
                .get();

        // Загружаем групповые события с фото
        Task<QuerySnapshot> groupEventsTask = db.collection("users_family").document(userId).get().onSuccessTask(userDoc -> {
            List<String> groupIds = (List<String>) userDoc.get("groupIds");
            if (groupIds != null && !groupIds.isEmpty()) {
                return db.collection("event_family")
                        .whereIn("groupId", groupIds)
                        .orderBy("date", Query.Direction.DESCENDING)
                        .get();
            } else {
                return Tasks.forResult(null);
            }
        });

        Tasks.whenAllSuccess(personalEventsTask, groupEventsTask).addOnSuccessListener(results -> {
                    if (!isAdded()) return; // Проверка, что фрагмент жив

                    List<Event> eventsWithPhotos = new ArrayList<>();

                    // Обработка личных событий
                    QuerySnapshot personalSnap = (QuerySnapshot) results.get(0);
                    if (personalSnap != null) {
                        for (QueryDocumentSnapshot doc : personalSnap) {
                            Event event = doc.toObject(Event.class);
                            if (event.getImageUrls() != null && !event.getImageUrls().isEmpty()) {
                                eventsWithPhotos.add(event);
                            }
                        }
                    }

                    // Обработка групповых событий (может быть null, если групп нет)
                    Object result2 = results.get(1);
                    if (result2 instanceof QuerySnapshot) {
                        QuerySnapshot groupSnap = (QuerySnapshot) result2;
                        for (QueryDocumentSnapshot doc : groupSnap) {
                            Event event = doc.toObject(Event.class);
                            if (event.getImageUrls() != null && !event.getImageUrls().isEmpty()) {
                                eventsWithPhotos.add(event);
                            }
                        }
                    }

                    // Сортировка
                    eventsWithPhotos.sort((e1, e2) -> e2.getDate().compareTo(e1.getDate()));

                    // ▼▼▼ ВАЖНО: Запускаем предзагрузку фото ДО отрисовки ▼▼▼
                    preloadGalleryImages(eventsWithPhotos);
                    // ▲▲▲

                    // Готовим данные для адаптера
                    List<Object> adapterItems = processEventsForAdapter(eventsWithPhotos);
                    updateUI(adapterItems);

                })
                // ▼▼▼ ИСПРАВЛЕНИЕ БАГА БЕСКОНЕЧНОЙ ЗАГРУЗКИ ▼▼▼
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    Log.e(TAG, "Ошибка загрузки галереи", e);
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Ошибка загрузки данных", Toast.LENGTH_SHORT).show();
                });
        // ▲▲▲ КОНЕЦ ИСПРАВЛЕНИЯ ▲▲▲
    }

    // ▼▼▼ НОВЫЙ МЕТОД: Предзагрузка изображений ▼▼▼
    private void preloadGalleryImages(List<Event> events) {
        if (getContext() == null || events == null) return;

        // Берем первые 20 событий (нет смысла грузить всю историю сразу)
        int limit = Math.min(events.size(), 20);

        for (int i = 0; i < limit; i++) {
            List<String> urls = events.get(i).getImageUrls();
            if (urls != null) {
                for (String url : urls) {
                    // Грузим в кэш
                    com.bumptech.glide.Glide.with(this)
                            .load(url)
                            .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                            .preload();
                }
            }
        }
    }
    // ▲▲▲

    private List<Object> processEventsForAdapter(List<Event> events) {
        List<Object> items = new ArrayList<>();
        String lastDate = "";
        for (Event event : events) {
            if (!event.getDate().equals(lastDate)) {
                lastDate = event.getDate();
                items.add(lastDate);
            }
            items.add(event);
        }
        return items;
    }

    private void updateUI(List<Object> galleryItems) {
        progressBar.setVisibility(View.GONE);

        if (galleryItems.isEmpty()) {
            emptyTextView.setVisibility(View.VISIBLE);
            galleryRecyclerView.setVisibility(View.GONE);
        } else {
            emptyTextView.setVisibility(View.GONE);
            galleryRecyclerView.setVisibility(View.VISIBLE);

            GalleryAdapter.OnPhotoClickListener listener = imageUrl ->
                    FullScreenImageFragment.newInstance(imageUrl)
                            .show(getChildFragmentManager(), "full_screen_gallery_photo");

            GalleryAdapter adapter = new GalleryAdapter(galleryItems, listener);
            galleryRecyclerView.setAdapter(adapter);
        }
    }
}