package com.example.calendarfamely;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator; // Импорт для фикса анимации

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.calendarfamely.events.model.HistoryLogItem;
import com.example.calendarfamely.events.ui.adapters.HistoryLogAdapter;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class HistoryBottomSheetFragment extends BottomSheetDialogFragment {

    private static final String TAG = "HistoryBottomSheet";
    private static final String ARG_TITLE = "arg_title";
    private static final String ARG_CHILD_ID = "arg_child_id";
    private static final String ARG_LOG_TYPE = "arg_log_type";

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView tvEmptyState;
    private TextView tvTitle;

    private FirebaseFirestore db;
    private HistoryLogAdapter adapter;
    private ListenerRegistration logListener;
    private final List<HistoryLogItem> logItems = new ArrayList<>();

    public static HistoryBottomSheetFragment newInstance(String title, String childId, String logType) {
        HistoryBottomSheetFragment fragment = new HistoryBottomSheetFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        args.putString(ARG_CHILD_ID, childId);
        args.putString(ARG_LOG_TYPE, logType);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.bottom_sheet_history, container, false); // Используем существующий layout

        db = FirebaseFirestore.getInstance();

        tvTitle = view.findViewById(R.id.tv_bottom_sheet_title);
        recyclerView = view.findViewById(R.id.recycler_view_history);
        progressBar = view.findViewById(R.id.progress_bar);
        tvEmptyState = view.findViewById(R.id.tv_empty_state);

        setupRecyclerView();

        if (getArguments() != null) {
            String title = getArguments().getString(ARG_TITLE);
            String childId = getArguments().getString(ARG_CHILD_ID);
            String logType = getArguments().getString(ARG_LOG_TYPE);

            tvTitle.setText(title);

            if (childId != null && !childId.isEmpty()) {
                loadHistory(childId, logType);
            } else {
                showError("Ошибка: не выбран ребенок");
            }
        }

        return view;
    }

    private void setupRecyclerView() {
        adapter = new HistoryLogAdapter(getContext(), logItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setHasFixedSize(true);
        recyclerView.setItemViewCacheSize(20);
        recyclerView.setAdapter(adapter);

        // ▼▼▼ ФИКС ПРЫГАЮЩЕЙ АНИМАЦИИ ▼▼▼
        RecyclerView.ItemAnimator animator = recyclerView.getItemAnimator();
        if (animator instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) animator).setSupportsChangeAnimations(false);
        }
        // ▲▲▲ КОНЕЦ ФИКСА ▲▲▲
    }

    private void loadHistory(String childId, String logType) {
        showLoading(true);

        Query query = db.collection("users_family").document(childId)
                .collection("activity_log")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(50);

        if (logType != null && !logType.isEmpty()) {
            query = query.whereEqualTo("logType", logType);
        }

        logListener = query.addSnapshotListener((snapshots, e) -> {
            if (e != null) {
                Log.w(TAG, "Ошибка прослушивания логов", e);
                showError("Ошибка загрузки");
                return;
            }

            if (snapshots == null) return;

            logItems.clear();
            for (QueryDocumentSnapshot doc : snapshots) {
                HistoryLogItem item = doc.toObject(HistoryLogItem.class);

                // Предзагрузка одиночной картинки (совместимость)
                if (item.getImageUrl() != null && !item.getImageUrl().isEmpty() && getContext() != null) {
                    Glide.with(requireContext())
                            .load(item.getImageUrl())
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .preload();
                }
                // Предзагрузка списка картинок (новая логика)
                if (item.getImageUrls() != null && !item.getImageUrls().isEmpty() && getContext() != null) {
                    for (String url : item.getImageUrls()) {
                        Glide.with(requireContext())
                                .load(url)
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .preload();
                    }
                }

                logItems.add(item);
            }

            adapter.notifyDataSetChanged();

            if (logItems.isEmpty()) {
                showError("Записей пока нет");
            } else {
                showLoading(false);
            }
        });
    }

    private void showLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isLoading ? View.GONE : View.VISIBLE);
        tvEmptyState.setVisibility(View.GONE);
    }

    private void showError(String message) {
        progressBar.setVisibility(View.GONE);
        recyclerView.setVisibility(View.GONE);
        tvEmptyState.setVisibility(View.VISIBLE);
        if (message != null && message.contains("FAILED_PRECONDITION")) {
            tvEmptyState.setText("Идет настройка базы данных...");
        } else {
            tvEmptyState.setText(message);
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        if (logListener != null) {
            logListener.remove();
        }
    }
}