package com.example.calendarfamely;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import android.content.Context;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.example.calendarfamely.events.ui.FullScreenImageFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class GroupDetailsActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;
    // Задержка автосохранения (мс)
    private static final long AUTO_SAVE_DELAY = 1000;


    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private FirebaseAuth auth;
    private FirebaseUser currentUser;
    private String groupId;
    private ListenerRegistration groupDataListener;

    private TextView tvGroupNameMain, tvMemberCountMain, tvAdminsHeader, tvMembersHeader, tvGroupDescriptionDisplay;
    private TextView tvSaveStatus; // Индикатор сохранения
    private ImageView ivGroupAvatar;
    private EditText etGroupDescription;
    private TextInputLayout descriptionLayout;
    private View viewGroupColor;
    private LinearLayout llColorPicker, llAdminsList, llMembersList;

    private MaterialButton btnAddMember, btnEditAvatar, btnDeleteGroup, btnAddGroupEvent, btnGroupCalendar;

    private String originalDescription = "";
    private int originalColor, selectedColor;
    private String currentPhotoUrl;
    private List<Map<String, Object>> currentMembers = new ArrayList<>();

    private boolean isCurrentUserAdmin = false;
    private boolean isCurrentUserCreator = false;
    private android.app.Dialog uploadProgressDialog;

    // Для автосохранения
    private final Handler autoSaveHandler = new Handler(Looper.getMainLooper());
    private Runnable autoSaveRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_group_details);

        groupId = getIntent().getStringExtra("GROUP_ID");
        if (groupId == null || groupId.isEmpty()) {
            Toast.makeText(this, "Ошибка: ID группы не найден", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        auth = FirebaseAuth.getInstance();
        currentUser = auth.getCurrentUser();

        initViews();
        setupClickListeners();
        loadGroupData();
        setupAutoSave();
    }

    private void initViews() {
        tvGroupNameMain = findViewById(R.id.tv_group_name_main);
        tvMemberCountMain = findViewById(R.id.tv_member_count_main);
        ivGroupAvatar = findViewById(R.id.iv_group_avatar);
        etGroupDescription = findViewById(R.id.et_group_description);
        tvSaveStatus = findViewById(R.id.tv_save_status); // Индикатор
        viewGroupColor = findViewById(R.id.view_group_color);
        llColorPicker = findViewById(R.id.ll_color_picker);
        llAdminsList = findViewById(R.id.ll_admins_list);
        llMembersList = findViewById(R.id.ll_members_list);
        tvAdminsHeader = findViewById(R.id.tv_admins_header);
        tvMembersHeader = findViewById(R.id.tv_members_header);
        btnAddMember = findViewById(R.id.btn_add_member);
        btnEditAvatar = findViewById(R.id.btn_edit_avatar);
        descriptionLayout = findViewById(R.id.description_layout);
        tvGroupDescriptionDisplay = findViewById(R.id.tv_group_description_display);
        btnDeleteGroup = findViewById(R.id.btn_delete_group);
        btnAddGroupEvent = findViewById(R.id.btn_add_group_event);
        btnGroupCalendar = findViewById(R.id.btn_group_calendar);

        GradientDrawable colorBlockBg = new GradientDrawable();
        colorBlockBg.setColor(Color.parseColor("#20FFFFFF"));
        colorBlockBg.setCornerRadius(dpToPx(16));
        llColorPicker.setBackground(colorBlockBg);
    }

    private void setupClickListeners() {
        findViewById(R.id.iv_back_details).setOnClickListener(v -> finish());
        llColorPicker.setOnClickListener(v -> { if (isCurrentUserAdmin) showColorPickerDialog(); });

        btnAddMember.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddGroupMemberActivity.class);
            intent.putExtra("GROUP_ID", groupId);
            startActivity(intent);
        });
        btnEditAvatar.setOnClickListener(v -> openImagePicker());
        btnDeleteGroup.setOnClickListener(v -> confirmGroupDeletion());

        btnAddGroupEvent.setOnClickListener(v -> {
            Intent intent = new Intent(GroupDetailsActivity.this, AddGroupEventActivity.class);
            intent.putExtra("GROUP_ID", groupId);
            startActivity(intent);
        });

        btnGroupCalendar.setOnClickListener(v -> {
            Intent intent = new Intent(this, GroupCalendarActivity.class);
            intent.putExtra("GROUP_ID", groupId);
            intent.putExtra("GROUP_NAME", tvGroupNameMain.getText().toString());
            startActivity(intent);
        });

        ivGroupAvatar.setOnClickListener(v -> {
            if (currentPhotoUrl != null && !currentPhotoUrl.isEmpty()) {
                FullScreenImageFragment fragment = FullScreenImageFragment.newInstance(currentPhotoUrl);
                fragment.show(getSupportFragmentManager(), "full_screen_image");
            }
        });
    }

    private void loadGroupData() {
        groupDataListener = db.collection("groups").document(groupId).addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null || !snapshot.exists()) {
                if (!isFinishing()) {
                    Toast.makeText(this, "Эта группа была удалена", Toast.LENGTH_SHORT).show();
                    finish();
                }
                return;
            }

            currentMembers = (List<Map<String, Object>>) snapshot.get("members");
            if (currentMembers == null) currentMembers = new ArrayList<>();

            String creatorId = snapshot.getString("creatorId");

            determineCurrentUserPermissions(currentMembers, creatorId);
            updateUiForRole();

            // ВАЖНО: Загружаем описание только если мы не редактируем его прямо сейчас
            // чтобы курсор не прыгал, если прилетит обновление из сети пока мы пишем
            String newDescription = snapshot.getString("description");
            if (!etGroupDescription.hasFocus() || (originalDescription != null && originalDescription.equals(etGroupDescription.getText().toString()))) {
                originalDescription = newDescription;
                etGroupDescription.setText(originalDescription);
            } else {
                // Если мы пишем, просто обновляем оригинал, чтобы потом сравнить
                originalDescription = newDescription;
            }

            String photoUrl = snapshot.getString("photoUrl");
            this.currentPhotoUrl = photoUrl;
            Number color = snapshot.getLong("color");

            if (photoUrl != null && !photoUrl.isEmpty()) {
                Glide.with(this).load(photoUrl).circleCrop().dontAnimate().into(ivGroupAvatar);
            } else {
                Glide.with(this).load(R.drawable.ic_group).circleCrop().dontAnimate().into(ivGroupAvatar);
            }

            if (color != null) {
                originalColor = color.intValue();
            } else {
                originalColor = Color.GRAY;
            }
            selectedColor = originalColor;

            tvGroupNameMain.setText(snapshot.getString("groupName"));
            updateColorView(selectedColor);
            updateMembersLists(currentMembers, creatorId);

            if (originalDescription != null && !originalDescription.isEmpty()) {
                tvGroupDescriptionDisplay.setText(originalDescription);
            } else {
                tvGroupDescriptionDisplay.setText("Здесь пока что ничего нету");
            }
        });
    }

    // --- ЛОГИКА АВТОСОХРАНЕНИЯ ---
    private void setupAutoSave() {
        etGroupDescription.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (!isCurrentUserAdmin) return;

                // Сбрасываем предыдущий таймер
                autoSaveHandler.removeCallbacks(autoSaveRunnable);

                // Если текст отличается от сохраненного
                if (!s.toString().equals(originalDescription)) {
                    // Показываем "Сохранение..." (опционально, или просто ждем)
                    // tvSaveStatus.setText("Печатает...");
                    // tvSaveStatus.setVisibility(View.VISIBLE);

                    // Запускаем новый таймер
                    autoSaveRunnable = () -> saveDescription(s.toString());
                    autoSaveHandler.postDelayed(autoSaveRunnable, AUTO_SAVE_DELAY);
                }
            }
        });
    }

    private void saveDescription(String newDescription) {
        if (!isCurrentUserAdmin) return;

        Map<String, Object> updates = new HashMap<>();
        updates.put("description", newDescription);

        db.collection("groups").document(groupId).update(updates)
                .addOnSuccessListener(aVoid -> {
                    // Обновляем оригинал, чтобы не сохранять повторно
                    originalDescription = newDescription;

                    // Показываем статус "Сохранено"
                    tvSaveStatus.setVisibility(View.VISIBLE);
                    tvSaveStatus.setText("Сохранено");
                    tvSaveStatus.animate().alpha(1f).setDuration(200).start();

                    // Скрываем через 2 секунды
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        tvSaveStatus.animate().alpha(0f).setDuration(500).withEndAction(() ->
                                tvSaveStatus.setVisibility(View.GONE)
                        ).start();
                    }, 2000);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Ошибка сохранения описания", Toast.LENGTH_SHORT).show();
                });
    }

    // ... (ОСТАЛЬНЫЕ МЕТОДЫ: showColorPickerDialog, updateMembersLists и т.д. ОСТАЮТСЯ БЕЗ ИЗМЕНЕНИЙ) ...
    // Включаю их ниже для полноты кода

    @SuppressLint("ClickableViewAccessibility")
    private void showColorPickerDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Выберите цвет группы");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));
        layout.setGravity(android.view.Gravity.CENTER_HORIZONTAL);

        final View previewView = new View(this);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(dpToPx(60), dpToPx(60));
        previewParams.setMargins(0, 0, 0, dpToPx(20));
        previewView.setLayoutParams(previewParams);

        GradientDrawable previewShape = new GradientDrawable();
        previewShape.setShape(GradientDrawable.OVAL);
        previewShape.setColor(selectedColor);
        previewShape.setStroke(dpToPx(2), Color.LTGRAY);
        previewView.setBackground(previewShape);

        layout.addView(previewView);

        final ImageView paletteImage = new ImageView(this);
        LinearLayout.LayoutParams paletteParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(200));
        paletteImage.setLayoutParams(paletteParams);

        Bitmap bitmap = createColorSpectrumBitmap(600, 400);
        paletteImage.setImageBitmap(bitmap);
        paletteImage.setScaleType(ImageView.ScaleType.FIT_XY);

        final int[] tempColor = {selectedColor};

        paletteImage.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_MOVE || event.getAction() == MotionEvent.ACTION_DOWN) {
                float x = event.getX();
                float y = event.getY();
                if (x < 0) x = 0; if (x >= v.getWidth()) x = v.getWidth() - 1;
                if (y < 0) y = 0; if (y >= v.getHeight()) y = v.getHeight() - 1;

                try {
                    Bitmap viewBitmap = ((android.graphics.drawable.BitmapDrawable) paletteImage.getDrawable()).getBitmap();
                    int bitmapX = (int) ((x / v.getWidth()) * viewBitmap.getWidth());
                    int bitmapY = (int) ((y / v.getHeight()) * viewBitmap.getHeight());

                    if (bitmapX >= 0 && bitmapX < viewBitmap.getWidth() && bitmapY >= 0 && bitmapY < viewBitmap.getHeight()) {
                        int pixel = viewBitmap.getPixel(bitmapX, bitmapY);
                        tempColor[0] = pixel;
                        GradientDrawable shape = (GradientDrawable) previewView.getBackground();
                        shape.setColor(pixel);
                    }
                } catch (Exception ignored) {}
            }
            return true;
        });

        layout.addView(paletteImage);
        TextView hint = new TextView(this);
        hint.setText("Коснитесь для выбора");
        hint.setTextSize(12);
        hint.setTextColor(Color.GRAY);
        hint.setPadding(0, dpToPx(10), 0, 0);
        hint.setGravity(android.view.Gravity.CENTER);
        layout.addView(hint);

        builder.setView(layout);
        builder.setPositiveButton("Выбрать", (dialog, which) -> {
            selectedColor = tempColor[0];
            saveColorToDb(selectedColor);
        });
        builder.setNegativeButton("Отмена", null);
        builder.show();
    }

    private Bitmap createColorSpectrumBitmap(int width, int height) {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint();
        LinearGradient gradient = new LinearGradient(0, 0, width, 0,
                new int[]{Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED},
                null, Shader.TileMode.CLAMP);
        paint.setShader(gradient);
        canvas.drawRect(0, 0, width, height, paint);
        return bitmap;
    }

    private void saveColorToDb(int color) {
        showUploadProgressDialog("Сохраняем цвет...");
        db.collection("groups").document(groupId).update("color", color)
                .addOnSuccessListener(aVoid -> {
                    originalColor = color;
                    selectedColor = color;
                    updateColorView(color);
                    showUploadSuccessState("Цвет обновлен");
                })
                .addOnFailureListener(e -> {
                    hideUploadProgressDialog();
                    Toast.makeText(this, "Ошибка сохранения цвета", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            View v = getCurrentFocus();
            if (v instanceof EditText) {
                Rect outRect = new Rect();
                v.getGlobalVisibleRect(outRect);
                if (!outRect.contains((int)event.getRawX(), (int)event.getRawY())) {
                    v.clearFocus();
                    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                    }
                }
            }
        }
        return super.dispatchTouchEvent(event);
    }

    private void determineCurrentUserPermissions(List<Map<String, Object>> members, String creatorId) {
        isCurrentUserAdmin = false;
        isCurrentUserCreator = false;
        if (currentUser == null) return;

        if (currentUser.getUid().equals(creatorId)) {
            isCurrentUserCreator = true;
            isCurrentUserAdmin = true;
            return;
        }

        for (Map<String, Object> member : members) {
            String userId = (String) member.get("userId");
            String role = (String) member.get("role");
            if (currentUser.getUid().equals(userId) && "admin".equals(role)) {
                isCurrentUserAdmin = true;
                return;
            }
        }
    }

    private void updateUiForRole() {
        int adminVisibility = isCurrentUserAdmin ? View.VISIBLE : View.GONE;
        int userVisibility = isCurrentUserAdmin ? View.GONE : View.VISIBLE;

        btnEditAvatar.setVisibility(adminVisibility);
        btnAddMember.setVisibility(adminVisibility);
        llColorPicker.setVisibility(adminVisibility);
        btnAddGroupEvent.setVisibility(adminVisibility);

        findViewById(R.id.description_title).setVisibility(adminVisibility);
        findViewById(R.id.color_title).setVisibility(adminVisibility);
        descriptionLayout.setVisibility(adminVisibility);

        btnGroupCalendar.setVisibility(View.VISIBLE);
        tvGroupDescriptionDisplay.setVisibility(userVisibility);
        btnDeleteGroup.setVisibility(isCurrentUserCreator ? View.VISIBLE : View.GONE);
    }

    private void updateMembersLists(List<Map<String, Object>> members, String creatorId) {
        tvMemberCountMain.setText("Участников: " + members.size());

        List<Map<String, Object>> adminsAndCreator = members.stream()
                .filter(m -> "admin".equals(m.get("role")) || (creatorId != null && creatorId.equals(m.get("userId"))))
                .collect(Collectors.toList());
        List<Map<String, Object>> regularMembers = members.stream()
                .filter(m -> !"admin".equals(m.get("role")) && (creatorId == null || !creatorId.equals(m.get("userId"))))
                .collect(Collectors.toList());

        llAdminsList.removeAllViews();
        llMembersList.removeAllViews();

        tvAdminsHeader.setVisibility(adminsAndCreator.isEmpty() ? View.GONE : View.VISIBLE);
        for (Map<String, Object> admin : adminsAndCreator) {
            addMemberViewToList(admin, llAdminsList, creatorId);
        }

        tvMembersHeader.setVisibility(regularMembers.isEmpty() ? View.GONE : View.VISIBLE);
        for (Map<String, Object> member : regularMembers) {
            addMemberViewToList(member, llMembersList, creatorId);
        }
    }

    private void addMemberViewToList(Map<String, Object> member, LinearLayout container, String creatorId) {
        String userId = (String) member.get("userId");
        String role = (String) member.get("role");
        if (userId == null) return;

        View memberView = LayoutInflater.from(this).inflate(R.layout.item_group_member, container, false);

        TextView tvMemberName = memberView.findViewById(R.id.tv_member_name);
        TextView tvMemberPhone = memberView.findViewById(R.id.tv_member_phone);
        TextView tvRoleBadge = memberView.findViewById(R.id.tv_member_role_badge);
        ImageView ivMemberAvatar = memberView.findViewById(R.id.iv_member_avatar);
        LinearLayout expandedView = memberView.findViewById(R.id.expanded_member_view);
        ImageView ivExpandArrow = memberView.findViewById(R.id.iv_expand_member_arrow);

        MaterialButton btnGrantRights = memberView.findViewById(R.id.btn_grant_rights);
        MaterialButton btnKickMember = memberView.findViewById(R.id.btn_kick_member);

        boolean isTargetCreator = userId.equals(creatorId);

        // --- ИЗМЕНЕННАЯ ЛОГИКА ---
        // Разрешаем раскрытие (показ стрелки и клик) ТОЛЬКО если:
        // 1. Я (текущий юзер) являюсь Админом или Создателем (isCurrentUserAdmin true для обоих)
        // 2. Карточка, на которую смотрим, НЕ принадлежит Создателю (его нельзя редактировать)
        boolean canExpand = isCurrentUserAdmin && !isTargetCreator;

        if (canExpand) {
            ivExpandArrow.setVisibility(View.VISIBLE);
        } else {
            ivExpandArrow.setVisibility(View.GONE);
        }
        // -------------------------

        // Настройка бейджа роли (без изменений)
        if (isTargetCreator) {
            tvRoleBadge.setText("Создатель");
            tvRoleBadge.setBackground(getColoredDrawable(R.color.red_error_color));
            tvRoleBadge.setVisibility(View.VISIBLE);
        } else if ("admin".equals(role)) {
            tvRoleBadge.setText("Админ");
            tvRoleBadge.setBackground(getColoredDrawable(R.color.green_success_color));
            tvRoleBadge.setVisibility(View.VISIBLE);
        } else {
            tvRoleBadge.setVisibility(View.GONE);
        }

        // Загрузка данных пользователя
        db.collection("users_family").document(userId).get().addOnSuccessListener(userDoc -> {
            if (userDoc != null && userDoc.exists()) {
                String name = userDoc.getString("username");
                String phone = userDoc.getString("number");
                String photoUrl = userDoc.getString("photoUrl");

                tvMemberName.setText(name != null ? name : "Без имени");

                if (phone != null && !phone.isEmpty()) {
                    tvMemberPhone.setText(phone);
                    tvMemberPhone.setVisibility(View.VISIBLE);
                } else {
                    tvMemberPhone.setVisibility(View.GONE);
                }

                Glide.with(this)
                        .load(photoUrl)
                        .apply(RequestOptions.circleCropTransform())
                        .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                        .placeholder(R.drawable.utka_avatar)
                        .error(R.drawable.utka_avatar)
                        .into(ivMemberAvatar);

                // Логика кнопок внутри expanded view
                if (isCurrentUserAdmin && !userId.equals(currentUser.getUid()) && !isTargetCreator) {
                    if ("admin".equals(role)) {
                        btnGrantRights.setVisibility(View.GONE);
                    } else {
                        btnGrantRights.setVisibility(View.VISIBLE);
                        btnGrantRights.setOnClickListener(v -> onGrantAdminClicked(userId, name));
                    }

                    btnKickMember.setVisibility(View.VISIBLE);
                    btnKickMember.setOnClickListener(v -> onKickMemberClicked(userId, name));
                } else {
                    btnGrantRights.setVisibility(View.GONE);
                    btnKickMember.setVisibility(View.GONE);
                }
            }
        });

        // --- УСТАНОВКА СЛУШАТЕЛЯ НАЖАТИЯ ---
        if (canExpand) {
            memberView.setOnClickListener(v -> {
                boolean isExpanded = expandedView.getVisibility() == View.VISIBLE;

                // Проверяем, есть ли действия внутри (на всякий случай)
                boolean hasActions = btnGrantRights.getVisibility() == View.VISIBLE || btnKickMember.getVisibility() == View.VISIBLE;

                if (hasActions || isExpanded) {
                    androidx.transition.TransitionSet transition = new androidx.transition.TransitionSet()
                            .addTransition(new androidx.transition.ChangeBounds())
                            .addTransition(new androidx.transition.Fade())
                            .setOrdering(androidx.transition.TransitionSet.ORDERING_TOGETHER)
                            .setDuration(300);

                    ViewGroup transitionRoot = (ViewGroup) container.getParent();
                    if (transitionRoot != null) {
                        androidx.transition.TransitionManager.beginDelayedTransition(transitionRoot, transition);
                    } else {
                        androidx.transition.TransitionManager.beginDelayedTransition(container, transition);
                    }
                }

                if (isExpanded) {
                    expandedView.setVisibility(View.GONE);
                    ivExpandArrow.animate().rotation(0f).setDuration(300).start();
                } else {
                    if (hasActions) {
                        expandedView.setVisibility(View.VISIBLE);
                        ivExpandArrow.animate().rotation(180f).setDuration(300).start();
                    } else {
                        // Если нет доступных действий (например, админ нажал на другого админа, но снимать права нельзя)
                        ivExpandArrow.animate().rotationBy(20f).setDuration(100).withEndAction(() ->
                                ivExpandArrow.animate().rotation(0f).setDuration(100).start()
                        ).start();
                    }
                }
            });
        } else {
            // Если нельзя раскрывать - убираем кликабельность
            memberView.setOnClickListener(null);
            memberView.setClickable(false);
        }

        container.addView(memberView);
    }
    private void showSuccessDialog(String message) {
        if (uploadProgressDialog == null) {
            uploadProgressDialog = new android.app.Dialog(this);
            uploadProgressDialog.setContentView(R.layout.dialog_upload_progress);
            uploadProgressDialog.setCancelable(false);
            if (uploadProgressDialog.getWindow() != null) {
                uploadProgressDialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
                uploadProgressDialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        }

        TextView tvMessage = uploadProgressDialog.findViewById(R.id.dialog_message);
        android.widget.ProgressBar progressBar = uploadProgressDialog.findViewById(R.id.dialog_progress_bar);
        ImageView successIcon = uploadProgressDialog.findViewById(R.id.dialog_success_icon);

        uploadProgressDialog.show();
        progressBar.setVisibility(View.GONE);
        successIcon.setVisibility(View.VISIBLE);
        successIcon.setScaleX(0f);
        successIcon.setScaleY(0f);

        tvMessage.setText(message);
        successIcon.animate().scaleX(1f).scaleY(1f).setDuration(300).setInterpolator(new android.view.animation.OvershootInterpolator()).start();

        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (!isFinishing() && uploadProgressDialog != null && uploadProgressDialog.isShowing()) {
                uploadProgressDialog.dismiss();
            }
        }, 1500);
    }

    private GradientDrawable getColoredDrawable(int colorResId) {
        GradientDrawable drawable = (GradientDrawable) ContextCompat.getDrawable(this, R.drawable.role_badge_background).mutate();
        drawable.setColor(ContextCompat.getColor(this, colorResId));
        return drawable;
    }

    public void onGrantAdminClicked(String userId, String userName) { new AlertDialog.Builder(this).setTitle("Подтверждение").setMessage("Выдать права админа?").setPositiveButton("Да", (d, w) -> grantAdminRights(userId)).setNegativeButton("Нет", null).show(); }
    public void onKickMemberClicked(String userId, String userName) { new AlertDialog.Builder(this).setTitle("Исключение").setMessage("Исключить пользователя?").setPositiveButton("Да", (d, w) -> kickMemberFromGroup(userId)).setNegativeButton("Нет", null).show(); }

    private void grantAdminRights(String userIdToPromote) {
        db.collection("groups").document(groupId).get().addOnSuccessListener(documentSnapshot -> {
            if (!documentSnapshot.exists()) return;
            List<Map<String, Object>> members = (List<Map<String, Object>>) documentSnapshot.get("members");
            if (members == null) return;

            for (Map<String, Object> member : members) {
                if (userIdToPromote.equals(member.get("userId"))) {
                    member.put("role", "admin");
                    break;
                }
            }

            db.collection("groups").document(groupId).update("members", members)
                    .addOnSuccessListener(aVoid -> showSuccessDialog("Права администратора выданы!"))
                    .addOnFailureListener(e -> Toast.makeText(this, "Не удалось обновить права.", Toast.LENGTH_SHORT).show());
        });
    }

    private void kickMemberFromGroup(String userId) { db.collection("groups").document(groupId).get().addOnSuccessListener(s -> { List<Map<String,Object>> m = (List<Map<String,Object>>)s.get("members"); List<Map<String,Object>> nm = m.stream().filter(x->!x.get("userId").equals(userId)).collect(Collectors.toList()); WriteBatch b=db.batch(); b.update(db.collection("groups").document(groupId), "members", nm); b.update(db.collection("users_family").document(userId), "groupIds", FieldValue.arrayRemove(groupId)); b.commit().addOnSuccessListener(v->sendKickNotification(userId, s.getString("groupName"))); }); }
    private void sendKickNotification(String uid, String gName) { Map<String,Object> n = new HashMap<>(); n.put("type","kick_notification"); n.put("recipientId",uid); n.put("message","Исключены из "+gName); db.collection("invitations").add(n); }
    private void confirmGroupDeletion() { new AlertDialog.Builder(this).setTitle("Удаление").setMessage("Удалить группу?").setPositiveButton("Да", (d, w) -> deleteGroup()).setNegativeButton("Нет", null).show(); }
    private void deleteGroup() { db.collection("groups").document(groupId).delete().addOnSuccessListener(v->finish()); }

    private void openImagePicker() {
        if (currentUser == null) return;
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Uri imageUri = data.getData();
            Glide.with(this).load(imageUri).circleCrop().dontAnimate().into(ivGroupAvatar);
            compressAndUploadImage(imageUri);
        }
    }

    private void showUploadProgressDialog(String text) {
        if (uploadProgressDialog == null) {
            uploadProgressDialog = new android.app.Dialog(this);
            uploadProgressDialog.setContentView(R.layout.dialog_upload_progress);
            uploadProgressDialog.setCancelable(false);
            if (uploadProgressDialog.getWindow() != null) {
                uploadProgressDialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
                uploadProgressDialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        }
        TextView tvMessage = uploadProgressDialog.findViewById(R.id.dialog_message);
        android.widget.ProgressBar progressBar = uploadProgressDialog.findViewById(R.id.dialog_progress_bar);
        ImageView successIcon = uploadProgressDialog.findViewById(R.id.dialog_success_icon);

        tvMessage.setText(text);
        progressBar.setVisibility(View.VISIBLE);
        progressBar.setAlpha(1f);
        successIcon.setVisibility(View.GONE);
        successIcon.setScaleX(0f);
        successIcon.setScaleY(0f);
        uploadProgressDialog.show();
    }

    private void showUploadProgressDialog() {
        showUploadProgressDialog("Загружаем фотографию...");
    }

    private void showUploadSuccessState(String successText) {
        if (uploadProgressDialog != null && uploadProgressDialog.isShowing()) {
            TextView tvMessage = uploadProgressDialog.findViewById(R.id.dialog_message);
            android.widget.ProgressBar progressBar = uploadProgressDialog.findViewById(R.id.dialog_progress_bar);
            ImageView successIcon = uploadProgressDialog.findViewById(R.id.dialog_success_icon);

            progressBar.animate().alpha(0f).setDuration(200).withEndAction(() -> {
                progressBar.setVisibility(View.GONE);
                successIcon.setVisibility(View.VISIBLE);
                successIcon.animate().scaleX(1f).scaleY(1f).setDuration(300).setInterpolator(new android.view.animation.OvershootInterpolator()).start();
                tvMessage.setText(successText);
            }).start();

            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                if (!isFinishing() && uploadProgressDialog != null && uploadProgressDialog.isShowing()) {
                    uploadProgressDialog.dismiss();
                }
            }, 1500);
        }
    }

    private void showUploadSuccessState() {
        showUploadSuccessState("Фотография обновлена");
    }

    private void hideUploadProgressDialog() {
        if (uploadProgressDialog != null && uploadProgressDialog.isShowing()) {
            uploadProgressDialog.dismiss();
        }
    }

    private void compressAndUploadImage(Uri imageUri) {
        showUploadProgressDialog();
        new Thread(() -> {
            try {
                InputStream imageStream = getContentResolver().openInputStream(imageUri);
                Bitmap originalBitmap = BitmapFactory.decodeStream(imageStream);
                if (originalBitmap == null) {
                    runOnUiThread(() -> { hideUploadProgressDialog(); Toast.makeText(this, "Ошибка", Toast.LENGTH_SHORT).show(); });
                    return;
                }
                int width = originalBitmap.getWidth();
                int height = originalBitmap.getHeight();
                float bitmapRatio = (float) width / (float) height;
                if (bitmapRatio > 1) { width = 800; height = (int) (width / bitmapRatio); } else { height = 800; width = (int) (height * bitmapRatio); }
                Bitmap resizedBitmap = Bitmap.createScaledBitmap(originalBitmap, width, height, true);

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                resizedBitmap.compress(Bitmap.CompressFormat.WEBP, 75, baos);
                byte[] data = baos.toByteArray();
                runOnUiThread(() -> uploadBytesToFirebase(data));
                originalBitmap.recycle();
                resizedBitmap.recycle();
                imageStream.close();
            } catch (IOException e) {
                runOnUiThread(this::hideUploadProgressDialog);
            }
        }).start();
    }

    private void uploadBytesToFirebase(byte[] data) {
        String imageBase64 = "data:image/webp;base64," + android.util.Base64.encodeToString(data, android.util.Base64.NO_WRAP);
        updateGroupPhotoUrl(imageBase64);
        showUploadSuccessState();
    }

    private void updateGroupPhotoUrl(String url) {
        this.currentPhotoUrl = url;
        db.collection("groups").document(groupId).update("photoUrl", url);
    }

    private void updateColorView(int color) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            viewGroupColor.setBackgroundTintList(null);
        }
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL);
        background.setColor(color);
        background.setStroke(dpToPx(2), Color.parseColor("#80FFFFFF"));
        viewGroupColor.setBackground(background);
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (groupDataListener != null) groupDataListener.remove();
        // Удаляем колбэки сохранения при уничтожении, чтобы не было утечек
        autoSaveHandler.removeCallbacks(autoSaveRunnable);
    }
}