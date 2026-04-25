package com.example.calendarfamely.wishmap;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarfamely.MainActivity;
import com.example.calendarfamely.R;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class WishListFragment extends Fragment implements WishListAdapter.OnWishActionListener {

    private RecyclerView rvActiveGoals;
    private RecyclerView rvCompletedGoals;
    private TextView tvCompletedHeader;

    private WishListAdapter adapterActive;
    private WishListAdapter adapterCompleted;

    private TextView tvMapsCounter;
    private ExtendedFloatingActionButton fabAdd;
    private ProgressBar progressBar;
    private ListenerRegistration firestoreListener;

    private int activeCount = 0;
    private static final int MAX_WISH_MAPS = 5;
    private boolean isFirstLoad = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_wish_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
        setupRecyclerViews();
        setupListeners();
        loadWishMaps();
    }

    private void initViews(View view) {
        rvActiveGoals = view.findViewById(R.id.rv_active_goals);
        rvCompletedGoals = view.findViewById(R.id.rv_completed_goals);
        tvCompletedHeader = view.findViewById(R.id.tv_completed_header);

        tvMapsCounter = view.findViewById(R.id.tv_maps_counter);
        fabAdd = view.findViewById(R.id.fab_add_wish_map);
        progressBar = view.findViewById(R.id.progressBar);

        ImageButton btnBack = view.findViewById(R.id.btn_back_to_daily);
        btnBack.setOnClickListener(v -> handleBackNavigation());
    }

    private void handleBackNavigation() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).switchToDailyTab();
        }

        if (getParentFragmentManager().getBackStackEntryCount() > 0) {
            getParentFragmentManager().popBackStack();
        } else {
            getParentFragmentManager().beginTransaction()
                    .remove(this)
                    .commit();
        }
    }

    private void setupRecyclerViews() {
        // --- АНИМАЦИЯ ---
        // Загружаем контроллер анимации
        LayoutAnimationController animationController = AnimationUtils.loadLayoutAnimation(getContext(), R.anim.layout_animation_waterfall);

        // Настройка списка активных целей
        adapterActive = new WishListAdapter(this);
        rvActiveGoals.setLayoutManager(new LinearLayoutManager(getContext()));
        rvActiveGoals.setAdapter(adapterActive);
        rvActiveGoals.setLayoutAnimation(animationController); // Применяем анимацию

        // Настройка списка выполненных целей
        adapterCompleted = new WishListAdapter(this);
        rvCompletedGoals.setLayoutManager(new LinearLayoutManager(getContext()));
        rvCompletedGoals.setAdapter(adapterCompleted);
        rvCompletedGoals.setLayoutAnimation(animationController); // Применяем ту же анимацию
    }

    private void setupListeners() {
        fabAdd.setOnClickListener(v -> {
            if (activeCount >= MAX_WISH_MAPS) {
                Toast.makeText(getContext(), "Достигнут лимит активных целей (5)", Toast.LENGTH_SHORT).show();
            } else {
                getParentFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, new WishMapFragment())
                        .addToBackStack(null)
                        .commit();
            }
        });
    }

    private void loadWishMaps() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        progressBar.setVisibility(View.VISIBLE);

        Query query = FirebaseFirestore.getInstance()
                .collection("wish_family")
                .document(user.getUid())
                .collection("wish_maps")
                .orderBy("createdAt", Query.Direction.DESCENDING);

        firestoreListener = query.addSnapshotListener((snapshots, e) -> {
            if (getContext() == null) return;
            progressBar.setVisibility(View.GONE);

            if (e != null) {
                Log.e("WishListFragment", "Listen failed.", e);
                return;
            }

            if (snapshots != null) {
                List<WishMapModel> activeList = new ArrayList<>();
                List<WishMapModel> completedList = new ArrayList<>();

                activeCount = 0;

                for (DocumentSnapshot doc : snapshots) {
                    WishMapModel model = doc.toObject(WishMapModel.class);
                    if (model != null) {
                        model.setId(doc.getId());

                        if (model.isMainGoalCompleted()) {
                            model.setCompleted(true);
                        }

                        if (model.isMainGoalCompleted()) {
                            completedList.add(model);
                        } else {
                            activeList.add(model);
                            activeCount++;
                        }
                    }
                }

                adapterActive.setItems(activeList);
                adapterCompleted.setItems(completedList);

                if (completedList.isEmpty()) {
                    tvCompletedHeader.setVisibility(View.GONE);
                    rvCompletedGoals.setVisibility(View.GONE);
                } else {
                    tvCompletedHeader.setVisibility(View.VISIBLE);
                    rvCompletedGoals.setVisibility(View.VISIBLE);
                }

                updateCounterUI();

                // Запуск анимации при первой загрузке для обоих списков
                if (isFirstLoad) {
                    if (!activeList.isEmpty()) rvActiveGoals.scheduleLayoutAnimation();
                    if (!completedList.isEmpty()) rvCompletedGoals.scheduleLayoutAnimation(); // Анимация для выполненных
                    isFirstLoad = false;
                }
            }
        });
    }

    private void updateCounterUI() {
        String counterText = activeCount + " / " + MAX_WISH_MAPS;
        tvMapsCounter.setText(counterText);

        if (activeCount >= MAX_WISH_MAPS) {
            fabAdd.setBackgroundTintList(getResources().getColorStateList(R.color.text_dark_gray));
            fabAdd.setText("Лимит достигнут");
        } else {
            fabAdd.setBackgroundTintList(getResources().getColorStateList(R.color.tab_color_daily));
            fabAdd.setText("Новая цель");
        }
    }

    @Override
    public void onCardClicked(WishMapModel wishMap, View cardView) {
        ViewWishMapFragment fragment = new ViewWishMapFragment();
        Bundle args = new Bundle();
        args.putString("wish_map_id", wishMap.getId());
        args.putBoolean("arg_is_completed", wishMap.isMainGoalCompleted());
        args.putString("arg_goal_text", wishMap.getMainGoalText());
        fragment.setArguments(args);

        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void onActiveToggleClicked(WishMapModel wishMap, int position) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || wishMap.getId() == null) return;

        if (wishMap.isMainGoalCompleted()) {
            Toast.makeText(getContext(), "Цель уже выполнена!", Toast.LENGTH_SHORT).show();
            adapterCompleted.notifyItemChanged(position);
            return;
        }

        boolean newState = wishMap.isActive();

        FirebaseFirestore.getInstance()
                .collection("wish_family")
                .document(user.getUid())
                .collection("wish_maps")
                .document(wishMap.getId())
                .update("isActive", newState)
                .addOnSuccessListener(aVoid -> {
                    Log.d("WishListFragment", "Успешно сохранено в БД");
                })
                .addOnFailureListener(e -> {
                    wishMap.setActive(!newState);
                    if (adapterActive != null) adapterActive.notifyItemChanged(position);
                    Toast.makeText(getContext(), "Ошибка сохранения", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (firestoreListener != null) {
            firestoreListener.remove();
        }
    }
}