package com.example.calendarfamely;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Этот Activity показывает ребенку состав его семьи в режиме "только чтение".
 */
public class ChildFamilyViewActivity extends AppCompatActivity implements FamilyMemberAdapter.OnMemberClickListener {

    private static final String TAG = "ChildFamilyViewActivity";

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private ListenerRegistration familyListener;
    private FirebaseUser currentUser;

    private ImageView ivExit;
    private ProgressBar progressBar;

    private String familyId;
    private String familyCreatorId = "";


    private RecyclerView rvAdultsList;
    private RecyclerView rvChildrenList;
    private FamilyMemberAdapter adultsAdapter;
    private FamilyMemberAdapter childrenAdapter;
    private TextView tvNoChildrenPlaceholder;
    private View dividerChildren;
    private TextView tvChildrenHeader;

    private LinearLayout btnTaskHistory;
    private SharedViewModel sharedViewModel;



// (в ChildFamilyViewActivity.java)

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_child_family_view);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Ошибка: пользователь не найден", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // ▼▼▼ НОВЫЙ БЛОК: Инициализация ViewModel ▼▼▼
        // (Требует import androidx.lifecycle.ViewModelProvider;)
        sharedViewModel = new ViewModelProvider(this).get(SharedViewModel.class);
        // ▲▲▲ КОНЕЦ ▲▲▲

        initViews();
        setupAdapters();
        checkUserFamilyStatus();
    }
    @Override
    public void onRemoveMemberClick(FamilyMemberAdapter.FamilyMember member) {
        // Пустая реализация. Дети не видят кнопку удаления,
        // так как в адаптере стоит проверка isCreator.
    }

    @Override
    public void onShowCredentialsClick(FamilyMemberAdapter.FamilyMember member) {
        // Пустая реализация
    }

    // ▼▼▼ РЕАЛИЗАЦИЯ НОВОГО МЕТОДА ИНТЕРФЕЙСА ▼▼▼
    @Override
    public void onMemberExpanded(View view) {
        scrollToViewCenter(view);
    }
    // ▲▲▲

    // ▼▼▼ ТОТ ЖЕ МЕТОД СКРОЛЛА (Копия из FamilySettingsActivity) ▼▼▼
    private void scrollToViewCenter(View view) {
        // 1. Ищем родительский скролл
        View parent = (View) view.getParent();
        while (parent != null && !(parent instanceof android.widget.ScrollView) && !(parent instanceof androidx.core.widget.NestedScrollView)) {
            parent = (View) parent.getParent();
        }

        if (parent != null) {
            // ▼▼▼ ИСПРАВЛЕНИЕ: Создаем FINAL переменную для использования внутри лямбды ▼▼▼
            final android.view.ViewGroup finalParent = (android.view.ViewGroup) parent;
            // ▲▲▲

            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                if (view == null) return;

                // Вычисляем координаты
                int top = view.getTop();
                View current = (View) view.getParent();

                // В цикле используем finalParent для сравнения
                while (current != null && current != finalParent) {
                    top += current.getTop();
                    current = (View) current.getParent();
                }

                int scrollViewHeight = finalParent.getHeight(); // Используем finalParent
                int viewHeight = view.getHeight();

                int targetY = top - (scrollViewHeight / 2) + (viewHeight / 2);

                // Скроллим finalParent
                if (finalParent instanceof android.widget.ScrollView) {
                    ((android.widget.ScrollView) finalParent).smoothScrollTo(0, targetY);
                } else if (finalParent instanceof androidx.core.widget.NestedScrollView) {
                    ((androidx.core.widget.NestedScrollView) finalParent).smoothScrollTo(0, targetY);
                }
            }, 300);
        }
    }
    private void initViews() {
        ivExit = findViewById(R.id.iv_exit);
        progressBar = findViewById(R.id.progress_bar);

        // ▼▼▼ ИЗМЕНЕНИЕ ЗДЕСЬ: Заменяем Toast на Intent ▼▼▼
        btnTaskHistory = findViewById(R.id.btn_task_history);
        btnTaskHistory.setOnClickListener(v -> {
            startActivity(new Intent(ChildFamilyViewActivity.this, TaskHistoryActivity.class));
        });
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

        rvAdultsList = findViewById(R.id.rv_adults_list);
        rvChildrenList = findViewById(R.id.rv_children_list);
        tvNoChildrenPlaceholder = findViewById(R.id.tv_no_children_placeholder);
        dividerChildren = findViewById(R.id.divider_children);
        tvChildrenHeader = findViewById(R.id.tv_children_header);

        ivExit.setOnClickListener(v -> finish());
    }

// (в ChildFamilyViewActivity.java)

// (в ChildFamilyViewActivity.java)

    private void setupAdapters() {
        // ▼▼▼ ИЗМЕНЕНИЕ: Передаем sharedViewModel и this (LifecycleOwner) в конструктор ▼▼▼
        adultsAdapter = new FamilyMemberAdapter(this, currentUser.getUid(), familyCreatorId, sharedViewModel, this);
        childrenAdapter = new FamilyMemberAdapter(this, currentUser.getUid(), familyCreatorId, sharedViewModel, this);
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

        rvAdultsList.setLayoutManager(new LinearLayoutManager(this));
        rvAdultsList.setAdapter(adultsAdapter);
        rvAdultsList.setNestedScrollingEnabled(false);

        rvChildrenList.setLayoutManager(new LinearLayoutManager(this));
        rvChildrenList.setAdapter(childrenAdapter);
        rvChildrenList.setNestedScrollingEnabled(false);
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (familyListener != null) {
            familyListener.remove();
        }
    }

    private void checkUserFamilyStatus() {
        progressBar.setVisibility(View.VISIBLE);

        db.collection("users_family").document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    progressBar.setVisibility(View.GONE);
                    if (documentSnapshot.exists() && documentSnapshot.contains("familyId") && documentSnapshot.getString("familyId") != null) {
                        familyId = documentSnapshot.getString("familyId");
                        listenToFamilyUpdates();
                    } else {
                        Toast.makeText(this, "Вы не состоите в семье", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Log.e(TAG, "Error checking user family status", e);
                    Toast.makeText(this, "Не удалось проверить статус семьи.", Toast.LENGTH_SHORT).show();
                });
    }

// (в ChildFamilyViewActivity.java)

// (в ChildFamilyViewActivity.java)

    private void listenToFamilyUpdates() {
        if (familyId == null || familyId.isEmpty()) return;

        familyListener = db.collection("family_family").document(familyId)
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) { Log.w(TAG, "Listen failed.", e); return; }

                    if (snapshot != null && snapshot.exists()) {
                        familyCreatorId = snapshot.getString("creatorId");

                        // ▼▼▼ ИЗМЕНЕНИЕ: Обновляем familyCreatorId И передаем viewModel/lifecycleOwner ▼▼▼
                        adultsAdapter = new FamilyMemberAdapter(this, currentUser.getUid(), familyCreatorId, sharedViewModel, this);
                        childrenAdapter = new FamilyMemberAdapter(this, currentUser.getUid(), familyCreatorId, sharedViewModel, this);
                        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

                        rvAdultsList.setAdapter(adultsAdapter);
                        rvChildrenList.setAdapter(childrenAdapter);

                        List<Map<String, Object>> adults = (List<Map<String, Object>>) snapshot.get("members");
                        updateMembersList(adults, "adult", adultsAdapter);

                        List<Map<String, Object>> children = (List<Map<String, Object>>) snapshot.get("children");
                        updateMembersList(children, "child", childrenAdapter);

                        boolean hasChildren = children != null && !children.isEmpty();
                        tvChildrenHeader.setVisibility(hasChildren ? View.VISIBLE : View.GONE);
                        dividerChildren.setVisibility(hasChildren ? View.VISIBLE : View.GONE);
                        rvChildrenList.setVisibility(hasChildren ? View.VISIBLE : View.GONE);
                        tvNoChildrenPlaceholder.setVisibility(hasChildren ? View.GONE : View.VISIBLE);

                    } else {
                        Log.d(TAG, "Семья была удалена или не найдена");
                        if (familyListener != null) familyListener.remove();
                        finish();
                    }
                });
    }

    private void updateMembersList(List<Map<String, Object>> memberRefs, String defaultRole, FamilyMemberAdapter adapter) {
        if (memberRefs == null || memberRefs.isEmpty()) {
            adapter.setMembers(new ArrayList<>());
            return;
        }

        // ▼▼▼ ИСПРАВЛЕНИЕ: Объявляем переменную как final ▼▼▼
        final Map<String, List<String>> uidToDisplayRolesMap = new HashMap<>();
        List<Task<DocumentSnapshot>> tasks = new ArrayList<>();

        for (Map<String, Object> memberMap : memberRefs) {
            String userId = (String) memberMap.get("userId");
            Object rolesObj = memberMap.get("roles");
            List<String> displayRoles = null;
            if (rolesObj instanceof List) {
                displayRoles = (List<String>) rolesObj;
            }

            if (userId != null) {
                tasks.add(db.collection("users_family").document(userId).get());
                if (displayRoles != null) {
                    uidToDisplayRolesMap.put(userId, displayRoles);
                } else {
                    uidToDisplayRolesMap.put(userId, new ArrayList<>());
                }
            }
        }

        if (tasks.isEmpty()) {
            adapter.setMembers(new ArrayList<>());
            return;
        }

        // ▼▼▼ ИСПРАВЛЕНИЕ: Создаем final копии параметров ▼▼▼
        final FamilyMemberAdapter finalAdapter = adapter;
        final String finalDefaultRole = defaultRole;

        Tasks.whenAllSuccess(tasks).addOnSuccessListener(results -> {
            List<FamilyMemberAdapter.FamilyMember> memberList = new ArrayList<>();
            for (Object res : results) {
                DocumentSnapshot userDoc = (DocumentSnapshot) res;
                if (userDoc.exists()) {
                    String internalRole = finalDefaultRole; // Используем final копию

                    if (userDoc.getId().equals(familyCreatorId)) {
                        internalRole = "creator";
                    }
                    if (Boolean.TRUE.equals(userDoc.getBoolean("isChild"))) {
                        internalRole = "child";
                    }

                    List<String> displayRoles = uidToDisplayRolesMap.get(userDoc.getId());

                    FamilyMemberAdapter.FamilyMember member = new FamilyMemberAdapter.FamilyMember(
                            userDoc.getId(),
                            userDoc.getString("username"),
                            userDoc.getString("photoUrl"),
                            internalRole,
                            displayRoles
                    );
                    memberList.add(member);
                }
            }
            finalAdapter.setMembers(memberList); // Используем final копию
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Failed to fetch member details", e);
        });
    }    @Override
    public void onRolesUpdated(FamilyMemberAdapter.FamilyMember member, List<String> newRoles) {
        // Оставляем пустым. Ребенок не может менять роли.
    }

    // ▼▼▼ МЕТОД onRemoveClick УДАЛЕН ▼▼▼
    // @Override
    // public void onRemoveClick(FamilyMemberAdapter.FamilyMember member) { ... }
    // ▲▲▲ КОНЕЦ ▲▲▲
}