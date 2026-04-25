package com.example.calendarfamely;

import android.Manifest;
import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class AddAdultActivity extends AppCompatActivity {

    private static final int PERMISSIONS_REQUEST_READ_CONTACTS = 100;
    private static final long SEARCH_DELAY_MS = 600;
    private static final String TAG = "SEARCH_DEBUG";

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private RecyclerView rvUsers;
    private TextInputEditText etSearch;
    private TextInputLayout searchInputLayout;

    // --- НОВЫЕ ЭЛЕМЕНТЫ ПЕРЕКЛЮЧАТЕЛЯ ---
    private MaterialCardView btnModeGlobal, btnModeContacts;
    private TextView tvModeGlobal, tvModeContacts;
    private View activeModeButton;
    // ------------------------------------

    private ProgressBar progressBar;
    private TextView tvNoResults;
    private ImageView ivBack;

    private UserSearchAdapter adapter;
    private final List<SearchedUser> displayedUserList = new ArrayList<>();
    private final List<SearchedUser> allPhoneContacts = new ArrayList<>();
    private final List<String> pendingInviteIds = new ArrayList<>();

    private String currentUserName;
    private String currentUserFamilyId;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    private boolean isContactsMode = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_adult);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        initViews();
        fetchCurrentUserAndFamilyData();
        setupListeners();
    }

    private void initViews() {
        rvUsers = findViewById(R.id.rv_users);
        etSearch = findViewById(R.id.et_search);
        searchInputLayout = findViewById(R.id.search_input_layout);

        // --- ИНИЦИАЛИЗАЦИЯ НОВЫХ КНОПОК ---
        btnModeGlobal = findViewById(R.id.btn_mode_global);
        btnModeContacts = findViewById(R.id.btn_mode_contacts);
        tvModeGlobal = findViewById(R.id.tv_mode_global);
        tvModeContacts = findViewById(R.id.tv_mode_contacts);

        // Устанавливаем начальное активное состояние
        activeModeButton = btnModeGlobal;
        // ----------------------------------

        progressBar = findViewById(R.id.progress_bar_search);
        tvNoResults = findViewById(R.id.tv_no_results);
        ivBack = findViewById(R.id.iv_back);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupListeners() {
        ivBack.setOnClickListener(v -> onBackPressed());

        // --- НАСТРОЙКА КЛИКОВ И АНИМАЦИИ ПЕРЕКЛЮЧАТЕЛЯ ---
        setupClickAnimations(btnModeGlobal);
        setupClickAnimations(btnModeContacts);

        btnModeGlobal.setOnClickListener(v -> {
            if (activeModeButton == btnModeGlobal) return;
            switchMode(btnModeGlobal);
        });

        btnModeContacts.setOnClickListener(v -> {
            if (activeModeButton == btnModeContacts) return;
            switchMode(btnModeContacts);
        });
        // ------------------------------------------------

        // Ввод текста
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchHandler.removeCallbacks(searchRunnable);
            }
            @Override
            public void afterTextChanged(Editable s) {
                String query = s.toString().trim();

                if (isContactsMode) {
                    filterLocalContacts(query);
                } else {
                    if (query.length() >= 3) {
                        searchRunnable = () -> performGlobalSearch(query);
                        searchHandler.postDelayed(searchRunnable, SEARCH_DELAY_MS);
                    } else {
                        displayedUserList.clear();
                        if (adapter != null) adapter.setUsers(displayedUserList);
                        tvNoResults.setVisibility(View.GONE);
                    }
                }
            }
        });

        // Кнопка поиска на клавиатуре
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                return true;
            }
            return false;
        });
    }

    // --- МЕТОДЫ ПЕРЕКЛЮЧЕНИЯ РЕЖИМОВ (С АНИМАЦИЕЙ) ---

    private void switchMode(View clickedButton) {
        // 1. Анимация деактивации старой кнопки
        if (activeModeButton != null) {
            animateDeactivation((MaterialCardView) activeModeButton,
                    activeModeButton == btnModeGlobal ? tvModeGlobal : tvModeContacts);
        }

        // 2. Анимация активации новой кнопки
        animateActivation((MaterialCardView) clickedButton,
                clickedButton == btnModeGlobal ? tvModeGlobal : tvModeContacts);

        // 3. Обновление ссылки на активную кнопку
        activeModeButton = clickedButton;

        // 4. Логика приложения
        if (clickedButton == btnModeGlobal) {
            // РЕЖИМ: Глобальный поиск
            isContactsMode = false;
            // TalkBack: Озвучиваем смену режима
            btnModeGlobal.announceForAccessibility(getString(R.string.a11y_mode_global_selected));

            // Замена хардкода на ресурс
            searchInputLayout.setHint(getString(R.string.hint_search_global));

            etSearch.setText("");
            displayedUserList.clear();
            if (adapter != null) adapter.setUsers(displayedUserList);
            updateUI(false, true); // Скрываем "Ничего не найдено"
        } else {
            // РЕЖИМ: Контакты
            isContactsMode = true;
            // TalkBack: Озвучиваем смену режима
            btnModeContacts.announceForAccessibility(getString(R.string.a11y_mode_contacts_selected));

            // Замена хардкода на ресурс
            searchInputLayout.setHint(getString(R.string.hint_search_contacts));

            etSearch.setText("");
            checkPermissionsAndLoadContacts();
        }
    }
    private void animateActivation(MaterialCardView card, TextView text) {
        // Фон: Белый -> Цветной
        ValueAnimator cardAnimator = ValueAnimator.ofObject(new ArgbEvaluator(),
                ContextCompat.getColor(this, android.R.color.white),
                ContextCompat.getColor(this, R.color.tab_color_daily));
        cardAnimator.setDuration(300);
        cardAnimator.addUpdateListener(animator -> card.setCardBackgroundColor((int) animator.getAnimatedValue()));
        cardAnimator.start();

        // Текст: Цветной -> Белый
        ValueAnimator textAnimator = ValueAnimator.ofObject(new ArgbEvaluator(),
                ContextCompat.getColor(this, R.color.tab_color_daily),
                ContextCompat.getColor(this, android.R.color.white));
        textAnimator.setDuration(300);
        textAnimator.addUpdateListener(animator -> text.setTextColor((int) animator.getAnimatedValue()));
        textAnimator.start();
    }

    private void animateDeactivation(MaterialCardView card, TextView text) {
        // Фон: Цветной -> Белый
        ValueAnimator cardAnimator = ValueAnimator.ofObject(new ArgbEvaluator(),
                ContextCompat.getColor(this, R.color.tab_color_daily),
                ContextCompat.getColor(this, android.R.color.white));
        cardAnimator.setDuration(300);
        cardAnimator.addUpdateListener(animator -> card.setCardBackgroundColor((int) animator.getAnimatedValue()));
        cardAnimator.start();

        // Текст: Белый -> Цветной
        ValueAnimator textAnimator = ValueAnimator.ofObject(new ArgbEvaluator(),
                ContextCompat.getColor(this, android.R.color.white),
                ContextCompat.getColor(this, R.color.tab_color_daily));
        textAnimator.setDuration(300);
        textAnimator.addUpdateListener(animator -> text.setTextColor((int) animator.getAnimatedValue()));
        textAnimator.start();
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupClickAnimations(View view) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(150).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
                    break;
            }
            return false;
        });
    }

    // -----------------------------------------------------

    private void fetchCurrentUserAndFamilyData() {
        if (mAuth.getCurrentUser() == null) {
            Log.e(TAG, "Пользователь не авторизован");
            finish();
            return;
        }
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("users_family").document(userId).get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                currentUserName = documentSnapshot.getString("username");
                currentUserFamilyId = documentSnapshot.getString("familyId");

                Log.d(TAG, "Профиль загружен. Имя: " + currentUserName + ", FamilyID: " + currentUserFamilyId);

                if (currentUserFamilyId == null || currentUserFamilyId.isEmpty()) {
                    Toast.makeText(this, "Вы не состоите в семье", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }

                adapter = new UserSearchAdapter(new ArrayList<>(), pendingInviteIds, currentUserName, currentUserFamilyId);
                rvUsers.setAdapter(adapter);

                loadPendingInvitations();

            } else {
                Log.e(TAG, "Документ пользователя не найден!");
                Toast.makeText(this, "Ошибка профиля", Toast.LENGTH_SHORT).show();
                finish();
            }
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Ошибка сети при загрузке профиля: " + e.getMessage());
            finish();
        });
    }

    private void loadPendingInvitations() {
        db.collection("invitations")
                .whereEqualTo("familyId", currentUserFamilyId)
                .whereEqualTo("status", "pending")
                .whereEqualTo("type", "family")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Ошибка загрузки приглашений: " + e.getMessage());
                        return;
                    }
                    if (snapshots != null) {
                        pendingInviteIds.clear();
                        for (QueryDocumentSnapshot d : snapshots) {
                            String inviteeId = d.getString("inviteeId");
                            if (inviteeId != null) pendingInviteIds.add(inviteeId);
                        }
                        if (adapter != null) adapter.notifyDataSetChanged();
                    }
                });
    }

    private void performGlobalSearch(String rawQuery) {
        Log.d(TAG, "--- НАЧАЛО ПОИСКА: " + rawQuery + " ---");
        progressBar.setVisibility(View.VISIBLE);
        tvNoResults.setVisibility(View.GONE);

        String cleanQuery = rawQuery.trim();
        String digitsOnly = cleanQuery.replaceAll("[^0-9]", "");

        String phoneQuery = "";
        if (!digitsOnly.isEmpty()) {
            if (digitsOnly.startsWith("8")) phoneQuery = "+7" + digitsOnly.substring(1);
            else if (digitsOnly.startsWith("7")) phoneQuery = "+" + digitsOnly;
            else if (!cleanQuery.startsWith("+")) phoneQuery = "+" + digitsOnly;
            else phoneQuery = cleanQuery;
        }

        String nameQuery = "";
        if (cleanQuery.length() > 0) {
            nameQuery = cleanQuery.substring(0, 1).toUpperCase() + cleanQuery.substring(1);
        }

        String emailQuery = cleanQuery.toLowerCase();

        Log.d(TAG, "Параметры поиска: Name='" + nameQuery + "', Email='" + emailQuery + "', Phone='" + phoneQuery + "'");

        List<Task<QuerySnapshot>> tasks = new ArrayList<>();

        if (!nameQuery.isEmpty()) {
            tasks.add(db.collection("users_family")
                    .whereGreaterThanOrEqualTo("username", nameQuery)
                    .whereLessThanOrEqualTo("username", nameQuery + "\uf8ff")
                    .limit(5).get());
        }

        if (!emailQuery.isEmpty()) {
            tasks.add(db.collection("users_family")
                    .whereGreaterThanOrEqualTo("email", emailQuery)
                    .whereLessThanOrEqualTo("email", emailQuery + "\uf8ff")
                    .limit(5).get());
        }

        if (digitsOnly.length() >= 4) {
            tasks.add(db.collection("users_family")
                    .whereGreaterThanOrEqualTo("number", phoneQuery)
                    .whereLessThanOrEqualTo("number", phoneQuery + "\uf8ff")
                    .limit(5).get());
        }

        String finalPhoneQuery = phoneQuery;

        Tasks.whenAllSuccess(tasks).addOnSuccessListener(results -> {
            Log.d(TAG, "Запросы к БД завершены. Обработка...");

            displayedUserList.clear();
            Set<String> addedIds = new HashSet<>();

            for (Object res : results) {
                QuerySnapshot snap = (QuerySnapshot) res;
                Log.d(TAG, "Найдено записей в одном из запросов: " + snap.size());

                for (QueryDocumentSnapshot doc : snap) {
                    if (doc.getId().equals(mAuth.getCurrentUser().getUid()) || addedIds.contains(doc.getId())) continue;

                    SearchedUser u = new SearchedUser(doc.getString("username"), doc.getString("number"));
                    u.setUserId(doc.getId());
                    u.setPhotoUrl(doc.getString("photoUrl"));
                    u.setRegistered(true);

                    displayedUserList.add(u);
                    addedIds.add(doc.getId());
                }
            }

            if (displayedUserList.isEmpty() && digitsOnly.length() >= 10) {
                Log.d(TAG, "В БД пусто, добавляем возможность поделиться по номеру: " + finalPhoneQuery);
                SearchedUser u = new SearchedUser("Пользователь", finalPhoneQuery);
                u.setRegistered(false);
                displayedUserList.add(u);
            }

            if (adapter != null) {
                adapter.setUsers(displayedUserList);
            }

            updateUI(false, !displayedUserList.isEmpty());

        }).addOnFailureListener(e -> {
            Log.e(TAG, "ОШИБКА ПОИСКА: " + e.getMessage());
            progressBar.setVisibility(View.GONE);
            tvNoResults.setVisibility(View.VISIBLE);
        });
    }

    private void checkPermissionsAndLoadContacts() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_CONTACTS}, PERMISSIONS_REQUEST_READ_CONTACTS);
        } else {
            loadContactsFromPhone();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSIONS_REQUEST_READ_CONTACTS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadContactsFromPhone();
            } else {
                // Если запретили - возвращаемся на глобальный поиск
                switchMode(btnModeGlobal);
                Toast.makeText(this, getString(R.string.search_permission_error), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loadContactsFromPhone() {
        progressBar.setVisibility(View.VISIBLE);
        allPhoneContacts.clear();

        new Thread(() -> {
            Cursor cursor = null;
            try {
                cursor = getContentResolver().query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI, null, null, null,
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
            } catch (Exception e) {
                Log.e(TAG, "Ошибка доступа к контактам: " + e.getMessage());
            }

            if (cursor != null) {
                Set<String> uniqueNumbers = new HashSet<>();
                while (cursor.moveToNext()) {
                    @SuppressLint("Range") String name = cursor.getString(cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                    @SuppressLint("Range") String number = cursor.getString(cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER));

                    if (number == null) continue;

                    String normalized = normalizePhoneNumber(number);

                    if (normalized.length() > 5 && !uniqueNumbers.contains(normalized)) {
                        uniqueNumbers.add(normalized);
                        SearchedUser u = new SearchedUser(name, normalized);
                        u.setRegistered(false);
                        allPhoneContacts.add(u);
                    }
                }
                cursor.close();
            }

            runOnUiThread(() -> {
                displayedUserList.clear();
                displayedUserList.addAll(allPhoneContacts);

                if (isContactsMode && adapter != null) {
                    adapter.setUsers(displayedUserList);
                    updateUI(false, !displayedUserList.isEmpty());
                } else {
                    progressBar.setVisibility(View.GONE);
                }

                checkContactsRegistrationBatch(new ArrayList<>(allPhoneContacts));
            });
        }).start();
    }

    private void checkContactsRegistrationBatch(List<SearchedUser> contacts) {
        if (contacts.isEmpty()) return;
        int batchSize = 10;
        for (int i = 0; i < contacts.size(); i += batchSize) {
            int end = Math.min(i + batchSize, contacts.size());
            List<SearchedUser> batch = contacts.subList(i, end);
            List<String> numbers = batch.stream().map(SearchedUser::getDisplayPhone).collect(Collectors.toList());

            db.collection("users_family").whereIn("number", numbers).get()
                    .addOnSuccessListener(snap -> {
                        if (!snap.isEmpty()) {
                            for (QueryDocumentSnapshot doc : snap) {
                                String num = doc.getString("number");
                                for (SearchedUser u : allPhoneContacts) {
                                    if (u.getDisplayPhone().equals(num)) {
                                        u.setRegistered(true);
                                        u.setUserId(doc.getId());
                                        u.setRegisteredName(doc.getString("username"));
                                        u.setPhotoUrl(doc.getString("photoUrl"));
                                    }
                                }
                            }
                            if (isContactsMode && adapter != null) adapter.notifyDataSetChanged();
                        }
                    });
        }
    }

    private void filterLocalContacts(String query) {
        displayedUserList.clear();
        if (query.isEmpty()) {
            displayedUserList.addAll(allPhoneContacts);
        } else {
            String lower = query.toLowerCase();
            for (SearchedUser u : allPhoneContacts) {
                if (u.getDisplayName().toLowerCase().contains(lower) || u.getDisplayPhone().contains(query)) {
                    displayedUserList.add(u);
                }
            }
        }
        if (adapter != null) adapter.setUsers(displayedUserList);
        tvNoResults.setVisibility(displayedUserList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String normalizePhoneNumber(String raw) {
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.length() == 11) {
            if (digits.startsWith("8")) return "+7" + digits.substring(1);
            if (digits.startsWith("7")) return "+" + digits;
        }
        if (digits.length() == 10) return "+7" + digits;
        if (raw.startsWith("+")) return "+" + digits;
        return raw;
    }

    private void updateUI(boolean loading, boolean hasResults) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        tvNoResults.setVisibility(hasResults ? View.GONE : View.VISIBLE);
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }
}