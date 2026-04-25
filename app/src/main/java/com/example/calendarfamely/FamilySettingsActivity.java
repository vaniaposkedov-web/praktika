package com.example.calendarfamely;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.transition.Fade;
import androidx.transition.TransitionManager;
import androidx.transition.TransitionSet;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FamilySettingsActivity extends AppCompatActivity implements FamilyMemberAdapter.OnMemberClickListener {

    private static final String TAG = "FamilySettingsActivity";

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private ListenerRegistration familyListener;
    private FirebaseUser currentUser;

    private LinearLayout initialViewContainer;
    private LinearLayout familyManagementContainer;
    private MaterialButton btnCreateFamily;
    private ImageView ivExit;
    private ProgressBar progressBar;

    private LinearLayout btnAddAdult;
    private LinearLayout btnCreateChildProfile;

    private MaterialCardView cardCreateChild;
    private TextInputEditText etChildUsername, etChildEmail, etChildPassword;
    private MaterialButton btnConfirmCreateChild, btnCancelCreateChild;

    private String familyId;
    private String familyCreatorId = ""; // ID создателя семьи

    private MaterialCardView cardParentalControl;
    private LinearLayout btnParentalControl;

    private RecyclerView rvAdultsList;
    private RecyclerView rvChildrenList;
    private FamilyMemberAdapter adultsAdapter;
    private FamilyMemberAdapter childrenAdapter;
    private TextView tvNoChildrenPlaceholder;
    private View dividerChildren;
    private SharedViewModel sharedViewModel;
    private TextView tvChildrenHeader;

    private List<Map<String, Object>> currentAdultsMapList = new ArrayList<>();
    private List<Map<String, Object>> currentChildrenMapList = new ArrayList<>();
    private MaterialCardView cardTaskHistory;
    private LinearLayout btnTaskHistory;


    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_family_settings);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        // ▼▼▼ НОВЫЙ БЛОК: Инициализация ViewModel ▼▼▼
        // (Требует import androidx.lifecycle.ViewModelProvider;)
        sharedViewModel = new ViewModelProvider(this).get(SharedViewModel.class);
        // ▲▲▲ КОНЕЦ ▲▲▲

        initViews();
        setupClickListeners();
        setupAdapters();
        checkUserFamilyStatus();
    }

    @Override
    public void onRemoveMemberClick(FamilyMemberAdapter.FamilyMember member) {
        if (familyId == null) return;

        // Показываем диалог подтверждения
        new AlertDialog.Builder(this)
                .setTitle("Удаление участника")
                .setMessage("Вы уверены, что хотите исключить " + member.getName() + " из семьи?")
                .setPositiveButton("Исключить", (dialog, which) -> {
                    removeMemberFromFamily(member);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    // 1. Реализация метода интерфейса
    @Override
    public void onShowCredentialsClick(FamilyMemberAdapter.FamilyMember member) {
        showCredentialsDialog(member);
    }

    // ▼▼▼ РЕАЛИЗАЦИЯ НОВОГО МЕТОДА ИНТЕРФЕЙСА ▼▼▼
    @Override
    public void onMemberExpanded(View view) {
        scrollToViewCenter(view);
    }
    // ▲▲▲

    // ▼▼▼ ВСПОМОГАТЕЛЬНЫЙ МЕТОД: Плавный скролл к центру экрана ▼▼▼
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
    }    // ▲▲▲

    // 2. Метод показа диалога
    private void showCredentialsDialog(FamilyMemberAdapter.FamilyMember member) {
        if (member == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_child_credentials, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }

        // Находим основные View
        View containerEmail = dialogView.findViewById(R.id.container_email);
        TextView tvHiddenEmail = dialogView.findViewById(R.id.tv_hidden_email);
        View overlayEmail = dialogView.findViewById(R.id.overlay_email);

        View containerPassword = dialogView.findViewById(R.id.container_password);
        TextView tvHiddenPassword = dialogView.findViewById(R.id.tv_hidden_password);
        View overlayPassword = dialogView.findViewById(R.id.overlay_password);

        // View для смены пароля
        MaterialButton btnToggleChangePass = dialogView.findViewById(R.id.btn_toggle_change_password);
        LinearLayout llChangePassContainer = dialogView.findViewById(R.id.ll_change_password_container);
        TextInputEditText etNewPassword = dialogView.findViewById(R.id.et_new_password);
        MaterialButton btnSaveNewPassword = dialogView.findViewById(R.id.btn_save_new_password);
        MaterialButton btnClose = dialogView.findViewById(R.id.btn_close_dialog);

        // Загружаем данные
        db.collection("users_family").document(member.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String email = doc.getString("email");
                        tvHiddenEmail.setText(email != null ? email : "Нет email");

                        // Логика EMAIL: Нажал -> Раскрыл -> Нажал -> Скопировал
                        setupRevealLogic(containerEmail, overlayEmail, tvHiddenEmail, "Email");

                        // Логика ПАРОЛЬ (только заглушка): Нажал -> Раскрыл -> Нажал -> Копировал предупреждение
                        containerPassword.setOnClickListener(v -> {
                            if (overlayPassword.getVisibility() == View.VISIBLE) {
                                overlayPassword.setVisibility(View.GONE);
                                tvHiddenPassword.setVisibility(View.VISIBLE);
                            } else {
                                copyToClipboard("Система", "Пароль скрыт настройками безопасности Firebase");
                            }
                        });
                    } else {
                        tvHiddenEmail.setText("Ошибка загрузки");
                    }
                });

        // Логика кнопки "Сменить пароль" (Показать/Скрыть форму)
        btnToggleChangePass.setOnClickListener(v -> {
            if (llChangePassContainer.getVisibility() == View.VISIBLE) {
                // Скрыть
                TransitionManager.beginDelayedTransition((ViewGroup) dialogView);
                llChangePassContainer.setVisibility(View.GONE);
                btnToggleChangePass.setText("Сменить пароль");
                btnToggleChangePass.setIconResource(R.drawable.ic_edit_white);
            } else {
                // Показать
                TransitionManager.beginDelayedTransition((ViewGroup) dialogView);
                llChangePassContainer.setVisibility(View.VISIBLE);
                btnToggleChangePass.setText("Отмена");
                btnToggleChangePass.setIconResource(R.drawable.ic_close);
                // Фокус на ввод
                etNewPassword.requestFocus();
            }
        });

        // Логика кнопки "Сохранить новый пароль"
        btnSaveNewPassword.setOnClickListener(v -> {
            String newPass = etNewPassword.getText().toString().trim();

            if (newPass.length() < 6) {
                Toast.makeText(this, "Пароль должен быть не менее 6 символов", Toast.LENGTH_SHORT).show();
                return;
            }

            // Сохраняем новый пароль в Firestore
            updateChildPasswordInDatabase(member.getUid(), newPass, dialog);
        });

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    // Метод для обновления пароля в базе данных
    private void updateChildPasswordInDatabase(String childUid, String newPassword, AlertDialog dialog) {
        // Поскольку мы не можем сменить Auth пароль напрямую без Admin SDK,
        // мы сохраняем его в поле 'tempPassword'.
        // Вы (родитель) увидите этот пароль в базе данных Firebase Console,
        // и сможете сообщить его ребенку, если в будущем настроите миграцию.

        Map<String, Object> updates = new HashMap<>();
        updates.put("tempPassword", newPassword);
        updates.put("passwordUpdateRequested", true); // Флаг, что пароль был изменен родителем
        updates.put("passwordUpdatedAt", FieldValue.serverTimestamp());

        progressBar.setVisibility(View.VISIBLE);

        db.collection("users_family").document(childUid)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Новый пароль сохранен для этого пользователя", Toast.LENGTH_LONG).show();
                    dialog.dismiss();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Ошибка сохранения: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
    // 3. Вспомогательный метод для логики раскрытия/копирования
    private void setupRevealLogic(View container, View overlay, TextView hiddenText, String label) {
        container.setOnClickListener(v -> {
            if (overlay.getVisibility() == View.VISIBLE) {
                // Первое нажатие - убираем блюр
                overlay.setVisibility(View.GONE);
                hiddenText.setVisibility(View.VISIBLE);
            } else {
                // Второе нажатие - копируем
                copyToClipboard(label, hiddenText.getText().toString());
            }
        });
    }

    // 4. Вспомогательный метод копирования
    private void copyToClipboard(String label, String text) {
        android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(android.content.Context.CLIPBOARD_SERVICE);
        android.content.ClipData clip = android.content.ClipData.newPlainText(label, text);
        if (clipboard != null) {
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, label + " скопировано в буфер обмена", Toast.LENGTH_SHORT).show();
        }
    }

    private void removeMemberFromFamily(FamilyMemberAdapter.FamilyMember member) {
        progressBar.setVisibility(View.VISIBLE);

        // 1. Используем временные переменные для поиска
        String tempListName = null;
        List<Map<String, Object>> tempListToUpdate = null;
        boolean found = false;

        // Проверяем во взрослых
        List<Map<String, Object>> adultsCopy = new ArrayList<>(currentAdultsMapList);
        for (Map<String, Object> map : adultsCopy) {
            if (member.getUid().equals(map.get("userId"))) {
                found = true;
                tempListName = "members";
                tempListToUpdate = adultsCopy;
                break;
            }
        }

        // Если не нашли, проверяем в детях
        if (!found) {
            List<Map<String, Object>> childrenCopy = new ArrayList<>(currentChildrenMapList);
            for (Map<String, Object> map : childrenCopy) {
                if (member.getUid().equals(map.get("userId"))) {
                    found = true;
                    tempListName = "children";
                    tempListToUpdate = childrenCopy;
                    break;
                }
            }
        }

        if (!found || tempListName == null || tempListToUpdate == null) {
            progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Участник не найден в списках.", Toast.LENGTH_SHORT).show();
            return;
        }

        // ▼▼▼ ИСПРАВЛЕНИЕ: Создаем FINAL копии ▼▼▼
        final String finalListName = tempListName;
        final List<Map<String, Object>> finalListToUpdate = tempListToUpdate;
        // ▲▲▲

        // 2. Удаляем элемент из финального списка
        // (Используем removeIf для надежности)
        finalListToUpdate.removeIf(m -> member.getUid().equals(m.get("userId")));

        WriteBatch batch = db.batch();

        // 3. Обновляем документ семьи
        DocumentReference familyRef = db.collection("family_family").document(familyId);
        batch.update(familyRef, finalListName, finalListToUpdate);

        // 4. Обновляем документ пользователя
        DocumentReference userRef = db.collection("users_family").document(member.getUid());
        batch.update(userRef, "familyId", null);

        batch.commit()
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Участник исключен", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }// (в FamilySettingsActivity.java)

    private void initViews() {
        initialViewContainer = findViewById(R.id.initial_view_container);
        familyManagementContainer = findViewById(R.id.family_management_container);
        btnCreateFamily = findViewById(R.id.btn_create_family);
        ivExit = findViewById(R.id.iv_exit);
        progressBar = findViewById(R.id.progress_bar);

        btnAddAdult = findViewById(R.id.btn_add_adult);
        btnCreateChildProfile = findViewById(R.id.btn_create_child_profile);

        cardCreateChild = findViewById(R.id.card_create_child);
        etChildUsername = findViewById(R.id.et_child_username);
        etChildEmail = findViewById(R.id.et_child_email);
        etChildPassword = findViewById(R.id.et_child_password);
        btnConfirmCreateChild = findViewById(R.id.btn_confirm_create_child);
        btnCancelCreateChild = findViewById(R.id.btn_cancel_create_child);

        cardParentalControl = findViewById(R.id.card_parental_control);
        btnParentalControl = findViewById(R.id.btn_parental_control);

        // ▼▼▼ НОВЫЙ БЛОК ▼▼▼
        cardTaskHistory = findViewById(R.id.card_task_history);
        btnTaskHistory = findViewById(R.id.btn_task_history);
        // ▲▲▲ КОНЕЦ ▲▲▲

        rvAdultsList = findViewById(R.id.rv_adults_list);
        rvChildrenList = findViewById(R.id.rv_children_list);
        tvNoChildrenPlaceholder = findViewById(R.id.tv_no_children_placeholder);
        dividerChildren = findViewById(R.id.divider_children);
        tvChildrenHeader = findViewById(R.id.tv_children_header);
    }
// (в FamilySettingsActivity.java)

// (в FamilySettingsActivity.java)

    private void setupClickListeners() {
        ivExit.setOnClickListener(v -> finish());
        btnAddAdult.setOnClickListener(v -> startActivity(new Intent(FamilySettingsActivity.this, AddAdultActivity.class)));
        btnCreateFamily.setOnClickListener(v -> createFamily());
        btnCreateChildProfile.setOnClickListener(v -> toggleCreateChildForm());
        btnCancelCreateChild.setOnClickListener(v -> toggleCreateChildForm());
        btnConfirmCreateChild.setOnClickListener(v -> createChildProfile());
        btnParentalControl.setOnClickListener(v -> checkPinAndProceed());

        // ▼▼▼ ИЗМЕНЕНИЕ ЗДЕСЬ: Заменяем Toast на Intent ▼▼▼
        btnTaskHistory.setOnClickListener(v -> {
            startActivity(new Intent(FamilySettingsActivity.this, TaskHistoryActivity.class));
        });
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
    }

// (в FamilySettingsActivity.java)

    private void setupAdapters() {
        // ▼▼▼ ИЗМЕНЕНИЕ: Передаем sharedViewModel в конструктор ▼▼▼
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
    private void checkPinAndProceed() {
        if (familyId == null || familyId.isEmpty()) {
            Toast.makeText(this, "ID семьи не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        db.collection("family_family").document(familyId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    progressBar.setVisibility(View.GONE);
                    Intent intent = new Intent(FamilySettingsActivity.this, PinEntryActivity.class);
                    intent.putExtra("FAMILY_ID", familyId);

                    if (documentSnapshot.contains("parentalPinHash")) {
                        intent.putExtra("MODE", "confirm");
                    } else {
                        intent.putExtra("MODE", "create");
                    }
                    startActivity(intent);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Ошибка при проверке PIN-кода", Toast.LENGTH_SHORT).show();
                });
    }

    private void toggleCreateChildForm() {
        TransitionManager.beginDelayedTransition((ViewGroup) cardCreateChild.getParent(), new TransitionSet().addTransition(new Fade()));
        if (cardCreateChild.getVisibility() == View.GONE) {
            cardCreateChild.setVisibility(View.VISIBLE);
            btnCreateChildProfile.setEnabled(false);
        } else {
            cardCreateChild.setVisibility(View.GONE);
            btnCreateChildProfile.setEnabled(true);
        }
    }

    private void createChildProfile() {
        String name = etChildUsername.getText().toString().trim();
        String email = etChildEmail.getText().toString().trim();
        String password = etChildPassword.getText().toString().trim();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Пожалуйста, заполните все поля", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Введите корректный email", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "Пароль должен быть не менее 6 символов", Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentUser == null || familyId == null) {
            Toast.makeText(this, "Ошибка аутентификации родителя или ID семьи.", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        FirebaseOptions options = FirebaseApp.getInstance().getOptions();
        String tempAppName = "tempChildCreation-" + UUID.randomUUID().toString();
        FirebaseApp tempApp = FirebaseApp.initializeApp(getApplicationContext(), options, tempAppName);
        FirebaseAuth tempAuth = FirebaseAuth.getInstance(tempApp);

        tempAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null && task.getResult().getUser() != null) {
                        FirebaseUser childUser = task.getResult().getUser();
                        String childUid = childUser.getUid();

                        WriteBatch batch = db.batch();

                        Map<String, Object> childData = new HashMap<>();
                        childData.put("username", name);
                        childData.put("email", email);
                        childData.put("familyId", familyId);
                        childData.put("parentUid", currentUser.getUid());
                        childData.put("isChild", true);
                        childData.put("registrationTimestamp", FieldValue.serverTimestamp());
                        childData.put("photoUrl", "");
                        batch.set(db.collection("users_family").document(childUid), childData);

                        Map<String, Object> childMember = new HashMap<>();
                        childMember.put("userId", childUid);
                        childMember.put("roles", new ArrayList<>());
                        batch.update(db.collection("family_family").document(familyId), "children", FieldValue.arrayUnion(childMember));

                        batch.commit().addOnSuccessListener(aVoid -> {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(this, "Профиль ребенка успешно создан!", Toast.LENGTH_SHORT).show();
                            toggleCreateChildForm();
                            etChildUsername.setText("");
                            etChildEmail.setText("");
                            etChildPassword.setText("");
                        }).addOnFailureListener(e -> {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(this, "Не удалось сохранить данные ребенка.", Toast.LENGTH_SHORT).show();
                            childUser.delete();
                        });

                    } else {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "Не удалось создать аккаунт: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                    tempApp.delete();
                });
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
        initialViewContainer.setVisibility(View.GONE);
        familyManagementContainer.setVisibility(View.GONE);

        db.collection("users_family").document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    progressBar.setVisibility(View.GONE);
                    if (documentSnapshot.exists() && documentSnapshot.contains("familyId") && documentSnapshot.getString("familyId") != null) {
                        familyManagementContainer.setVisibility(View.VISIBLE);
                        familyId = documentSnapshot.getString("familyId");
                        listenToFamilyUpdates();
                    } else {
                        initialViewContainer.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    initialViewContainer.setVisibility(View.VISIBLE);
                    Log.e(TAG, "Error checking user family status", e);
                    Toast.makeText(this, "Не удалось проверить статус семьи.", Toast.LENGTH_SHORT).show();
                });
    }

// (в FamilySettingsActivity.java)

    private void listenToFamilyUpdates() {
        if (familyId == null || familyId.isEmpty()) return;

        familyListener = db.collection("family_family").document(familyId)
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) { Log.w(TAG, "Listen failed.", e); return; }

                    if (snapshot != null && snapshot.exists()) {
                        familyCreatorId = snapshot.getString("creatorId");

                        // ▼▼▼ ИЗМЕНЕНИЕ: Обновляем familyCreatorId И передаем viewModel ▼▼▼
                        adultsAdapter = new FamilyMemberAdapter(this, currentUser.getUid(), familyCreatorId, sharedViewModel, this);
                        childrenAdapter = new FamilyMemberAdapter(this, currentUser.getUid(), familyCreatorId, sharedViewModel, this);
                        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

                        rvAdultsList.setAdapter(adultsAdapter);
                        rvChildrenList.setAdapter(childrenAdapter);

                        currentAdultsMapList = (List<Map<String, Object>>) snapshot.get("members");
                        updateMembersList(currentAdultsMapList, "adult", adultsAdapter);

                        currentChildrenMapList = (List<Map<String, Object>>) snapshot.get("children");
                        updateMembersList(currentChildrenMapList, "child", childrenAdapter);

                        boolean hasChildren = currentChildrenMapList != null && !currentChildrenMapList.isEmpty();
                        cardParentalControl.setVisibility(hasChildren ? View.VISIBLE : View.GONE);
                        tvChildrenHeader.setVisibility(hasChildren ? View.VISIBLE : View.GONE);
                        dividerChildren.setVisibility(hasChildren ? View.VISIBLE : View.GONE);
                        rvChildrenList.setVisibility(hasChildren ? View.VISIBLE : View.GONE);
                        tvNoChildrenPlaceholder.setVisibility(hasChildren ? View.GONE : View.VISIBLE);

                        // Показываем кнопку "История Задач" только если есть семья
                        cardTaskHistory.setVisibility(View.VISIBLE);

                    } else {
                        Log.d(TAG, "Семья была удалена или не найдена");
                        initialViewContainer.setVisibility(View.VISIBLE);
                        familyManagementContainer.setVisibility(View.GONE);
                        cardTaskHistory.setVisibility(View.GONE); // Прячем кнопку, если семьи нет
                        if (familyListener != null) familyListener.remove();
                    }
                });
    }
    private void updateMembersList(List<Map<String, Object>> memberRefs, String defaultRole, FamilyMemberAdapter adapter) {
        if (memberRefs == null || memberRefs.isEmpty()) {
            adapter.setMembers(new ArrayList<>());
            return;
        }

        // ▼▼▼ ИСПРАВЛЕНИЕ: Сохраняем текущее состояние expanded ▼▼▼
        final Map<String, Boolean> expandedStateMap = new HashMap<>();
        if (adapter != null) {
            for (FamilyMemberAdapter.FamilyMember oldMember : adapter.getMembers()) {
                if (oldMember.isExpanded()) {
                    expandedStateMap.put(oldMember.getUid(), true);
                }
            }
        }

        List<Task<DocumentSnapshot>> tasks = new ArrayList<>();
        // ▼▼▼ ИСПРАВЛЕНИЕ: Объявляем переменную как final, чтобы использовать в лямбде ▼▼▼
        final Map<String, List<String>> uidToDisplayRolesMap = new HashMap<>();

        for (Map<String, Object> memberMap : memberRefs) {
            String userId = (String) memberMap.get("userId");
            List<String> displayRoles = (List<String>) memberMap.get("roles");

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

        // ▼▼▼ ИСПРАВЛЕНИЕ: Создаем final копии параметров для использования внутри лямбды ▼▼▼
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

                    // Используем final карту
                    List<String> displayRoles = uidToDisplayRolesMap.get(userDoc.getId());

                    FamilyMemberAdapter.FamilyMember member = new FamilyMemberAdapter.FamilyMember(
                            userDoc.getId(),
                            userDoc.getString("username"),
                            userDoc.getString("photoUrl"),
                            internalRole,
                            displayRoles
                    );

                    if (expandedStateMap.containsKey(member.getUid())) {
                        member.setExpanded(true);
                    }

                    memberList.add(member);
                }
            }
            finalAdapter.setMembers(memberList); // Используем final копию
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Failed to fetch member details", e);
        });
    }



    @Override
    public void onRolesUpdated(FamilyMemberAdapter.FamilyMember member, List<String> newRoles) {
        if (familyId == null) return;

        // 1. Немедленно обновляем UI
        member.setDisplayRoles(newRoles);

        int position = adultsAdapter.findPositionByUid(member.getUid());
        if (position != -1) {
            adultsAdapter.notifyItemChanged(position, "ROLES_UPDATED");
        } else {
            position = childrenAdapter.findPositionByUid(member.getUid());
            if (position != -1) {
                childrenAdapter.notifyItemChanged(position, "ROLES_UPDATED");
            }
        }

        // 2. Логика поиска списка (используем временные переменные)
        String tempListName = null;
        List<Map<String, Object>> tempListToUpdate = null;
        boolean found = false;

        // Ищем во взрослых
        List<Map<String, Object>> adultsCopy = new ArrayList<>(currentAdultsMapList);
        for (Map<String, Object> map : adultsCopy) {
            if (member.getUid().equals(map.get("userId"))) {
                map.put("roles", newRoles);
                found = true;
                tempListName = "members";
                tempListToUpdate = adultsCopy;
                break;
            }
        }

        // Ищем в детях
        if (!found) {
            List<Map<String, Object>> childrenCopy = new ArrayList<>(currentChildrenMapList);
            for (Map<String, Object> map : childrenCopy) {
                if (member.getUid().equals(map.get("userId"))) {
                    map.put("roles", newRoles);
                    found = true;
                    tempListName = "children";
                    tempListToUpdate = childrenCopy;
                    break;
                }
            }
        }

        if (!found || tempListName == null || tempListToUpdate == null) {
            Toast.makeText(this, "Ошибка: участник не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        // ▼▼▼ ИСПРАВЛЕНИЕ: Создаем FINAL копии для использования в лямбдах ▼▼▼
        final String finalListName = tempListName;
        final List<Map<String, Object>> finalListToUpdate = tempListToUpdate;
        // ▲▲▲

        db.collection("family_family").document(familyId)
                .update(finalListName, finalListToUpdate) // Используем final переменные
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Firebase roles updated successfully for list: " + finalListName);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Ошибка сохранения: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }    private void createFamily() {
        if (currentUser != null) {
            updateFamilyAndUser(currentUser.getUid());
        } else {
            Toast.makeText(this, "Пользователь не авторизован.", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateFamilyAndUser(String userId) {
        progressBar.setVisibility(View.VISIBLE);
        btnCreateFamily.setEnabled(false);

        String newFamilyId = db.collection("family_family").document().getId();
        Map<String, Object> familyData = new HashMap<>();
        familyData.put("createdAt", FieldValue.serverTimestamp());
        familyData.put("creatorId", userId);

        Map<String, Object> creatorMember = new HashMap<>();
        creatorMember.put("userId", userId);
        creatorMember.put("roles", new ArrayList<>());

        familyData.put("members", Collections.singletonList(creatorMember));
        familyData.put("children", new ArrayList<>());

        db.collection("family_family").document(newFamilyId).set(familyData)
                .addOnSuccessListener(aVoid -> {
                    db.collection("users_family").document(userId)
                            .update("familyId", newFamilyId)
                            .addOnSuccessListener(aVoid1 -> {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(this, "Семья успешно создана.", Toast.LENGTH_SHORT).show();
                                startTransitionAnimation();
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                btnCreateFamily.setEnabled(true);
                                Toast.makeText(this, "Не удалось обновить профиль пользователя.", Toast.LENGTH_SHORT).show();
                                Log.e(TAG, "Error updating user profile", e);
                            });
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    btnCreateFamily.setEnabled(true);
                    Toast.makeText(this, "Не удалось создать семью.", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Error creating family", e);
                });
    }

    private void startTransitionAnimation() {
        Animation fadeOut = AnimationUtils.loadAnimation(this, R.anim.fade_out_slide_up);
        initialViewContainer.startAnimation(fadeOut);

        fadeOut.setAnimationListener(new Animation.AnimationListener() {
            @Override
            public void onAnimationStart(Animation animation) {}

            @Override
            public void onAnimationEnd(Animation animation) {
                initialViewContainer.setVisibility(View.GONE);
                Animation fadeIn = AnimationUtils.loadAnimation(FamilySettingsActivity.this, R.anim.fade_in_slide_down);
                familyManagementContainer.setVisibility(View.VISIBLE);
                familyManagementContainer.startAnimation(fadeIn);
                checkUserFamilyStatus();
            }

            @Override
            public void onAnimationRepeat(Animation animation) {}
        });
    }
}