package com.example.calendarfamely;

import android.Manifest;
import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;
import android.widget.Toast;


import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import android.net.Uri; // На всякий случай проверьте, есть ли этот импорт
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.calendarfamely.databinding.ActivityAddGroupMemberBinding;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class AddGroupMemberActivity extends AppCompatActivity {

    private static final int REQUEST_READ_CONTACTS = 101;
    private static final long SEARCH_DELAY_MS = 600;



    private ActivityAddGroupMemberBinding binding;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    private String groupId;
    private String groupName;
    private String currentUserName;

    private GroupMemberSearchAdapter adapter;
    private final List<SearchedUser> displayedUserList = new ArrayList<>();

    // Кэш для режима "Контакты" (все контакты из телефона)
    private final List<SearchedUser> allPhoneContacts = new ArrayList<>();

    private List<String> currentMemberIds = new ArrayList<>();
    private final List<String> pendingInviteIds = new ArrayList<>();

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    // --- ПОЛЯ ДЛЯ ПЕРЕКЛЮЧАТЕЛЯ ---
    private View activeModeButton;
    private boolean isContactsMode = false; // false = Global, true = Contacts

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddGroupMemberBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        groupId = getIntent().getStringExtra("GROUP_ID");
        groupName = getIntent().getStringExtra("GROUP_NAME");

        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (groupId == null || currentUser == null) {
            finish();
            return;
        }

        initUI();
        fetchInitialData();
    }

    @SuppressLint("ClickableViewAccessibility")
    private void initUI() {
        binding.ivBackAddMember.setOnClickListener(v -> finish());

        // --- НОВАЯ КНОПКА SHARE ---
        binding.ivShareInvite.setOnClickListener(v -> shareGroupLink());
        // -------------------------

        adapter = new GroupMemberSearchAdapter(displayedUserList, pendingInviteIds, this::sendGroupInvitation);
        binding.rvUsersSearch.setLayoutManager(new LinearLayoutManager(this));
        binding.rvUsersSearch.setAdapter(adapter);

        // --- НАСТРОЙКА НОВОГО ПЕРЕКЛЮЧАТЕЛЯ ---
        activeModeButton = binding.btnModeGlobal; // По умолчанию активен глобальный

        setupClickAnimations(binding.btnModeGlobal);
        setupClickAnimations(binding.btnModeContacts);

        binding.btnModeGlobal.setOnClickListener(v -> {
            if (activeModeButton == binding.btnModeGlobal) return;
            switchMode(binding.btnModeGlobal);
        });

        binding.btnModeContacts.setOnClickListener(v -> {
            if (activeModeButton == binding.btnModeContacts) return;
            switchMode(binding.btnModeContacts);
        });
        // -------------------------------------

        setupSearchListener();
    }

    private void fetchInitialData() {
        // Данные группы
        db.collection("groups").document(groupId).get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                if (groupName == null) groupName = doc.getString("groupName");
                List<Map<String, Object>> members = (List<Map<String, Object>>) doc.get("members");
                if (members != null) {
                    currentMemberIds = members.stream()
                            .map(m -> (String) m.get("userId"))
                            .collect(Collectors.toList());
                }
            }
        });

        // Имя текущего пользователя
        db.collection("users_family").document(currentUser.getUid()).get().addOnSuccessListener(doc -> {
            if (doc.exists()) currentUserName = doc.getString("username");
        });

        // Приглашения
        db.collection("invitations")
                .whereEqualTo("groupId", groupId)
                .whereEqualTo("status", "pending")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;
                    if (snapshots != null) {
                        pendingInviteIds.clear();
                        for (QueryDocumentSnapshot d : snapshots) {
                            String invId = d.getString("inviteeId");
                            if (invId != null) pendingInviteIds.add(invId);
                        }
                        if (!displayedUserList.isEmpty()) adapter.notifyDataSetChanged();
                    }
                });
    }

    private void setupSearchListener() {
        binding.etSearchMember.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchHandler.removeCallbacks(searchRunnable);
            }
            @Override
            public void afterTextChanged(Editable s) {
                String query = s.toString().trim();

                if (isContactsMode) {
                    // В режиме контактов - просто фильтруем уже загруженный список
                    filterLocalContacts(query);
                } else {
                    // В режиме глобального поиска - идем в сеть
                    if (query.length() >= 3) {
                        searchRunnable = () -> performGlobalSearch(query);
                        searchHandler.postDelayed(searchRunnable, SEARCH_DELAY_MS);
                    } else {
                        displayedUserList.clear();
                        adapter.notifyDataSetChanged();
                        updateUI(UIState.IDLE);
                    }
                }
            }
        });

        binding.etSearchMember.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                return true;
            }
            return false;
        });
    }

    // --- МЕТОД ДЛЯ ПОДЕЛИТЬСЯ ---
// --- МЕТОД ДЛЯ ПОДЕЛИТЬСЯ (ЧЕРЕЗ FIREBASE STORAGE) ---
    private void shareGroupLink() {
        Toast.makeText(this, "Генерация ссылки...", Toast.LENGTH_SHORT).show();

        // 1. Получаем доступ к Storage
        FirebaseStorage storage = FirebaseStorage.getInstance();

        // 2. Указываем путь к файлу.
        // ВАЖНО: Замените "updates/app-release.apk" на реальный путь к вашему файлу в Storage!
        StorageReference storageRef = storage.getReference().child("updates/app-release.apk");

        // 3. Запрашиваем ссылку на скачивание
        storageRef.getDownloadUrl().addOnSuccessListener(uri -> {
            // Ссылка получена успешно
            String downloadUrl = uri.toString();

            String groupNameText = (groupName != null) ? groupName : "мою группу";

            // Формируем текст сообщения
            String shareText = "Привет! Присоединяйся к группе \"" + groupNameText + "\" в приложении CalendarFamily!\n\n" +
                    "Скачать приложение можно по ссылке:\n" + downloadUrl;

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Приглашение в группу " + groupNameText);
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);

            try {
                startActivity(Intent.createChooser(shareIntent, "Отправить приглашение через"));
            } catch (Exception e) {
                Toast.makeText(AddGroupMemberActivity.this, "Не найдено приложений для отправки", Toast.LENGTH_SHORT).show();
            }

        }).addOnFailureListener(exception -> {
            // Ошибка получения ссылки (например, файл не найден)
            Toast.makeText(AddGroupMemberActivity.this, "Ошибка получения ссылки: " + exception.getMessage(), Toast.LENGTH_LONG).show();
        });
    }
    // --- ЛОГИКА ПЕРЕКЛЮЧЕНИЯ И АНИМАЦИИ ---

    private void switchMode(View clickedButton) {
        // 1. Анимация деактивации старой кнопки
        if (activeModeButton != null) {
            animateDeactivation((MaterialCardView) activeModeButton,
                    activeModeButton == binding.btnModeGlobal ? binding.tvModeGlobal : binding.tvModeContacts);
        }

        // 2. Анимация активации новой кнопки
        animateActivation((MaterialCardView) clickedButton,
                clickedButton == binding.btnModeGlobal ? binding.tvModeGlobal : binding.tvModeContacts);

        // 3. Обновление состояния
        activeModeButton = clickedButton;

        if (clickedButton == binding.btnModeGlobal) {
            // Режим: Глобальный поиск
            isContactsMode = false;
            binding.searchInputLayout.setHint("Имя, телефон или почта");
            binding.etSearchMember.setText("");
            displayedUserList.clear();
            adapter.notifyDataSetChanged();
            updateUI(UIState.IDLE);
        } else {
            // Режим: Контакты
            isContactsMode = true;
            binding.searchInputLayout.setHint("Фильтр контактов...");
            binding.etSearchMember.setText("");
            checkPermissionAndLoadContacts();
        }
    }

    private void animateActivation(MaterialCardView card, TextView text) {
        ValueAnimator cardAnimator = ValueAnimator.ofObject(new ArgbEvaluator(),
                ContextCompat.getColor(this, android.R.color.white),
                ContextCompat.getColor(this, R.color.tab_color_daily));
        cardAnimator.setDuration(300);
        cardAnimator.addUpdateListener(animator -> card.setCardBackgroundColor((int) animator.getAnimatedValue()));
        cardAnimator.start();

        ValueAnimator textAnimator = ValueAnimator.ofObject(new ArgbEvaluator(),
                ContextCompat.getColor(this, R.color.tab_color_daily),
                ContextCompat.getColor(this, android.R.color.white));
        textAnimator.setDuration(300);
        textAnimator.addUpdateListener(animator -> text.setTextColor((int) animator.getAnimatedValue()));
        textAnimator.start();
    }

    private void animateDeactivation(MaterialCardView card, TextView text) {
        ValueAnimator cardAnimator = ValueAnimator.ofObject(new ArgbEvaluator(),
                ContextCompat.getColor(this, R.color.tab_color_daily),
                ContextCompat.getColor(this, android.R.color.white));
        cardAnimator.setDuration(300);
        cardAnimator.addUpdateListener(animator -> card.setCardBackgroundColor((int) animator.getAnimatedValue()));
        cardAnimator.start();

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

    // ==========================================
    // ЛОГИКА ГЛОБАЛЬНОГО ПОИСКА
    // ==========================================
    private void performGlobalSearch(String rawQuery) {
        updateUI(UIState.LOADING);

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
        if (cleanQuery.length() > 0) nameQuery = cleanQuery.substring(0, 1).toUpperCase() + cleanQuery.substring(1);
        String emailQuery = cleanQuery.toLowerCase();

        List<Task<QuerySnapshot>> tasks = new ArrayList<>();
        tasks.add(db.collection("users_family").whereGreaterThanOrEqualTo("username", nameQuery).whereLessThanOrEqualTo("username", nameQuery + "\uf8ff").limit(5).get());
        tasks.add(db.collection("users_family").whereGreaterThanOrEqualTo("email", emailQuery).whereLessThanOrEqualTo("email", emailQuery + "\uf8ff").limit(5).get());
        if (digitsOnly.length() >= 4) tasks.add(db.collection("users_family").whereGreaterThanOrEqualTo("number", phoneQuery).whereLessThanOrEqualTo("number", phoneQuery + "\uf8ff").limit(5).get());

        String finalPhoneQuery = phoneQuery;
        Tasks.whenAllSuccess(tasks).addOnSuccessListener(results -> {
            displayedUserList.clear();
            Set<String> added = new HashSet<>();
            for (Object res : results) {
                QuerySnapshot snap = (QuerySnapshot) res;
                for (QueryDocumentSnapshot doc : snap) {
                    if (doc.getId().equals(currentUser.getUid()) || added.contains(doc.getId())) continue;
                    SearchedUser u = new SearchedUser(doc.getString("username"), doc.getString("number"));
                    u.setUserId(doc.getId());
                    u.setPhotoUrl(doc.getString("photoUrl"));
                    u.setRegistered(true);
                    u.setAlreadyMember(currentMemberIds.contains(doc.getId()));
                    displayedUserList.add(u);
                    added.add(doc.getId());
                }
            }
            if (displayedUserList.isEmpty() && digitsOnly.length() >= 10) {
                SearchedUser u = new SearchedUser("Неизвестный", finalPhoneQuery);
                u.setRegistered(false);
                displayedUserList.add(u);
            }
            adapter.notifyDataSetChanged();
            updateUI(displayedUserList.isEmpty() ? UIState.NO_RESULTS : UIState.HAS_RESULTS);
        });
    }

    // ==========================================
    // ЛОГИКА КОНТАКТОВ
    // ==========================================

    private void checkPermissionAndLoadContacts() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_CONTACTS}, REQUEST_READ_CONTACTS);
        } else {
            loadContactsFromPhone();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_READ_CONTACTS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadContactsFromPhone();
            } else {
                Toast.makeText(this, "Нужен доступ к контактам", Toast.LENGTH_SHORT).show();
                // Возврат в глобальный режим
                switchMode(binding.btnModeGlobal);
            }
        }
    }

    private void loadContactsFromPhone() {
        updateUI(UIState.LOADING);
        allPhoneContacts.clear();

        new Thread(() -> {
            Cursor cursor = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    null, null, null,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");

            if (cursor != null) {
                Set<String> uniqueNumbers = new HashSet<>();

                while (cursor.moveToNext()) {
                    @SuppressLint("Range") String name = cursor.getString(cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                    @SuppressLint("Range") String number = cursor.getString(cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER));

                    String normalizedNumber = normalizePhoneNumber(number);
                    if (normalizedNumber.length() > 5 && !uniqueNumbers.contains(normalizedNumber)) {
                        uniqueNumbers.add(normalizedNumber);

                        SearchedUser contact = new SearchedUser(name, normalizedNumber);
                        contact.setRegistered(false);
                        allPhoneContacts.add(contact);
                    }
                }
                cursor.close();
            }

            runOnUiThread(() -> {
                displayedUserList.clear();
                displayedUserList.addAll(allPhoneContacts);
                adapter.notifyDataSetChanged();
                updateUI(displayedUserList.isEmpty() ? UIState.NO_RESULTS : UIState.HAS_RESULTS);

                checkContactsRegistrationBatch(new ArrayList<>(allPhoneContacts));
            });
        }).start();
    }

    private void checkContactsRegistrationBatch(List<SearchedUser> contactsToCheck) {
        if (contactsToCheck.isEmpty()) return;
        int batchSize = 10;

        for (int i = 0; i < contactsToCheck.size(); i += batchSize) {
            int end = Math.min(i + batchSize, contactsToCheck.size());
            List<SearchedUser> batch = contactsToCheck.subList(i, end);
            List<String> numbers = batch.stream().map(SearchedUser::getDisplayPhone).collect(Collectors.toList());

            db.collection("users_family")
                    .whereIn("number", numbers)
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        if (!querySnapshot.isEmpty()) {
                            for (QueryDocumentSnapshot doc : querySnapshot) {
                                String foundNumber = doc.getString("number");
                                String foundUid = doc.getId();
                                String photoUrl = doc.getString("photoUrl");

                                for (SearchedUser u : allPhoneContacts) {
                                    if (u.getDisplayPhone().equals(foundNumber)) {
                                        u.setRegistered(true);
                                        u.setUserId(foundUid);
                                        if (photoUrl != null) u.setPhotoUrl(photoUrl);
                                        u.setAlreadyMember(currentMemberIds.contains(foundUid));
                                    }
                                }
                            }
                            if (isContactsMode) {
                                adapter.notifyDataSetChanged();
                            }
                        }
                    });
        }
    }

    private void filterLocalContacts(String query) {
        displayedUserList.clear();
        if (query.isEmpty()) {
            displayedUserList.addAll(allPhoneContacts);
        } else {
            String lowerQuery = query.toLowerCase();
            for (SearchedUser contact : allPhoneContacts) {
                if (contact.getDisplayName().toLowerCase().contains(lowerQuery) ||
                        contact.getDisplayPhone().contains(query)) {
                    displayedUserList.add(contact);
                }
            }
        }
        adapter.notifyDataSetChanged();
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

    private void sendGroupInvitation(SearchedUser user) {
        if (user.getUserId() != null && pendingInviteIds.contains(user.getUserId())) return;

        Map<String, Object> invitation = new HashMap<>();
        invitation.put("type", "group");
        invitation.put("inviterId", currentUser.getUid());
        invitation.put("inviterName", currentUserName != null ? currentUserName : "Админ");
        invitation.put("inviteeId", user.getUserId());
        invitation.put("groupId", groupId);
        invitation.put("groupName", groupName);
        invitation.put("status", "pending");
        invitation.put("timestamp", FieldValue.serverTimestamp());

        if (user.getUserId() != null) {
            pendingInviteIds.add(user.getUserId());
            adapter.notifyDataSetChanged();
        }

        db.collection("invitations").add(invitation)
                .addOnSuccessListener(ref -> Toast.makeText(this, "Отправлено", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> {
                    if(user.getUserId() != null) pendingInviteIds.remove(user.getUserId());
                    adapter.notifyDataSetChanged();
                });
    }

    private void updateUI(UIState state) {
        binding.progressBarSearchMember.setVisibility(state == UIState.LOADING ? View.VISIBLE : View.GONE);
        binding.rvUsersSearch.setVisibility(state == UIState.HAS_RESULTS ? View.VISIBLE : View.GONE);
        binding.tvNoResultsMember.setVisibility(state == UIState.NO_RESULTS ? View.VISIBLE : View.GONE);
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if(imm!=null) imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    private enum UIState { IDLE, LOADING, HAS_RESULTS, NO_RESULTS }
}