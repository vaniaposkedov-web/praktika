package com.example.calendarfamely;

import android.Manifest;
import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import com.github.mikephil.charting.formatter.DefaultValueFormatter;
import androidx.fragment.app.FragmentTransaction;
import android.view.MotionEvent;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import android.os.Handler;
import android.os.Looper;
import java.util.Date;
import com.example.calendarfamely.util.ImageUtils;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.DashPathEffect;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RoundRectShape;
import java.util.Arrays;
import android.view.animation.LinearInterpolator;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
// ▼▼▼ ДОБАВЛЕНЫ ИМПОРТЫ ДЛЯ RECYCLERVIEW ▼▼▼
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
// ▲▲▲ КОНЕЦ ▲▲▲
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.transition.ChangeBounds;
import androidx.transition.Fade;
import androidx.transition.Transition;
import androidx.transition.TransitionManager;
import androidx.transition.TransitionSet;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
// --- ИМПОРТЫ MPAndroidChart ---
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.animation.Easing;
// --- КОНЕЦ ИМПОРТОВ MPAndroidChart ---
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.example.calendarfamely.util.EmotionIconResolver;

// ▼▼▼ ДОБАВЛЕНЫ ИМПОРТЫ ДЛЯ ТОЧНОГО ВРЕМЕНИ ▼▼▼
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
// ▲▲▲ КОНЕЦ ▲▲▲
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.example.calendarfamely.HighlightTarget;

public class ProfileFragment extends Fragment implements NotificationsBottomSheetFragment.OnInvitationAcceptedListener {
    private static final String TAG = "ProfileFragment";

    private ListenerRegistration ticketListener;
    private final List<QueryDocumentSnapshot> ticketSnapshots = new ArrayList<>();


    private MaterialCardView cardAdminTickets;
    private View viewAdminTicketsBadge;

    private ListenerRegistration incomingListener;
    private ListenerRegistration declinedListener;
    private ListenerRegistration kickListener;

    private MaterialCardView cardAdminUpdates;

    private MaterialCardView cardSupport;

    private final List<QueryDocumentSnapshot> incomingSnapshots = new ArrayList<>();
    private final List<QueryDocumentSnapshot> declinedSnapshots = new ArrayList<>();
    private final List<QueryDocumentSnapshot> kickSnapshots = new ArrayList<>();

    // Существующие поля
    private ImageView ivAvatar;
    private ImageView ivEditAvatarIcon;
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private FirebaseUser currentUser;
    private FirebaseStorage storage;
    private MaterialCardView cardGroupsContainer;
    private MaterialButton btnCreateGroup;
    private TextView tvMyGroupsHeader, tvMemberGroupsHeader;
    // Добавьте к полям класса
    private com.google.firebase.firestore.ListenerRegistration moodListener;

    // ▼▼▼ ИЗМЕНЕННЫЕ ПОЛЯ ДЛЯ ГРУПП (RECYCLERVIEW) ▼▼▼
    private RecyclerView rvMyGroupsList, rvMemberGroupsList;
    private ProfileGroupAdapter myGroupsAdapter, memberGroupsAdapter;
    private View itemShowMoreMyGroups, itemShowMoreMemberGroups;
    private TextView tvShowMoreMyGroupsText, tvShowMoreMemberGroupsText;
    private ImageView ivShowMoreMyGroupsIcon, ivShowMoreMemberGroupsIcon;
    private boolean isMyGroupsExpanded = false;
    private boolean isMemberGroupsExpanded = false;
    private int collapsedGroupListHeightPx = -1; // Высота в px для 3.5 элементов
    private static final int MAX_COLLAPSED_ITEMS = 3;
    private static final int ANIMATION_DURATION = 300;
    // Добавь к остальным полям класса
    // длительность анимации в мс
    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЙ ▲▲▲

    private TextView tvNoGroupsPlaceholder;
    private CardView cardCreateFamily;
    private CardView cardManageFamily;
    private ConstraintLayout notificationContainer;
    private MaterialCardView cardNotificationExpander;
    private TextView tvNotificationSender;
    private ImageView ivNotifications;
    private TextView notificationBadge;
    private final ConstraintSet collapsedState = new ConstraintSet();
    private final ConstraintSet expandedState = new ConstraintSet();
    private boolean isNotificationPreviewExpanded = false;
    private ListenerRegistration newInvitationListener;
    private String familyId;
    private ListenerRegistration userDataListener;
    private SharedViewModel sharedViewModel;
    private SwitchMaterial switchProduction, switchAcademic;
    private MaterialButton btnEditProductionCalendar, btnEditAcademicCalendar;
    private final List<ListenerRegistration> groupListeners = new ArrayList<>();
    private final Map<String, DocumentSnapshot> groupDataMap = new ConcurrentHashMap<>();
    private ActivityResultLauncher<String> requestPermissionLauncher;
    private ActivityResultLauncher<Intent> pickImageLauncher;
    private ProgressDialog progressDialog;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    // Добавьте это поле к остальным полям класса
    private ActivityResultLauncher<String> notificationPermissionLauncher;

    // --- ОБНОВЛЕННЫЕ ПОЛЯ ДЛЯ БЛОКА НАСТРОЕНИЯ ---
    private MaterialCardView cardMoodOverview;
    private TextView tvMoodTitle;
    private PieChart moodPieChart;
    private LinearLayout llMoodDetailsRight;
    private TextView tvMoodMessage;
    private MaterialButton btnMoodDetails;
    private LinearLayout llMoodEmptyState;
    private ImageView llMoodEmptyStateIcon;

    private NestedScrollView nestedScrollView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private TextView tvMoodEmptyStateText;

    // ▼▼▼ НАЧАЛО: НОВЫЕ ПОЛЯ ДЛЯ СЧЕТЧИКА ВРЕМЕНИ ▼▼▼
    private TextView tvTimeInApp; // <-- Теперь поле класса
    private final Handler timeHandler = new Handler(Looper.getMainLooper());
    private Runnable timeUpdaterRunnable;
    private Date userCreationDate = null;


    private TextView tvManageFamilyTitle;
    private TextView tvManageFamilySubtitle;
    private ImageView ivManageFamilyIcon;

    private Boolean isChildAccount = null;
    private MaterialCardView cardNotificationSettings;
    private SwitchMaterial switchNotificationsGlobal;
    private LinearLayout llNotificationDetails;



    // Утренняя рассылка
    private SwitchMaterial switchMorningBriefing;
    private LinearLayout llMorningTimeContainer;
    private TextView tvMorningTimeValue;
    private TextView tvMorningTimeLabel;

    private ConstraintLayout clProfileContent;
    private SwitchMaterial switchEventReminders;
    private LinearLayout llEventReminderTimeContainer;
    private TextView tvEventReminderTimeValue;
    private SwitchMaterial switchFirstTask;
    private SwitchMaterial switchUnfinishedTasks;
    private LinearLayout llUnfinishedTimeContainer;
    private TextView tvUnfinishedTimeValue;
    private SwitchMaterial switchDailySmart;// <-- Храним дату регистрации
    // ▲▲▲ КОНЕЦ: НОВЫЕ ПОЛЯ ▲▲▲



    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Лаунчер для галереи (старый код)
        requestPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
            if (isGranted) {
                launchImagePicker();
            } else {
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Разрешение на доступ к галерее отклонено", Toast.LENGTH_SHORT).show();
                }
            }
        });

        pickImageLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                Uri imageUri = result.getData().getData();
                uploadImageAndUpdateUrl(imageUri);
            }
        });

        // --- ЛАУНЧЕР ДЛЯ УВЕДОМЛЕНИЙ ---
        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        // Пользователь нажал "РАЗРЕШИТЬ"
                        if (switchNotificationsGlobal != null) {
                            switchNotificationsGlobal.setChecked(true);
                        }
                        if (getContext() != null) {
                            SharedPreferences prefs = getContext().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
                            prefs.edit().putBoolean("notifications_enabled", true).apply();
                            toggleNotificationSettings(true);
                            Toast.makeText(getContext(), "Уведомления включены", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        // Пользователь нажал "ЗАПРЕТИТЬ"
                        if (switchNotificationsGlobal != null) {
                            // Важно: Возвращаем свитч назад в положение ВЫКЛ
                            switchNotificationsGlobal.setChecked(false);
                        }
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Без разрешения уведомления работать не будут", Toast.LENGTH_LONG).show();
                        }
                    }
                }
        );
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        storage = FirebaseStorage.getInstance();
        currentUser = auth.getCurrentUser();

        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        progressDialog = new ProgressDialog(getContext());
        progressDialog.setTitle("Загрузка аватара");
        progressDialog.setMessage("Пожалуйста, подождите...");
        progressDialog.setCancelable(false);

        initViews(view);

        // ▼▼▼ НОВЫЙ БЛОК: Мгновенная загрузка аватарки из кэша ▼▼▼
        if (getContext() != null && ivAvatar != null) {
            SharedPreferences prefs = getContext().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
            String cachedAvatarUrl = prefs.getString("cached_user_avatar", null);

            if (cachedAvatarUrl != null) {
                // Загружаем сразу, используя кэш Glide
                Glide.with(this)
                        .load(cachedAvatarUrl)
                        .placeholder(R.drawable.utka_avatar)
                        .diskCacheStrategy(DiskCacheStrategy.ALL) // Используем кэш!
                        .into(ivAvatar);
            }
        }
        // ▲▲▲ КОНЕЦ НОВОГО БЛОКА ▲▲▲

        if (currentUser == null) {
            if (cardMoodOverview != null) {
                cardMoodOverview.setVisibility(View.GONE);
            }
            if (swipeRefreshLayout != null) {
                swipeRefreshLayout.setEnabled(false);
            }
            return view;
        }

        if (swipeRefreshLayout != null && getContext() != null) {
            swipeRefreshLayout.setColorSchemeResources(R.color.tab_color_profile);
            swipeRefreshLayout.setOnRefreshListener(() -> {
                Log.d(TAG, "onRefresh called");
                if (getView() != null) {
                    setupUserDataListener(getView());
                }
                setupNewInvitationListener();

                if (sharedViewModel != null) {
                    sharedViewModel.forceRefreshDailyData();
                }
            });
        }

        setupClickListeners(view);
        setupUserDataListener(view);
        setupNewInvitationListener();
        loadSwitchStates();
        setupSwitchListeners();

        sharedViewModel.getHighlightRequest().observe(getViewLifecycleOwner(), target -> {
            if (target != null && target != HighlightTarget.NONE) {
                handleHighlightRequest(target);
                sharedViewModel.clearHighlightRequest();
            }
        });

        sharedViewModel.isChildAccount().observe(getViewLifecycleOwner(), isChild -> {
            if (isChild == null) return;
            Log.d(TAG, "Статус 'isChild' получен из ViewModel: " + isChild);
            this.isChildAccount = isChild;
            updateFamilyCardUI();
        });

        return view;
    }



    // ▼▼▼ НАЧАЛО: НОВЫЕ МЕТОДЫ ЖИЗНЕННОГО ЦИКЛА ДЛЯ ТАЙМЕРА ▼▼▼
    @Override
    public void onResume() {
        super.onResume();
        startTimeUpdater();

        // Перезапускаем слушателей
        setupNewInvitationListener();

        // ЗАПУСК ПРОВЕРКИ ОБНОВЛЕНИЙ (Новая система)
        checkAppVersionSystem();
    }

    @Override
    public void onPause() {
        super.onPause();
        // Останавливаем таймер, когда не видим
        stopTimeUpdater();
    }


    private void checkAppVersionSystem() {
        if (!isAdded()) return;

        // ▼▼▼ ИЗМЕНЕНИЕ: Используем уникальную коллекцию "app_info_family" ▼▼▼
        db.collection("app_info_family").document("update")
                .get()
                .addOnSuccessListener(doc -> {
                    if (!isAdded() || !doc.exists()) return;

                    Long serverVerCode = doc.getLong("version_code");
                    String downloadUrl = doc.getString("download_url");
                    String changes = doc.getString("changes");
                    String verName = doc.getString("version_name");

                    if (serverVerCode == null) return;

                    long currentVerCode = getAppVersionCode();

                    // ЛОГИКА:
                    // 1. Если версия на сервере БОЛЬШЕ текущей -> Блокируем экран
                    if (serverVerCode > currentVerCode) {
                        showBlockingUpdateDialog(downloadUrl);
                    }
                    // 2. Если версии РАВНЫ -> Показываем "Что нового" (если еще не видели)
                    else if (serverVerCode == currentVerCode) {
                        checkAndShowWhatsNew(serverVerCode, verName, changes);
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Ошибка проверки версии: " + e.getMessage()));
    }
    /**
     * Вспомогательный метод для получения version code текущего приложения.
     */
    private long getAppVersionCode() {
        try {
            android.content.pm.PackageInfo pInfo = requireContext().getPackageManager()
                    .getPackageInfo(requireContext().getPackageName(), 0);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return pInfo.getLongVersionCode();
            } else {
                return pInfo.versionCode;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * Показывает ОКНО ПРИНУДИТЕЛЬНОГО ОБНОВЛЕНИЯ.
     * Его нельзя закрыть (setCancelable false).
     */
    private void showBlockingUpdateDialog(String downloadUrl) {
        if (!isAdded() || getContext() == null) return;

        // Создаем диалог
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        // Используем layout dialog_mandatory_update.xml (убедитесь, что создали его)
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_mandatory_update, null);
        builder.setView(view);

        // ВАЖНО: Делаем диалог полностью блокирующим
        builder.setCancelable(false);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            // Делаем фон прозрачным для закругленных углов
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        // Блокируем кнопку "Назад" на самом устройстве
        dialog.setOnKeyListener((dialogInterface, keyCode, event) -> {
            return keyCode == android.view.KeyEvent.KEYCODE_BACK;
        });

        // Блокируем закрытие при клике мимо окна
        dialog.setCanceledOnTouchOutside(false);

        // Настройка кнопки "Обновить"
        View btnUpdate = view.findViewById(R.id.btn_update_now);
        btnUpdate.setOnClickListener(v -> {
            if (downloadUrl != null && !downloadUrl.isEmpty()) {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(getContext(), "Ошибка открытия ссылки", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(getContext(), "Ссылка на обновление не найдена!", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    /**
     * Проверяет, видел ли пользователь список изменений для этой версии.
     * Если нет -> показывает диалог.
     */
    private void checkAndShowWhatsNew(long currentServerVersion, String verName, String changes) {
        if (getContext() == null) return;

        SharedPreferences prefs = getContext().getSharedPreferences("AppUpdatePrefs", Context.MODE_PRIVATE);
        // Получаем версию, для которой мы в последний раз показывали "Что нового"
        long lastSeenVersion = prefs.getLong("last_seen_whats_new_version", 0);

        // Если текущая версия (которую юзер только что установил) больше той, что он видел
        if (currentServerVersion > lastSeenVersion) {
            showWhatsNewDialog(currentServerVersion, verName, changes, prefs);
        }
    }

    /**
     * Показывает диалог "Что нового" (Release Notes).
     * Появляется 1 раз после обновления.
     */
    private void showWhatsNewDialog(long versionToSave, String verName, String changes, SharedPreferences prefs) {
        if (!isAdded() || getContext() == null) return;

        toggleBlur(true);

        // Убрали R.style.DialogAnimationTheme, чтобы не было ошибки
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_whats_new, null);
        builder.setView(view);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvVersion = view.findViewById(R.id.tv_whats_new_version);
        TextView tvContent = view.findViewById(R.id.tv_whats_new_content);
        View btnAwesome = view.findViewById(R.id.btn_awesome);

        tvVersion.setText("Версия " + (verName != null ? verName : String.valueOf(versionToSave)));
        tvContent.setText(changes != null && !changes.isEmpty() ? changes : "• Исправления ошибок и улучшения производительности.");

        btnAwesome.setOnClickListener(v -> {
            prefs.edit().putLong("last_seen_whats_new_version", versionToSave).apply();
            dialog.dismiss();
        });

        dialog.setOnDismissListener(d -> toggleBlur(false));
        dialog.show();
    }    // ▲▲▲ КОНЕЦ: НОВЫЕ МЕТОДЫ ЖИЗНЕННОГО ЦИКЛА ▲▲▲

    private void setupActivityLaunchers() {
        requestPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
            if (isGranted) {
                launchImagePicker();
            } else {
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Разрешение на доступ к галерее отклонено", Toast.LENGTH_SHORT).show();
                }
            }
        });

        pickImageLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                Uri imageUri = result.getData().getData();
                uploadImageAndUpdateUrl(imageUri);
            }
        });
    }


    private void initViews(View view) {
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_layout_profile);
        nestedScrollView = view.findViewById(R.id.nested_scroll_view_profile);
        clProfileContent = view.findViewById(R.id.cl_profile_content);

        cardAdminTickets = view.findViewById(R.id.card_admin_tickets);
        viewAdminTicketsBadge = view.findViewById(R.id.view_admin_tickets_badge);

        cardAdminUpdates = view.findViewById(R.id.card_admin_updates);
        cardSupport = view.findViewById(R.id.card_support);

        ivAvatar = view.findViewById(R.id.iv_avatar);
        ivEditAvatarIcon = view.findViewById(R.id.iv_edit_avatar_icon);
        notificationContainer = view.findViewById(R.id.notification_container);
        ivNotifications = view.findViewById(R.id.iv_notifications);
        notificationBadge = view.findViewById(R.id.notification_badge);
        cardNotificationExpander = view.findViewById(R.id.card_notification_expander);
        tvNotificationSender = view.findViewById(R.id.tv_notification_sender);

        cardCreateFamily = view.findViewById(R.id.card_create_family);
        cardManageFamily = view.findViewById(R.id.card_manage_family);

        tvManageFamilyTitle = view.findViewById(R.id.tv_manage_family_title);
        tvManageFamilySubtitle = view.findViewById(R.id.tv_manage_family_subtitle);
        ivManageFamilyIcon = view.findViewById(R.id.iv_manage_family_icon);

        switchAcademic = view.findViewById(R.id.switch_academic_calendar);
        btnEditAcademicCalendar = view.findViewById(R.id.btn_edit_academic_calendar);
        cardGroupsContainer = view.findViewById(R.id.card_groups_container);
        btnCreateGroup = view.findViewById(R.id.btn_create_group);
        tvMyGroupsHeader = view.findViewById(R.id.tv_my_groups_header);
        tvMemberGroupsHeader = view.findViewById(R.id.tv_member_groups_header);
        tvNoGroupsPlaceholder = view.findViewById(R.id.tv_no_groups_placeholder);

        // --- УВЕДОМЛЕНИЯ ---
        cardNotificationSettings = view.findViewById(R.id.card_notification_settings);
        switchNotificationsGlobal = view.findViewById(R.id.switch_notifications_global);
        llNotificationDetails = view.findViewById(R.id.ll_notification_details);

        // Утренний брифинг
        switchMorningBriefing = view.findViewById(R.id.switch_morning_briefing);
        llMorningTimeContainer = view.findViewById(R.id.ll_morning_time_container);
        tvMorningTimeValue = view.findViewById(R.id.tv_morning_time_value);
        tvMorningTimeLabel = view.findViewById(R.id.tv_morning_time_label);

        // Напоминания о событиях
        switchEventReminders = view.findViewById(R.id.switch_event_reminders);
        llEventReminderTimeContainer = view.findViewById(R.id.ll_event_reminder_time_container);
        tvEventReminderTimeValue = view.findViewById(R.id.tv_event_reminder_time_value);

        // ▼▼▼ УМНЫЙ ЕЖЕДНЕВНИК ▼▼▼
        switchDailySmart = view.findViewById(R.id.switch_daily_smart);
        // ▲▲▲

        if (getContext() != null) {
            collapsedGroupListHeightPx = (int) (252 * getResources().getDisplayMetrics().density);
        }

        rvMyGroupsList = view.findViewById(R.id.rv_my_groups_list);
        rvMemberGroupsList = view.findViewById(R.id.rv_member_groups_list);

        itemShowMoreMyGroups = view.findViewById(R.id.item_show_more_my_groups);
        tvShowMoreMyGroupsText = itemShowMoreMyGroups.findViewById(R.id.tv_show_more_text);
        ivShowMoreMyGroupsIcon = itemShowMoreMyGroups.findViewById(R.id.iv_show_more_icon);

        itemShowMoreMemberGroups = view.findViewById(R.id.item_show_more_member_groups);
        tvShowMoreMemberGroupsText = itemShowMoreMemberGroups.findViewById(R.id.tv_show_more_text);
        ivShowMoreMemberGroupsIcon = itemShowMoreMemberGroups.findViewById(R.id.iv_show_more_icon);

        setupGroupRecyclerViews();

        tvTimeInApp = view.findViewById(R.id.tv_time_in_app);

        if (notificationContainer != null) {
            collapsedState.clone(notificationContainer);
            setupExpandedConstraintSet();
        } else {
            Log.e(TAG, "initViews: notificationContainer is null!");
        }

        cardMoodOverview = view.findViewById(R.id.card_mood_overview);
        tvMoodTitle = view.findViewById(R.id.tv_mood_title);
        moodPieChart = view.findViewById(R.id.mood_pie_chart);
        llMoodDetailsRight = view.findViewById(R.id.ll_mood_details_right);
        tvMoodMessage = view.findViewById(R.id.tv_mood_message);
        btnMoodDetails = view.findViewById(R.id.btn_mood_details);
        llMoodEmptyState = view.findViewById(R.id.ll_mood_empty_state);
        llMoodEmptyStateIcon = view.findViewById(R.id.iv_mood_empty_state_icon);
        tvMoodEmptyStateText = view.findViewById(R.id.tv_mood_empty_state_text);

        setupMoodChart();
    }/**
     * Инициализирует RecyclerView, LayoutManager и Адаптеры для списков групп.
     */
    private void setupGroupRecyclerViews() {
        if (getContext() == null) return;

        // Определяем действие по клику на группу
        ProfileGroupAdapter.OnGroupClickListener groupClickListener = group -> {
            if (getActivity() != null) {
                Intent intent = new Intent(getActivity(), GroupDetailsActivity.class);
                intent.putExtra("GROUP_ID", group.getId());
                startActivity(intent);
            }
        };

        // Настройка списка "Мои группы"
        myGroupsAdapter = new ProfileGroupAdapter(getContext(), new ArrayList<>(), groupClickListener);
        rvMyGroupsList.setLayoutManager(new LinearLayoutManager(getContext()));
        rvMyGroupsList.setAdapter(myGroupsAdapter);
        rvMyGroupsList.setNestedScrollingEnabled(false); // Важно для вложенной прокрутки

        // Настройка списка "Группы, в которых состою"
        memberGroupsAdapter = new ProfileGroupAdapter(getContext(), new ArrayList<>(), groupClickListener);
        rvMemberGroupsList.setLayoutManager(new LinearLayoutManager(getContext()));
        rvMemberGroupsList.setAdapter(memberGroupsAdapter);
        rvMemberGroupsList.setNestedScrollingEnabled(false); // Важно для вложенной прокрутки
    }

    private void setupMoodChart() {
        if (moodPieChart == null) {
            Log.e(TAG, "setupMoodChart: moodPieChart is null!");
            return;
        }
        moodPieChart.setUsePercentValues(false);
        moodPieChart.getDescription().setEnabled(false);
        moodPieChart.setExtraOffsets(5, 5, 5, 5);
        moodPieChart.setDragDecelerationFrictionCoef(0.95f);
        moodPieChart.setDrawHoleEnabled(true);
        moodPieChart.setHoleColor(android.graphics.Color.TRANSPARENT);
        moodPieChart.setTransparentCircleColor(android.graphics.Color.WHITE);
        moodPieChart.setTransparentCircleAlpha(110);
        moodPieChart.setHoleRadius(58f);
        moodPieChart.setTransparentCircleRadius(61f);
        moodPieChart.setDrawCenterText(true);
        moodPieChart.setRotationAngle(0);
        moodPieChart.setRotationEnabled(false);
        moodPieChart.setHighlightPerTapEnabled(true);
        moodPieChart.getLegend().setEnabled(false);
        moodPieChart.setDrawEntryLabels(false);
        moodPieChart.setUsePercentValues(false);
        moodPieChart.animateY(1400, Easing.EaseInOutQuad);
        moodPieChart.setCenterText("Нет\nданных");
        if (getContext() != null) {
            moodPieChart.setCenterTextColor(ContextCompat.getColor(getContext(), R.color.grey_icon_tint));
        }
        moodPieChart.setCenterTextSize(12f);
    }

    private void setupClickListeners(View view) {
        // Копирование имени и почты
        TextView tvName = view.findViewById(R.id.tv_name);
        TextView tvEmail = view.findViewById(R.id.tv_email);

        if (tvName != null) {
            tvName.setOnClickListener(v -> copyToClipboard("Имя пользователя", tvName.getText()));
        }
        if (tvEmail != null) {
            tvEmail.setOnClickListener(v -> copyToClipboard("Почта", tvEmail.getText()));
        }

        if (cardSupport != null) {
            cardSupport.setOnClickListener(v -> showFeedbackDialog());
        }

        // Слушатель для аватара
        View.OnClickListener pickImageClickListener = v -> pickImage();
        if (ivAvatar != null) ivAvatar.setOnClickListener(pickImageClickListener);
        if (ivEditAvatarIcon != null) ivEditAvatarIcon.setOnClickListener(pickImageClickListener);

        // Слушатель для уведомлений
        if (cardNotificationExpander != null) {
            cardNotificationExpander.setOnClickListener(v -> {
                NotificationsBottomSheetFragment bottomSheet = new NotificationsBottomSheetFragment();
                bottomSheet.show(getChildFragmentManager(), "NotificationsBottomSheetFragment");
                if (isNotificationPreviewExpanded) {
                    collapseNotificationPreview();
                }
            });
        }

        // Слушатель кнопки "Выйти"
        View btnLogout = view.findViewById(R.id.btn_logout);
        if (btnLogout != null) {
            // ▼▼▼ ДОБАВЛЯЕМ АНИМАЦИЮ ▼▼▼
            addScaleAnimation(btnLogout);
            // ▲▲▲

            btnLogout.setOnClickListener(v -> {
                // Сброс ViewModel перед выходом
                if (sharedViewModel != null) {
                    sharedViewModel.clearUserRole();
                    sharedViewModel.resetDailyPlannerState();
                }

                auth.signOut();
                Intent intent = new Intent(getActivity(), LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                if (getActivity() != null) {
                    getActivity().finish();
                }
            });
        }

        // Кнопка создания новой семьи/управления семьей обрабатывается в updateFamilyCardUI,
        // но если нужно принудительно повесить клик на создание группы:
        if (btnCreateGroup != null) {
            btnCreateGroup.setOnClickListener(v -> {
                startActivity(new Intent(getActivity(), GroupWelcomeActivity.class));
            });
        }

        // Слушатели для "Раскрыть" группы
        if (itemShowMoreMyGroups != null) {
            itemShowMoreMyGroups.setOnClickListener(v -> toggleGroupListExpansion(true));
        }

        if (itemShowMoreMemberGroups != null) {
            itemShowMoreMemberGroups.setOnClickListener(v -> toggleGroupListExpansion(false));
        }

        // Безопасное открытие AcademicCalendarFragment
        if (btnEditAcademicCalendar != null) {
            btnEditAcademicCalendar.setOnClickListener(v -> {
                if (!isAdded() || getActivity() == null) {
                    Log.w(TAG, "AcademicCalendarFragment: Fragment not added or Activity is null.");
                    return;
                }

                if (getActivity().getSupportFragmentManager().isStateSaved()) {
                    Log.w(TAG, "Can not perform this action after onSaveInstanceState");
                    return;
                }

                try {
                    getActivity().getSupportFragmentManager().beginTransaction()
                            .add(android.R.id.content, new AcademicCalendarFragment())
                            .addToBackStack("AcademicCalendarStack")
                            .commit();
                } catch (Exception e) {
                    Log.e(TAG, "Error opening AcademicCalendarFragment", e);
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Ошибка открытия календаря", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }

        // Безопасное открытие фрагмента MoodHistoryFragment
        if (btnMoodDetails != null) {
            btnMoodDetails.setOnClickListener(v -> {
                if (!isAdded() || getActivity() == null) return;

                if (getActivity().getSupportFragmentManager().isStateSaved()) {
                    Log.w(TAG, "Can not perform this action after onSaveInstanceState");
                    return;
                }

                try {
                    getActivity().getSupportFragmentManager().beginTransaction()
                            .add(android.R.id.content, new MoodHistoryFragment())
                            .addToBackStack("MoodHistoryStack")
                            .commit();
                } catch (Exception e) {
                    Log.e(TAG, "Error opening MoodHistoryFragment", e);
                    Toast.makeText(getContext(), "Ошибка открытия истории", Toast.LENGTH_SHORT).show();
                }
            });
        }

        // Слушатель для админ-кнопки
        if (cardAdminUpdates != null) {
            cardAdminUpdates.setOnClickListener(v -> {
                showAdminUpdateDialog();
            });
        }
    }

    private void updateFamilyCardUI() {
        // Ждем, пока загрузятся ОБА параметра: роль и familyId (familyId может быть null, это нормально)
        if (isChildAccount == null || (familyId == null && cardCreateFamily == null)) {
            // Если familyId еще null, но карточка cardCreateFamily уже найдена,
            // мы можем продолжать (для случая, когда семьи нет).
            // Если isChildAccount null, выходим - роль еще не загружена.
            return;
        }

        // Убедимся, что View на месте
        if (cardCreateFamily == null || cardManageFamily == null || tvManageFamilyTitle == null || tvManageFamilySubtitle == null || ivManageFamilyIcon == null) {
            Log.e(TAG, "updateFamilyCardUI: Family card views are null!");
            return;
        }

        if (isChildAccount) {
            // --- Сценарий 1: ЭТО РЕБЕНОК ---
            Log.d(TAG, "updateFamilyCardUI: Rendering UI for CHILD");
            cardCreateFamily.setVisibility(View.GONE);
            cardManageFamily.setVisibility(View.GONE);

            // Меняем контент карточки
            tvManageFamilyTitle.setText("Моя группа");
            tvManageFamilySubtitle.setText("Посмотреть состав группы");
            ivManageFamilyIcon.setImageResource(R.drawable.ic_family); // (Убедись, что иконка ic_family есть в drawable)

            // ▼▼▼ ИЗМЕНЕНИЕ: Включаем кнопку ▼▼▼
            cardManageFamily.setOnClickListener(null);
            // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

        } else {
            // --- Сценарий 2: ЭТО ВЗРОСЛЫЙ (РОДИТЕЛЬ) ---
            Log.d(TAG, "updateFamilyCardUI: Rendering UI for ADULT");
            boolean hasFamily = (familyId != null && !familyId.isEmpty());

            cardCreateFamily.setVisibility(hasFamily ? View.GONE : View.VISIBLE);
            cardManageFamily.setVisibility(View.GONE);

            // Возвращаем контент карточки к значениям по умолчанию
            tvManageFamilyTitle.setText("Управление группой");
            tvManageFamilySubtitle.setText("Добавить студентов или изменить настройки");
            ivManageFamilyIcon.setImageResource(R.drawable.ic_settings); // (Убедись, что ic_settings есть)

            // Назначаем стандартный слушатель
            View.OnClickListener familySettingsClickListener = v -> {
                Intent intent = new Intent(getActivity(), FamilySettingsActivity.class);
                startActivity(intent);
            };
            cardCreateFamily.setOnClickListener(familySettingsClickListener);
            cardManageFamily.setOnClickListener(null);
        }
    }    // ▲▲▲ КОНЕЦ НОВОГО МЕТОДА ▲▲▲
    private void setupUserDataListener(View view) {
        if (currentUser == null) {
            Log.e(TAG, "setupUserDataListener: currentUser is null");
            stopRefreshing();
            return;
        }
        if (userDataListener != null) userDataListener.remove();
        userDataListener = db.collection("users_family").document(currentUser.getUid())
                .addSnapshotListener((snapshot, e) -> {

                    if (e != null || !isAdded() || snapshot == null || !snapshot.exists()) {
                        Log.w(TAG, "User data listen failed or fragment detached.", e);
                        stopRefreshing();
                        return;
                    }

                    updateProfileUI(snapshot, view);
                    List<String> groupIds = (List<String>) snapshot.get("groupIds");
                    if (cardGroupsContainer != null)
                        cardGroupsContainer.setVisibility(View.VISIBLE);
                    loadUserGroupsRealTime(groupIds);

                    checkTotalEmotionHistory();

                    // ▼▼▼ ИЗМЕНЕНИЕ: Сохраняем familyId и вызываем обновление UI ▼▼▼
                    familyId = snapshot.getString("familyId");
                    updateFamilyCardUI();
                    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ (старый код управления видимостью карточек семьи удален) ▲▲▲
                });
    }
    /**
     * Останавливает анимацию SwipeRefreshLayout, если она активна
     */
    private void stopRefreshing() {
        if (swipeRefreshLayout != null && swipeRefreshLayout.isRefreshing()) {
            swipeRefreshLayout.setRefreshing(false);
            Log.d(TAG, "SwipeRefresh остановлен.");
        }
    }

    private void checkTotalEmotionHistory() {
        if (currentUser == null || !isAdded()) {
            stopRefreshing();
            return;
        }

        db.collection("users_family").document(currentUser.getUid())
                .collection("emotions")
                .limit(1)
                .get()
                .addOnCompleteListener(task -> {
                    stopRefreshing();

                    if (!isAdded()) return;

                    if (task.isSuccessful()) {
                        if (task.getResult() != null && task.getResult().isEmpty()) {
                            setupMoodEmptyState();
                        } else {
                            loadMoodData();
                        }
                    } else {
                        Log.w(TAG, "Error checking total emotion history.", task.getException());
                        showMoodMessage("Не удалось загрузить данные.", true);
                    }
                });
    }

    private void setupMoodEmptyState() {
        if (!isAdded() || getContext() == null || cardMoodOverview == null) return;

        tvMoodTitle.setText("Отслеживание эмоций");

        moodPieChart.setVisibility(View.GONE);
        llMoodDetailsRight.setVisibility(View.GONE);
        tvMoodMessage.setVisibility(View.GONE);
        btnMoodDetails.setVisibility(View.GONE);

        llMoodEmptyState.setVisibility(View.VISIBLE);

        if (llMoodEmptyStateIcon != null) {
            com.bumptech.glide.Glide.with(this)
                    .load(EmotionIconResolver.getIconRes("radost"))
                    .error(R.drawable.ic_placeholder_image)
                    .into(llMoodEmptyStateIcon);
        }

        if (tvMoodEmptyStateText != null) {
            tvMoodEmptyStateText.setText("Запишите свою первую эмоцию!");
        }

        // ВАЖНО: Навигация при клике
        cardMoodOverview.setOnClickListener(v -> {
            if (sharedViewModel != null) {
                sharedViewModel.requestHighlightEmotionWidget();
                sharedViewModel.requestCalendarNavigation();
            }
        });
    }


    private void updateProfileUI(DocumentSnapshot snapshot, View view) {
        if (view == null || !isAdded()) return;

        TextView tvName = view.findViewById(R.id.tv_name);
        TextView tvEmail = view.findViewById(R.id.tv_email);
        TextView tvRank = view.findViewById(R.id.tv_rank);

        if (tvName != null) {
            String username = snapshot.getString("username");
            if (username == null || username.trim().isEmpty()) {
                username = snapshot.getString("name");
            }
            if ((username == null || username.trim().isEmpty()) && currentUser != null) {
                username = currentUser.getDisplayName();
            }
            if ((username == null || username.trim().isEmpty()) && currentUser != null && currentUser.getEmail() != null) {
                String email = currentUser.getEmail();
                int atIndex = email.indexOf('@');
                username = atIndex > 0 ? email.substring(0, atIndex) : email;
            }
            if (username == null || username.trim().isEmpty()) {
                username = "Пользователь";
            }
            tvName.setText(username);
        }
        if (tvEmail != null) {
            tvEmail.setText(snapshot.getString("email"));
        }

        String photoUrl = snapshot.getString("photoUrl");
        if (ivAvatar != null) {
            if (photoUrl != null && !photoUrl.isEmpty()) {
                Glide.with(this).load(photoUrl)
                        .placeholder(R.drawable.utka_avatar)
                        .error(R.drawable.utka_avatar)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .into(ivAvatar);

                if (getContext() != null) {
                    SharedPreferences prefs = getContext().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
                    prefs.edit().putString("cached_user_avatar", photoUrl).apply();
                }
            } else {
                ivAvatar.setImageResource(R.drawable.utka_avatar);
            }
        }

        if (tvRank != null) {
            if (snapshot.contains("rating")) {
                Long rating = snapshot.getLong("rating");
                if (rating != null) {
                    tvRank.setText("Ранг: " + getRankFromRating(rating));
                } else {
                    tvRank.setText("Ранг: Новичок");
                }
            } else {
                tvRank.setText("Ранг: Новичок");
            }
        }

        if (tvTimeInApp != null) {
            if (snapshot.contains("creationDate")) {
                Timestamp ts = snapshot.getTimestamp("creationDate");
                if (ts != null) {
                    userCreationDate = ts.toDate();
                    startTimeUpdater();
                } else {
                    userCreationDate = null;
                    stopTimeUpdater();
                    tvTimeInApp.setText("С нами недавно");
                }
            } else {
                userCreationDate = null;
                stopTimeUpdater();
                tvTimeInApp.setText("С нами недавно");
            }
        }

        familyId = snapshot.getString("familyId");
        if (cardCreateFamily != null) {
            cardCreateFamily.setVisibility(familyId == null || familyId.isEmpty() ? View.VISIBLE : View.GONE);
        }
        if (cardManageFamily != null) {
            cardManageFamily.setVisibility(View.GONE);
        }

        // ▼▼▼ ПРОВЕРКА ПРАВ АДМИНИСТРАТОРА ▼▼▼
        Long adminStatus = snapshot.getLong("admin");
        boolean isAdmin = (adminStatus != null && adminStatus == 1);

        if (isAdmin) {
            cardAdminUpdates.setVisibility(View.VISIBLE);

            // Показываем кнопку тикетов
            if (cardAdminTickets != null) {
                cardAdminTickets.setVisibility(View.VISIBLE);

                // Проверяем, есть ли новые тикеты для бейджика
                db.collection("tickets")
                        .whereEqualTo("status", "new")
                        .get()
                        .addOnSuccessListener(snapshots -> {
                            if (viewAdminTicketsBadge != null) {
                                viewAdminTicketsBadge.setVisibility(!snapshots.isEmpty() ? View.VISIBLE : View.GONE);
                            }
                        });

                cardAdminTickets.setOnClickListener(v -> {
                    startActivity(new Intent(getActivity(), AdminTicketManagerActivity.class));
                });
            }

            cardSupport.setVisibility(View.GONE);
        } else {
            cardAdminUpdates.setVisibility(View.GONE);
            if (cardAdminTickets != null) cardAdminTickets.setVisibility(View.GONE);
            cardSupport.setVisibility(View.VISIBLE);
        }
        // ▲▲▲
    }

    // Добавь это поле в начало класса, если хочешь хранить ссылку на таймер,
    // чтобы остановить его при закрытии диалога (хорошая практика)
    private android.os.CountDownTimer cooldownTimer;

    private void showFeedbackDialog() {
        if (getContext() == null || currentUser == null) return;

        toggleBlur(true);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_send_feedback, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        // Блокируем закрытие по клику вне, чтобы пользователь не потерял набранный текст случайно,
        // но можно оставить true по желанию.
        dialog.setCanceledOnTouchOutside(true);

        com.google.android.material.textfield.TextInputLayout textInputLayout = dialogView.findViewById(R.id.til_feedback);
        com.google.android.material.textfield.TextInputEditText etMessage = dialogView.findViewById(R.id.et_feedback_message);
        TextView tvCooldown = dialogView.findViewById(R.id.tv_feedback_cooldown);
        MaterialButton btnSend = dialogView.findViewById(R.id.btn_send_feedback);

        // --- ЛОГИКА ПРОВЕРКИ ВРЕМЕНИ (24 часа) ---
        SharedPreferences prefs = getContext().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        long lastSentTime = prefs.getLong("last_ticket_sent_time", 0);
        long currentTime = System.currentTimeMillis();
        long oneDayMillis = 24 * 60 * 60 * 1000L; // 24 часа в миллисекундах
        // Для тестов можешь поставить 60 * 1000L (1 минута)

        long timeDiff = currentTime - lastSentTime;

        if (timeDiff < oneDayMillis) {
            // ВРЕМЯ ЕЩЕ НЕ ПРИШЛО: БЛОКИРУЕМ
            etMessage.setEnabled(false);
            btnSend.setEnabled(false);
            btnSend.setAlpha(0.5f);
            tvCooldown.setVisibility(View.VISIBLE);

            // Запускаем таймер обратного отсчета
            long timeRemaining = oneDayMillis - timeDiff;

            cooldownTimer = new android.os.CountDownTimer(timeRemaining, 1000) {
                @Override
                public void onTick(long millisUntilFinished) {
                    long hours = java.util.concurrent.TimeUnit.MILLISECONDS.toHours(millisUntilFinished);
                    long minutes = java.util.concurrent.TimeUnit.MILLISECONDS.toMinutes(millisUntilFinished) % 60;
                    long seconds = java.util.concurrent.TimeUnit.MILLISECONDS.toSeconds(millisUntilFinished) % 60;

                    String timeString = String.format(java.util.Locale.getDefault(),
                            "%02d ч : %02d мин : %02d сек", hours, minutes, seconds);

                    tvCooldown.setText("Следующий тикет можно отправить через:\n" + timeString);
                }

                @Override
                public void onFinish() {
                    // Таймер кончился, разблокируем
                    tvCooldown.setVisibility(View.GONE);
                    etMessage.setEnabled(true);
                    btnSend.setEnabled(true);
                    btnSend.setAlpha(1.0f);
                    btnSend.setText("Отправить");
                }
            }.start();

        } else {
            // МОЖНО ОТПРАВЛЯТЬ
            tvCooldown.setVisibility(View.GONE);
            etMessage.setEnabled(true);
            btnSend.setEnabled(true);
        }

        btnSend.setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();

            // 1. Проверка на пустоту
            if (text.isEmpty()) {
                textInputLayout.setError("Сообщение не может быть пустым");
                return;
            }

            // 2. Проверка на количество слов (Максимум 300)
            // Разбиваем текст по пробелам
            String[] words = text.split("\\s+");
            if (words.length > 300) {
                textInputLayout.setError("Слишком длинное сообщение! (" + words.length + "/300 слов)");
                return;
            }
            textInputLayout.setError(null); // Убираем ошибку

            btnSend.setEnabled(false);
            btnSend.setText("Отправка...");

            // Собираем данные
            Map<String, Object> ticket = new HashMap<>();
            ticket.put("uid", currentUser.getUid());
            ticket.put("email", currentUser.getEmail());
            TextView tvName = getView().findViewById(R.id.tv_name);
            if (tvName != null) {
                ticket.put("username", tvName.getText().toString());
            }
            ticket.put("message", text);
            ticket.put("status", "new");
            ticket.put("timestamp", FieldValue.serverTimestamp());
            ticket.put("words_count", words.length); // Полезно для статистики

            // Отправка в Firestore
            db.collection("tickets")
                    .add(ticket)
                    .addOnSuccessListener(documentReference -> {
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Сообщение отправлено! Спасибо.", Toast.LENGTH_SHORT).show();

                            // СОХРАНЯЕМ ВРЕМЯ ОТПРАВКИ
                            prefs.edit().putLong("last_ticket_sent_time", System.currentTimeMillis()).apply();
                        }
                        dialog.dismiss();
                    })
                    .addOnFailureListener(e -> {
                        btnSend.setEnabled(true);
                        btnSend.setText("Отправить");
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Ошибка отправки: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        dialog.setOnDismissListener(d -> {
            toggleBlur(false);
            // Останавливаем таймер, чтобы не было утечек памяти
            if (cooldownTimer != null) {
                cooldownTimer.cancel();
            }
        });

        dialog.show();
    }
    private void loadUserGroupsRealTime(List<String> groupIds) {
        for (ListenerRegistration listener : groupListeners) {
            listener.remove();
        }
        groupListeners.clear();
        groupDataMap.clear();
        if (getContext() == null || !isAdded()) {
            redrawGroupLists();
            return;
        }
        if (groupIds == null || groupIds.isEmpty()) {
            Log.d(TAG, "User has no group IDs.");
            redrawGroupLists();
            return;
        }
        Log.d(TAG, "Loading groups for IDs: " + groupIds);
        for (String groupId : groupIds) {
            if (groupId == null || groupId.isEmpty()) {
                Log.w(TAG, "Skipping null or empty groupId.");
                continue;
            }
            DocumentReference groupRef = db.collection("groups").document(groupId);
            ListenerRegistration listener = groupRef.addSnapshotListener((snapshot, e) -> {
                if (!isAdded()) {
                    Log.d(TAG, "Fragment not added, skipping group update for " + groupId);
                    return;
                }
                if (e != null) {
                    Log.w(TAG, "Group listen failed for " + groupId, e);
                    groupDataMap.remove(groupId);
                    redrawGroupLists();
                    return;
                }
                if (snapshot != null && snapshot.exists()) {
                    Log.d(TAG, "Group data received for " + groupId);
                    groupDataMap.put(groupId, snapshot);
                } else {
                    Log.d(TAG, "Group " + groupId + " does not exist or was deleted.");
                    groupDataMap.remove(groupId);
                }
                redrawGroupLists();
            });
            groupListeners.add(listener);
        }
        if (groupListeners.isEmpty()) {
            redrawGroupLists();
        }
    }

    private void redrawGroupLists() {
        if (!isAdded() || getContext() == null || currentUser == null) {
            Log.w(TAG, "redrawGroupLists: Cannot redraw, prerequisites not met.");
            if (tvMyGroupsHeader != null) tvMyGroupsHeader.setVisibility(View.GONE);
            // ▼▼▼ ИЗМЕНЕНИЕ: Используем rvMyGroupsList ▼▼▼
            if (rvMyGroupsList != null) rvMyGroupsList.setVisibility(View.GONE);
            if (tvMemberGroupsHeader != null) tvMemberGroupsHeader.setVisibility(View.GONE);
            // ▼▼▼ ИЗМЕНЕНИЕ: Используем rvMemberGroupsList ▼▼▼
            if (rvMemberGroupsList != null) rvMemberGroupsList.setVisibility(View.GONE);
            if (tvNoGroupsPlaceholder != null) tvNoGroupsPlaceholder.setVisibility(View.VISIBLE);
            return;
        }

        List<DocumentSnapshot> myGroups = new ArrayList<>();
        List<DocumentSnapshot> memberGroups = new ArrayList<>();
        for (DocumentSnapshot groupSnapshot : groupDataMap.values()) {
            String creatorId = groupSnapshot.getString("creatorId");
            if (creatorId != null && currentUser.getUid().equals(creatorId)) {
                myGroups.add(groupSnapshot);
            } else {
                memberGroups.add(groupSnapshot);
            }
        }

        // ▼▼▼ БЛОК ПОЛНОСТЬЮ ЗАМЕНЕН ▼▼▼

        // 1. Обновляем данные в адаптерах
        if (myGroupsAdapter != null) {
            myGroupsAdapter.setGroups(myGroups);
        }
        if (memberGroupsAdapter != null) {
            memberGroupsAdapter.setGroups(memberGroups);
        }

        // 2. Настраиваем видимость заголовков
        if (tvMyGroupsHeader != null) {
            tvMyGroupsHeader.setVisibility(!myGroups.isEmpty() ? View.VISIBLE : View.GONE);
        }
        if (tvMemberGroupsHeader != null) {
            tvMemberGroupsHeader.setVisibility(!memberGroups.isEmpty() ? View.VISIBLE : View.GONE);
        }

        // 3. Обновляем высоту и кнопки "Раскрыть"
        updateGroupListView(true, myGroups);
        updateGroupListView(false, memberGroups);

        // 4. Настраиваем видимость плейсхолдера
        boolean noGroupsAtAll = myGroups.isEmpty() && memberGroups.isEmpty();
        if (tvNoGroupsPlaceholder != null) {
            tvNoGroupsPlaceholder.setVisibility(noGroupsAtAll ? View.VISIBLE : View.GONE);
        }

        Log.d(TAG, "Redrawn group lists. My: " + myGroups.size() + ", Member: " + memberGroups.size() + ", PlaceholderVisible: " + noGroupsAtAll);
        // ▲▲▲ КОНЕЦ ЗАМЕНЫ ▲▲▲
    }

    /**
     * Обновляет состояние списка групп (свернут/развернут) и видимость кнопки "Раскрыть".
     *
     * @param isMyGroups 'true' для "Мои группы", 'false' для "Другие группы"
     * @param groups     Список групп для проверки количества
     */
    private void updateGroupListView(boolean isMyGroups, List<DocumentSnapshot> groups) {
        RecyclerView rv = isMyGroups ? rvMyGroupsList : rvMemberGroupsList;
        View showMoreButton = isMyGroups ? itemShowMoreMyGroups : itemShowMoreMemberGroups;
        boolean isExpanded = isMyGroups ? isMyGroupsExpanded : isMemberGroupsExpanded;
        TextView text = isMyGroups ? tvShowMoreMyGroupsText : tvShowMoreMemberGroupsText;
        ImageView icon = isMyGroups ? ivShowMoreMyGroupsIcon : ivShowMoreMemberGroupsIcon;

        if (rv == null || showMoreButton == null || text == null || icon == null) return;

        if (groups.isEmpty()) {
            rv.setVisibility(View.GONE);
            showMoreButton.setVisibility(View.GONE);
            return;
        }

        rv.setVisibility(View.VISIBLE);

        if (groups.size() <= MAX_COLLAPSED_ITEMS) {
            // --- АДАПТИВНОСТЬ ЗДЕСЬ ---
            // Групп мало: прячем кнопку и даем списку самому определить высоту
            showMoreButton.setVisibility(View.GONE);
            setListHeight(rv, ViewGroup.LayoutParams.WRAP_CONTENT, false);
        } else {
            // Групп много: показываем кнопку
            showMoreButton.setVisibility(View.VISIBLE);
            if (isExpanded) {
                // Развернуто: анимируем до полного размера (или оставляем WRAP_CONTENT)
                text.setText("Скрыть");
                icon.setImageResource(R.drawable.ic_arrow_up);
                // Если уже развернуто и данные обновились, анимация может дергаться,
                // поэтому здесь true (анимация) нужна только при клике, но при обновлении данных
                // список сам подстроится благодаря AnimatorListener в setListHeight
                setListHeight(rv, ViewGroup.LayoutParams.WRAP_CONTENT, true);
            } else {
                // Свернуто: фиксированная высота
                text.setText("Раскрыть");
                icon.setImageResource(R.drawable.ic_arrow_down);
                setListHeight(rv, collapsedGroupListHeightPx, true);
            }
        }
    }
    /**
     * Переключает состояние списка (свернут/развернут)
     *
     * @param isMyGroups 'true' для "Мои группы", 'false' для "Другие группы"
     */
    private void toggleGroupListExpansion(boolean isMyGroups) {
        if (isMyGroups && myGroupsAdapter != null) {
            isMyGroupsExpanded = !isMyGroupsExpanded;
            updateGroupListView(true, myGroupsAdapter.getGroups());
        } else if (!isMyGroups && memberGroupsAdapter != null) {
            isMemberGroupsExpanded = !isMemberGroupsExpanded;
            updateGroupListView(false, memberGroupsAdapter.getGroups());
        }
    }

    /**
     * Устанавливает высоту для RecyclerView, опционально с анимацией.
     *
     * @param rv           RecyclerView, высоту которого меняем
     * @param targetHeight Целевая высота в px или ViewGroup.LayoutParams.WRAP_CONTENT
     * @param animate      'true' для плавной анимации
     */
    /**
     * Устанавливает высоту для RecyclerView.
     * Исправлена логика для WRAP_CONTENT без анимации.
     */
    private void setListHeight(RecyclerView rv, int targetHeight, boolean animate) {
        if (rv == null) return;

        // СЦЕНАРИЙ 1: Анимация не нужна (например, элементов мало или начальная загрузка)
        if (!animate) {
            ViewGroup.LayoutParams params = rv.getLayoutParams();
            // Просто ставим высоту, которую передали (в т.ч. WRAP_CONTENT), не вычисляя пиксели
            params.height = targetHeight;
            rv.setLayoutParams(params);
            return;
        }

        // СЦЕНАРИЙ 2: Нужна анимация (Раскрытие/Скрытие списка > 3 элементов)
        int startHeight = rv.getHeight();
        int endHeight = targetHeight;

        // Если целевая высота WRAP_CONTENT, нужно вычислить, сколько это будет в пикселях
        if (targetHeight == ViewGroup.LayoutParams.WRAP_CONTENT) {
            int widthSpec = View.MeasureSpec.makeMeasureSpec(rv.getWidth(), View.MeasureSpec.EXACTLY);
            // Используем UNSPECIFIED, чтобы узнать полную высоту списка
            int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
            rv.measure(widthSpec, heightSpec);
            endHeight = rv.getMeasuredHeight();
        }

        // Если высота не изменилась, выходим
        if (startHeight == endHeight) return;

        ValueAnimator animator = ValueAnimator.ofInt(startHeight, endHeight);
        animator.addUpdateListener(animation -> {
            ViewGroup.LayoutParams params = rv.getLayoutParams();
            params.height = (Integer) animation.getAnimatedValue();
            rv.setLayoutParams(params);
        });

        // По завершении анимации, если мы раскрывали список полностью,
        // лучше жестко установить WRAP_CONTENT, чтобы список реагировал на изменения контента в будущем
        if (targetHeight == ViewGroup.LayoutParams.WRAP_CONTENT) {
            animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    ViewGroup.LayoutParams params = rv.getLayoutParams();
                    params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    rv.setLayoutParams(params);
                }
            });
        }

        animator.setDuration(ANIMATION_DURATION);
        animator.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        animator.start();
    }

    // ▼▼▼ ИЗМЕНЕННЫЙ МЕТОД (onDestroyView) ▼▼▼


    @Override
    public void onDestroyView() {
        super.onDestroyView();

        // Очистка слушателя данных пользователя
        if (userDataListener != null) userDataListener.remove();

        // Очистка новых слушателей уведомлений
        removeNotificationListeners();

        // Очистка слушателей настроения
        if (moodListener != null) {
            moodListener.remove();
            moodListener = null;
        }

        // Очистка слушателей групп
        for (com.google.firebase.firestore.ListenerRegistration listener : groupListeners) {
            listener.remove();
        }
        groupListeners.clear();
        groupDataMap.clear();

        // Очистка таймера
        stopTimeUpdater();
    }

    private void removeNotificationListeners() {
        if (incomingListener != null) {
            incomingListener.remove();
            incomingListener = null;
        }
        if (declinedListener != null) {
            declinedListener.remove();
            declinedListener = null;
        }
        if (kickListener != null) {
            kickListener.remove();
            kickListener = null;
        }
        if (ticketListener != null) {
            ticketListener.remove();
            ticketListener = null;
        }
    }


    private void setupNewInvitationListener() {
        if (auth.getCurrentUser() == null) return;
        String uid = auth.getCurrentUser().getUid();

        // Очищаем старые слушатели перед запуском, чтобы не дублировать
        removeNotificationListeners();

        // 1. Входящие приглашения (где я - получатель, статус - ожидание)
        incomingListener = db.collection("invitations")
                .whereEqualTo("inviteeId", uid)
                .whereEqualTo("status", "pending")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;
                    incomingSnapshots.clear();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) incomingSnapshots.add(doc);
                    }
                    updateNotificationUI();
                });

        // 2. Отклоненные приглашения (где я - отправитель, статус - отклонено)
        declinedListener = db.collection("invitations")
                .whereEqualTo("inviterId", uid)
                .whereEqualTo("status", "declined")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;
                    declinedSnapshots.clear();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) declinedSnapshots.add(doc);
                    }
                    updateNotificationUI();
                });

        // 3. Уведомления об исключении (где я - получатель, тип - kick)
        kickListener = db.collection("invitations")
                .whereEqualTo("recipientId", uid)
                .whereEqualTo("type", "kick_notification")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;
                    kickSnapshots.clear();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) kickSnapshots.add(doc);
                    }
                    updateNotificationUI();
                });

        // 4. Уведомления по тикетам (статус изменился на "in_progress" или "done")
        if (ticketListener != null) ticketListener.remove();

        // Мы слушаем тикеты, где uid == я, и статус != 'new' (значит админ его трогал)
        ticketListener = db.collection("tickets")
                .whereEqualTo("uid", uid)
                .whereIn("status", Arrays.asList("in_progress", "done"))
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;
                    ticketSnapshots.clear();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            // (Опционально) Здесь можно добавить проверку на поле "isRead",
                            // если вы решите добавить его в БД, чтобы скрывать старые решенные тикеты.
                            ticketSnapshots.add(doc);
                        }
                    }
                    updateNotificationUI();
                });
        // ▲▲▲ КОНЕЦ НОВОГО БЛОКА ▲▲▲
    }


    private void updateNotificationUI() {
        // Считаем общее количество
        int incomingCount = incomingSnapshots.size();
        int declinedCount = declinedSnapshots.size();
        int kickCount = kickSnapshots.size();
        int ticketCount = ticketSnapshots.size(); // <-- Новое

        int totalCount = incomingCount + declinedCount + kickCount + ticketCount;
        boolean hasNew = totalCount > 0;

        // 1. Управляем бейджем-счетчиком
        if (notificationBadge != null) {
            boolean wasVisible = notificationBadge.getVisibility() == View.VISIBLE;

            if (hasNew) {
                notificationBadge.setVisibility(View.VISIBLE);
                if (totalCount > 99) {
                    notificationBadge.setText("99+");
                } else {
                    notificationBadge.setText(String.valueOf(totalCount));
                }
                // Анимация колокольчика
                if (!wasVisible && ivNotifications != null) {
                    animateBell(ivNotifications);
                }
            } else {
                notificationBadge.setVisibility(View.GONE);
            }
        }

        // 2. Управляем текстом превью
        if (hasNew) {
            String message = "";

            // Приоритет отображения текста уведомления:
            // 1. Исключение (Важно)
            // 2. Тикеты (Ответ от поддержки) -> ДОБАВЛЕНО СЮДА
            // 3. Приглашения
            // 4. Отказы

            if (!kickSnapshots.isEmpty()) {
                QueryDocumentSnapshot doc = kickSnapshots.get(0);
                String kickMsg = doc.getString("message");
                message = kickMsg != null ? kickMsg : "Вас исключили из группы";

            } else if (!ticketSnapshots.isEmpty()) {
                // ▼▼▼ ЛОГИКА ДЛЯ ТИКЕТОВ ▼▼▼
                // Берем последний измененный тикет (или первый в списке)
                QueryDocumentSnapshot doc = ticketSnapshots.get(0);
                String status = doc.getString("status");
                String ticketMsg = doc.getString("message"); // Можно показать часть сообщения

                if ("in_progress".equals(status)) {
                    message = "Поддержка приняла ваш запрос";
                } else if ("done".equals(status)) {
                    message = "Ваш запрос решен! Проверьте обновление";
                } else {
                    message = "Обновление статуса обращения";
                }
                // ▲▲▲

            } else if (!incomingSnapshots.isEmpty()) {
                QueryDocumentSnapshot doc = incomingSnapshots.get(0);
                String inviterName = doc.getString("inviterName");
                String type = doc.getString("type");
                String groupName = doc.getString("groupName");

                if ("group".equals(type)) {
                    message = inviterName + " зовет в группу " + (groupName != null ? groupName : "");
                } else {
                    message = inviterName + " приглашает в семью";
                }
            } else if (!declinedSnapshots.isEmpty()) {
                message = "Ваше приглашение отклонено";
            }

            // Показываем превью
            if (!isNotificationPreviewExpanded && !message.isEmpty()) {
                expandNotificationPreview(message);
            }
        } else {
            if (isNotificationPreviewExpanded) {
                collapseNotificationPreview();
            }
        }
    }
    private void animateBell(View view) {
        // Простая анимация "звонка" (поворот туда-сюда)
        view.animate()
                .rotation(15f)
                .setDuration(100)
                .withEndAction(() -> {
                    view.animate()
                            .rotation(-15f)
                            .setDuration(100)
                            .withEndAction(() -> {
                                view.animate()
                                        .rotation(0f)
                                        .setDuration(100)
                                        .start();
                            })
                            .start();
                })
                .start();
    }
    private void setupExpandedConstraintSet() {
        if (notificationContainer == null) return;
        expandedState.clone(notificationContainer);
        expandedState.constrainWidth(R.id.card_notification_expander, ConstraintSet.WRAP_CONTENT);
        expandedState.connect(R.id.notification_badge, ConstraintSet.END, R.id.card_notification_expander, ConstraintSet.END, 6);
    }

    private void expandNotificationPreview(String message) {
        if (isNotificationPreviewExpanded || notificationContainer == null || tvNotificationSender == null)
            return;
        isNotificationPreviewExpanded = true;
        tvNotificationSender.setText(message);
        tvNotificationSender.setVisibility(View.VISIBLE);
        TransitionSet transition = new TransitionSet();
        transition.addTransition(new ChangeBounds().setDuration(400));
        transition.setOrdering(TransitionSet.ORDERING_TOGETHER);
        if (notificationContainer.isAttachedToWindow()) {
            TransitionManager.beginDelayedTransition(notificationContainer, transition);
            expandedState.applyTo(notificationContainer);
        } else {
            Log.w(TAG, "expandNotificationPreview: notificationContainer not attached, skipping animation.");
            expandedState.applyTo(notificationContainer);
        }
    }

    private void collapseNotificationPreview() {
        if (!isNotificationPreviewExpanded || notificationContainer == null || tvNotificationSender == null)
            return;
        isNotificationPreviewExpanded = false;
        TransitionSet transition = new TransitionSet();
        transition.addTransition(new ChangeBounds().setDuration(300));
        transition.addTransition(new Fade(Fade.OUT).addTarget(tvNotificationSender).setDuration(150));
        transition.setOrdering(TransitionSet.ORDERING_TOGETHER);
        transition.addListener(new Transition.TransitionListener() {
            @Override
            public void onTransitionStart(@NonNull Transition transition) {
            }

            @Override
            public void onTransitionEnd(@NonNull Transition transition) {
                if (!isNotificationPreviewExpanded && tvNotificationSender != null) {
                    tvNotificationSender.setVisibility(View.GONE);
                    tvNotificationSender.setText("");
                }
            }

            @Override
            public void onTransitionCancel(@NonNull Transition transition) {
                if (!isNotificationPreviewExpanded && tvNotificationSender != null) {
                    tvNotificationSender.setVisibility(View.GONE);
                    tvNotificationSender.setText("");
                }
            }

            @Override
            public void onTransitionPause(@NonNull Transition transition) {
            }

            @Override
            public void onTransitionResume(@NonNull Transition transition) {
            }
        });
        if (notificationContainer.isAttachedToWindow()) {
            TransitionManager.beginDelayedTransition(notificationContainer, transition);
            collapsedState.applyTo(notificationContainer);
        } else {
            Log.w(TAG, "collapseNotificationPreview: notificationContainer not attached, skipping animation.");
            collapsedState.applyTo(notificationContainer);
            if (tvNotificationSender != null) {
                tvNotificationSender.setVisibility(View.GONE);
                tvNotificationSender.setText("");
            }
        }
    }

    private void pickImage() {
        String permission;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            permission = Manifest.permission.READ_MEDIA_IMAGES;
        } else {
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }
        if (getContext() != null && ContextCompat.checkSelfPermission(requireContext(), permission) == PackageManager.PERMISSION_GRANTED) {
            launchImagePicker();
        } else {
            if (requestPermissionLauncher != null) {
                requestPermissionLauncher.launch(permission);
            } else {
                Log.e(TAG, "pickImage: requestPermissionLauncher is null!");
            }
        }
    }

    private void launchImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        if (pickImageLauncher != null) {
            pickImageLauncher.launch(intent);
        } else {
            Log.e(TAG, "launchImagePicker: pickImageLauncher is null!");
        }
    }

    private void uploadImageAndUpdateUrl(Uri imageUri) {
        if (currentUser == null || getContext() == null || progressDialog == null || storage == null || db == null) {
            Log.e(TAG, "uploadImageAndUpdateUrl: Prerequisites not met");
            return;
        }
        progressDialog.show();

        // 1. Запускаем сжатие в фоновом потоке
        executor.execute(() -> {
            try {
                // Сжимаем картинку (до ~1280px и 75% качества)
                // Это уменьшит вес с 5-10 МБ до 100-300 КБ
                byte[] compressedImage = ImageUtils.getCompressedImageBytes(getContext(), imageUri);

                String base64Avatar = "data:image/jpeg;base64," + android.util.Base64.encodeToString(compressedImage, android.util.Base64.NO_WRAP);

                // 2. Обновляем фото напрямую в базе (без Storage)
                db.collection("users_family").document(currentUser.getUid()).update("photoUrl", base64Avatar)
                        .addOnSuccessListener(aVoid -> {
                            if (isAdded()) {
                                progressDialog.dismiss();
                                Toast.makeText(getContext(), "Аватар обновлен!", Toast.LENGTH_SHORT).show();

                                if (getContext() != null) {
                                    SharedPreferences prefs = getContext().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
                                    prefs.edit().putString("cached_user_avatar", base64Avatar).apply();
                                }

                                if (ivAvatar != null) {
                                    new Handler(Looper.getMainLooper()).post(() -> Glide.with(this)
                                            .load(base64Avatar)
                                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                                            .placeholder(R.drawable.utka_avatar)
                                            .into(ivAvatar));
                                }
                            }
                        })
                        .addOnFailureListener(e -> {
                            if (isAdded()) {
                                progressDialog.dismiss();
                                Toast.makeText(getContext(), "Ошибка обновления базы: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });

            } catch (IOException e) {
                Log.e(TAG, "Image compression failed", e);
                // Возвращаемся в UI поток, чтобы показать ошибку
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (isAdded()) {
                        progressDialog.dismiss();
                        Toast.makeText(getContext(), "Ошибка обработки изображения", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }
    // ==================================================================
    // НОВЫЙ МЕТОД: Копирование текста в буфер обмена
    // ==================================================================
    private void copyToClipboard(String label, CharSequence text) {
        if (getContext() == null || text == null || text.length() == 0) return;

        android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        android.content.ClipData clip = android.content.ClipData.newPlainText(label, text);

        if (clipboard != null) {
            clipboard.setPrimaryClip(clip);
            // Показываем уведомление, что текст скопирован
            Toast.makeText(getContext(), label + " скопировано", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Визуальное состояние блока выбора времени для "Итогов дня"
     */
    private void updateUnfinishedState(boolean isEnabled) {
        if (llUnfinishedTimeContainer == null) return;
        if (isEnabled) {
            llUnfinishedTimeContainer.animate().alpha(1.0f).setDuration(200).start();
            llUnfinishedTimeContainer.setEnabled(true);
        } else {
            llUnfinishedTimeContainer.animate().alpha(0.4f).setDuration(200).start();
            llUnfinishedTimeContainer.setEnabled(false);
        }
    }

    /**
     * Диалог выбора времени для "Итогов дня"
     */
    private void showUnfinishedTimePicker() {
        if (getChildFragmentManager().isStateSaved()) return;

        int hour = 21;
        int minute = 0;

        if (tvUnfinishedTimeValue != null) {
            String timeText = tvUnfinishedTimeValue.getText().toString();
            try {
                if (timeText.contains(":")) {
                    String[] parts = timeText.split(":");
                    if (parts.length == 2) {
                        hour = Integer.parseInt(parts[0]);
                        minute = Integer.parseInt(parts[1]);
                    }
                }
            } catch (NumberFormatException e) {
                e.printStackTrace();
            }
        }

        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(hour)
                .setMinute(minute)
                .setTitleText("Время проверки итогов")
                .setTheme(R.style.App_MaterialTimePicker_Light)
                .build();

        picker.addOnPositiveButtonClickListener(v -> {
            String newTime = String.format(java.util.Locale.getDefault(), "%02d:%02d", picker.getHour(), picker.getMinute());

            if (tvUnfinishedTimeValue != null) {
                tvUnfinishedTimeValue.setText(newTime);
            }

            if (getActivity() != null) {
                SharedPreferences prefs = getActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
                prefs.edit().putString("unfinished_tasks_time", newTime).apply();
            }

            if (currentUser != null && db != null) {
                // Получаем TimeZone для точности
                String timeZone = java.util.TimeZone.getDefault().getID();
                Map<String, Object> updates = new HashMap<>();
                updates.put("notificationSettings.unfinishedTime", newTime);
                updates.put("notificationSettings.timeZone", timeZone);

                db.collection("users_family").document(currentUser.getUid())
                        .set(updates, com.google.firebase.firestore.SetOptions.merge());
            }
        });

        picker.show(getChildFragmentManager(), "tag_time_picker_unfinished");
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }


    private void loadSwitchStates() {
        if (getActivity() == null) return;

        SharedPreferences appPrefs = getActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        SharedPreferences calendarPrefs = getActivity().getSharedPreferences("CalendarSettings", Context.MODE_PRIVATE);

        boolean isAcademicEnabled = calendarPrefs.getBoolean("academic_enabled", false);
        if (switchAcademic != null) switchAcademic.setChecked(isAcademicEnabled);
        if (btnEditAcademicCalendar != null)
            btnEditAcademicCalendar.setVisibility(isAcademicEnabled ? View.VISIBLE : View.GONE);

        // Глобальные настройки
        if (switchNotificationsGlobal != null && llNotificationDetails != null) {
            boolean areNotificationsEnabled = appPrefs.getBoolean("notifications_enabled", true);
            switchNotificationsGlobal.setChecked(areNotificationsEnabled);
            llNotificationDetails.setVisibility(areNotificationsEnabled ? View.VISIBLE : View.GONE);
        }

        // Утренний брифинг
        if (switchMorningBriefing != null) {
            boolean isBriefingEnabled = appPrefs.getBoolean("morning_briefing_enabled", true);
            switchMorningBriefing.setChecked(isBriefingEnabled);
            String savedTime = appPrefs.getString("morning_briefing_time", "07:00");
            if (tvMorningTimeValue != null) tvMorningTimeValue.setText(savedTime);
            updateMorningBriefingState(isBriefingEnabled);
        }

        // Напоминания о событиях
        if (switchEventReminders != null) {
            boolean isRemindersEnabled = appPrefs.getBoolean("event_reminders_enabled", false);
            switchEventReminders.setChecked(isRemindersEnabled);
            String savedReminderLabel = appPrefs.getString("event_reminder_label", "за 15 мин");
            if (tvEventReminderTimeValue != null) tvEventReminderTimeValue.setText(savedReminderLabel);
            updateEventReminderState(isRemindersEnabled);
        }

        // ▼▼▼ УМНЫЙ ЕЖЕДНЕВНИК ▼▼▼
        if (switchDailySmart != null) {
            // По умолчанию включено (true)
            boolean isDailySmartEnabled = appPrefs.getBoolean("daily_smart_enabled", true);
            switchDailySmart.setChecked(isDailySmartEnabled);
        }
        // ▲▲▲
    }
    private void setupSwitchListeners() {
        // Академический календарь (без изменений)
        if (switchAcademic != null) {
            switchAcademic.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (getActivity() == null) return;
                SharedPreferences prefs = getActivity().getSharedPreferences("CalendarSettings", Context.MODE_PRIVATE);
                prefs.edit().putBoolean("academic_enabled", isChecked).apply();
                if (sharedViewModel != null) sharedViewModel.calendarSettingsChanged.setValue(true);
                animateButtonVisibility(btnEditAcademicCalendar, isChecked);
            });
        }

        // --- ИСПРАВЛЕННАЯ ЛОГИКА ДЛЯ УВЕДОМЛЕНИЙ ---
        if (switchNotificationsGlobal != null) {
            switchNotificationsGlobal.setOnCheckedChangeListener((buttonView, isChecked) -> {
                // Проверка: код выполняется только если пользователь физически нажал на свитч
                if (!buttonView.isPressed()) return;

                if (isChecked) {
                    // Пользователь пытается ВКЛЮЧИТЬ

                    // Проверяем версию Android 13+ (API 33)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                            // Разрешения НЕТ -> Выключаем свитч пока не получим ответ
                            buttonView.setChecked(false);
                            // Запрашиваем разрешение
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                        } else {
                            // Разрешение УЖЕ ЕСТЬ -> Сохраняем
                            saveNotificationState(true);
                        }
                    } else {
                        // Android 12 и ниже -> Разрешение не нужно
                        saveNotificationState(true);
                    }
                } else {
                    // Пользователь ВЫКЛЮЧАЕТ -> Просто сохраняем
                    saveNotificationState(false);
                }
            });
        }

        // Остальные свитчи (без изменений)
        if (switchMorningBriefing != null) {
            switchMorningBriefing.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (buttonView.isPressed() && cardNotificationSettings != null) {
                    cardNotificationSettings.requestFocus();
                }
                if (getActivity() == null) return;
                SharedPreferences prefs = getActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
                prefs.edit().putBoolean("morning_briefing_enabled", isChecked).apply();
                if (currentUser != null) {
                    db.collection("users_family").document(currentUser.getUid())
                            .update("notificationSettings.morningBriefingEnabled", isChecked);
                }
                updateMorningBriefingState(isChecked);
            });
        }

        if (llMorningTimeContainer != null) {
            llMorningTimeContainer.setOnClickListener(v -> {
                if (switchMorningBriefing != null && !switchMorningBriefing.isChecked()) return;
                showTimePicker();
            });
        }

        if (switchEventReminders != null) {
            switchEventReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (buttonView.isPressed() && cardNotificationSettings != null) {
                    cardNotificationSettings.requestFocus();
                }
                if (getActivity() == null) return;
                SharedPreferences prefs = getActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
                prefs.edit().putBoolean("event_reminders_enabled", isChecked).apply();
                if (currentUser != null) {
                    db.collection("users_family").document(currentUser.getUid())
                            .update("notificationSettings.eventReminderEnabled", isChecked);
                }
                updateEventReminderState(isChecked);
            });
        }

        if (llEventReminderTimeContainer != null) {
            llEventReminderTimeContainer.setOnClickListener(v -> {
                if (switchEventReminders != null && !switchEventReminders.isChecked()) return;
                showReminderTimeSelector();
            });
        }

        if (switchDailySmart != null) {
            switchDailySmart.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (buttonView.isPressed() && cardNotificationSettings != null) {
                    cardNotificationSettings.requestFocus();
                }
                if (getActivity() == null) return;
                SharedPreferences prefs = getActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
                prefs.edit().putBoolean("daily_smart_enabled", isChecked).apply();
                if (currentUser != null) {
                    db.collection("users_family").document(currentUser.getUid())
                            .update("notificationSettings.dailySmartEnabled", isChecked);
                }
            });
        }
    }

    // Вспомогательный метод для сохранения состояния (чтобы не дублировать код)
    private void saveNotificationState(boolean isEnabled) {
        if (getActivity() != null) {
            SharedPreferences prefs = getActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
            prefs.edit().putBoolean("notifications_enabled", isEnabled).apply();
            toggleNotificationSettings(isEnabled);
        }
    }/**
     * Меняет визуальное состояние блока выбора времени напоминания
     */
    private void updateEventReminderState(boolean isEnabled) {
        if (llEventReminderTimeContainer == null) return;

        if (isEnabled) {
            llEventReminderTimeContainer.animate().alpha(1.0f).setDuration(200).start();
            llEventReminderTimeContainer.setEnabled(true);
        } else {
            llEventReminderTimeContainer.animate().alpha(0.4f).setDuration(200).start();
            llEventReminderTimeContainer.setEnabled(false);
        }
    }

    /**
     * Показывает диалог со списком вариантов времени напоминания
     */
    /**
     * Показывает кастомный BottomSheet для выбора времени напоминания
     */
    /**
     * Показывает кастомный BottomSheet для выбора времени напоминания
     */
    private void showReminderTimeSelector() {
        if (getContext() == null) return;

        // ИСПРАВЛЕНИЕ: Используем конструктор без R.style, так как мы всё равно меняем фон вручную ниже
        com.google.android.material.bottomsheet.BottomSheetDialog bottomSheetDialog =
                new com.google.android.material.bottomsheet.BottomSheetDialog(getContext());

        // 2. Надуваем наш layout
        View bottomSheetView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_reminder_time, null);
        bottomSheetDialog.setContentView(bottomSheetView);

        // Убираем фон по умолчанию, чтобы видеть наши закругленные углы (bg_bottom_sheet)
        if (bottomSheetDialog.getWindow() != null) {
            bottomSheetDialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }

        // 3. Данные для списка (Текст -> Минуты)
        java.util.LinkedHashMap<String, Integer> timeOptions = new java.util.LinkedHashMap<>();
        timeOptions.put("за 5 мин", 5);
        timeOptions.put("за 10 мин", 10);
        timeOptions.put("за 15 мин", 15);
        timeOptions.put("за 20 мин", 20);
        timeOptions.put("за 30 мин", 30);
        timeOptions.put("за 50 мин", 50);
        timeOptions.put("за 1 час", 60);
        timeOptions.put("за 2 часа", 120);
        timeOptions.put("за 3 часа", 180);
        timeOptions.put("за 4 часа", 240);
        timeOptions.put("за 12 часов", 720);
        timeOptions.put("за 1 день", 1440);

        LinearLayout container = bottomSheetView.findViewById(R.id.ll_time_options_container);

        // 4. Заполняем список программно
        for (Map.Entry<String, Integer> entry : timeOptions.entrySet()) {
            String label = entry.getKey();
            int minutes = entry.getValue();

            TextView itemView = new TextView(getContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            itemView.setLayoutParams(params);
            itemView.setPadding(48, 32, 48, 32); // Отступы
            itemView.setText(label);
            itemView.setTextSize(16f);

            // Проверяем, выбран ли этот элемент сейчас (для подсветки)
            String currentLabel = (tvEventReminderTimeValue != null) ? tvEventReminderTimeValue.getText().toString() : "";
            if (currentLabel.equals(label)) {
                itemView.setTextColor(ContextCompat.getColor(getContext(), R.color.tab_color_profile));
                itemView.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
                itemView.setBackgroundColor(Color.parseColor("#104C78D9")); // Легкий фон для выбранного
            } else {
                itemView.setTextColor(Color.BLACK);
                itemView.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(getContext(), R.font.comfortaa_regular));
                // Эффект нажатия (Ripple)
                android.util.TypedValue outValue = new android.util.TypedValue();
                getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, outValue, true);
                itemView.setBackgroundResource(outValue.resourceId);
            }

            itemView.setGravity(android.view.Gravity.CENTER_VERTICAL);

            // Обработка клика
            itemView.setOnClickListener(v -> {
                // Обновляем UI
                if (tvEventReminderTimeValue != null) {
                    tvEventReminderTimeValue.setText(label);
                }

                // Сохраняем локально
                if (getActivity() != null) {
                    SharedPreferences prefs = getActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
                    prefs.edit().putString("event_reminder_label", label).apply();
                    prefs.edit().putInt("event_reminder_minutes", minutes).apply();
                }

                // Сохраняем в Firestore
                if (currentUser != null) {
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("notificationSettings.eventReminderMinutes", minutes);

                    db.collection("users_family").document(currentUser.getUid())
                            .set(updates, com.google.firebase.firestore.SetOptions.merge());
                }

                bottomSheetDialog.dismiss();
            });

            container.addView(itemView);
        }

        bottomSheetDialog.show();
    }/**
     * Меняет визуальное состояние блока выбора времени (активный/неактивный)
     */

    /**
     * Плавно раскрывает/скрывает настройки уведомлений, анимируя ВЕСЬ родительский контейнер,
     * чтобы нижние кнопки ехали плавно, и исключает ScrollView, чтобы избежать скачков.
     */
    private void toggleNotificationSettings(boolean isExpanded) {
        if (clProfileContent == null || llNotificationDetails == null || nestedScrollView == null) return;

        // Создаем анимацию AutoTransition (Fade + ChangeBounds)
        androidx.transition.AutoTransition transition = new androidx.transition.AutoTransition();
        transition.setDuration(300);

        // ВАЖНО: Исключаем сам ScrollView из целей анимации, чтобы он не дергался
        transition.excludeTarget(nestedScrollView, true);

        // Запускаем анимацию на РОДИТЕЛЬСКОМ контейнере (ConstraintLayout)
        // Это заставит ConstraintLayout плавно пересчитать позиции всех детей (включая нижние кнопки)
        androidx.transition.TransitionManager.beginDelayedTransition(clProfileContent, transition);

        // Меняем видимость
        llNotificationDetails.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
    }

    private void updateMorningBriefingState(boolean isEnabled) {
        if (llMorningTimeContainer == null || tvMorningTimeLabel == null || tvMorningTimeValue == null) return;

        if (isEnabled) {
            // Активное состояние: Полная непрозрачность, кликабельно
            llMorningTimeContainer.animate().alpha(1.0f).setDuration(200).start();
            llMorningTimeContainer.setEnabled(true);

            // Восстанавливаем цвет текста (на всякий случай)
            tvMorningTimeLabel.setAlpha(1.0f);
            tvMorningTimeValue.setAlpha(1.0f);
        } else {
            // Неактивное состояние: Полупрозрачность, не кликабельно
            llMorningTimeContainer.animate().alpha(0.4f).setDuration(200).start();
            llMorningTimeContainer.setEnabled(false);
        }
    }
    /**
     * Показывает диалог выбора времени
     */
    /**
     * Показывает диалог выбора времени в едином стиле приложения
     */
    /**
     * Показывает диалог выбора времени и сохраняет его в Firestore через update
     */
    /**
     * Показывает диалог выбора времени и сохраняет время + часовой пояс
     */
    private void showTimePicker() {
        if (getChildFragmentManager().isStateSaved()) return;

        int hour = 7;
        int minute = 0;

        if (tvMorningTimeValue != null) {
            String timeText = tvMorningTimeValue.getText().toString();
            try {
                if (timeText.contains(":")) {
                    String[] parts = timeText.split(":");
                    if (parts.length == 2) {
                        hour = Integer.parseInt(parts[0]);
                        minute = Integer.parseInt(parts[1]);
                    }
                }
            } catch (NumberFormatException e) {
                e.printStackTrace();
            }
        }

        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(hour)
                .setMinute(minute)
                .setTitleText("Выберите время отправки")
                .setTheme(R.style.App_MaterialTimePicker_Light)
                .build();

        picker.addOnPositiveButtonClickListener(v -> {
            String newTime = String.format(java.util.Locale.getDefault(), "%02d:%02d", picker.getHour(), picker.getMinute());

            if (tvMorningTimeValue != null) {
                tvMorningTimeValue.setText(newTime);
            }

            if (getActivity() != null) {
                SharedPreferences prefs = getActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
                prefs.edit().putString("morning_briefing_time", newTime).apply();
            }

            if (currentUser != null && db != null) {
                // Получаем текущий часовой пояс устройства (например, "Europe/Moscow" или "Asia/Novosibirsk")
                String timeZone = java.util.TimeZone.getDefault().getID();

                Map<String, Object> updates = new HashMap<>();
                updates.put("notificationSettings.morningTime", newTime);
                updates.put("notificationSettings.timeZone", timeZone); // <--- ВАЖНОЕ ДОБАВЛЕНИЕ

                db.collection("users_family").document(currentUser.getUid())
                        .update(updates)
                        .addOnFailureListener(e -> {
                            // Fallback для создания структуры, если её нет
                            Map<String, Object> settings = new HashMap<>();
                            settings.put("morningTime", newTime);
                            settings.put("morningBriefingEnabled", true);
                            settings.put("timeZone", timeZone);

                            Map<String, Object> root = new HashMap<>();
                            root.put("notificationSettings", settings);

                            db.collection("users_family").document(currentUser.getUid())
                                    .set(root, com.google.firebase.firestore.SetOptions.merge());
                        });
            }
        });

        picker.show(getChildFragmentManager(), "tag_time_picker");
    }

    private void animateButtonVisibility(View button, boolean show) {
        if (getContext() == null || button == null) return;
        if (show) {
            if (button.getVisibility() != View.VISIBLE) {
                button.setVisibility(View.VISIBLE);
                button.startAnimation(AnimationUtils.loadAnimation(getContext(), R.anim.slide_down));
            }
        } else {
            if (button.getVisibility() == View.VISIBLE) {
                Animation slideUp = AnimationUtils.loadAnimation(getContext(), R.anim.slide_up);
                slideUp.setAnimationListener(new Animation.AnimationListener() {
                    @Override
                    public void onAnimationStart(Animation animation) {
                    }

                    @Override
                    public void onAnimationEnd(Animation animation) {
                        if (button != null) button.setVisibility(View.GONE);
                    }

                    @Override
                    public void onAnimationRepeat(Animation animation) {
                    }
                });
                button.startAnimation(slideUp);
            }
        }
    }

    private String getRankFromRating(long rating) {
        if (rating < 200) return "Новичок";
        if (rating < 1000) return "Опытный";
        return "Мастер";
    }

    // ▼▼▼ ИЗМЕНЕННЫЙ МЕТОД (formatTimeInApp) ▼▼▼
    private String formatTimeInApp(Timestamp creationTimestamp) {
        if (creationTimestamp == null) return "?";

        // ▼▼▼ ИСПОЛЬЗУЕМ НОВЫЙ МЕТОД ▼▼▼
        return formatDuration(creationTimestamp.toDate());
    }

    // ▼▼▼ НАЧАЛО: НОВЫЕ МЕТОДЫ ДЛЯ СЧЕТЧИКА ВРЕМЕНИ ▼▼▼

    /**
     * Запускает Runnable, который обновляет таймер каждую секунду.
     */
    private void startTimeUpdater() {
        // Если дата не загружена или TextView нет, не запускаем
        if (userCreationDate == null || tvTimeInApp == null) {
            return;
        }

        // Если таймер еще не создан, создаем его
        if (timeUpdaterRunnable == null) {
            timeUpdaterRunnable = new Runnable() {
                @Override
                public void run() {
                    if (userCreationDate != null && tvTimeInApp != null && isAdded()) {
                        // Рассчитываем и устанавливаем новое время
                        String duration = formatDuration(userCreationDate);
                        tvTimeInApp.setText("С нами уже: " + duration);

                        // Повторяем через 1 секунду
                        timeHandler.postDelayed(this, 1000);
                    }
                }
            };
        }

        // Удаляем старые задачи (если есть) и запускаем новую
        timeHandler.removeCallbacks(timeUpdaterRunnable);
        timeHandler.post(timeUpdaterRunnable);
    }

    /**
     * Останавливает таймер обновления времени.
     */
    private void stopTimeUpdater() {
        if (timeUpdaterRunnable != null) {
            timeHandler.removeCallbacks(timeUpdaterRunnable);
        }
    }

    /**
     * Заменяет старый formatTimeInApp.
     * Использует java.time.Period для точного подсчета лет, месяцев и дней.
     */
    private String formatDuration(Date startDate) {
        if (startDate == null) return "Неизвестно";

        // Используем современные API времени (java.time)
        LocalDateTime start = startDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        LocalDateTime now = LocalDateTime.now();

        // Вычисляем разницу по компонентам
        long years = java.time.temporal.ChronoUnit.YEARS.between(start, now);
        LocalDateTime temp = start.plusYears(years);

        long months = java.time.temporal.ChronoUnit.MONTHS.between(temp, now);
        temp = temp.plusMonths(months);

        long days = java.time.temporal.ChronoUnit.DAYS.between(temp, now);
        temp = temp.plusDays(days);

        long hours = java.time.temporal.ChronoUnit.HOURS.between(temp, now);
        temp = temp.plusHours(hours);

        long minutes = java.time.temporal.ChronoUnit.MINUTES.between(temp, now);

        StringBuilder sb = new StringBuilder();

        if (years > 0) {
            // Формат: Годы, Месяцы, Дни
            sb.append(years).append(getYearSuffix(years)).append(" ");
            if (months > 0) sb.append(months).append(getMonthSuffix(months)).append(" ");
            if (days > 0) sb.append(days).append(getDaySuffix(days));
        } else if (months > 0) {
            // Формат: Месяцы, Дни, Часы
            sb.append(months).append(getMonthSuffix(months)).append(" ");
            if (days > 0) sb.append(days).append(getDaySuffix(days)).append(" ");
            if (hours > 0) sb.append(hours).append(getHourSuffix(hours));
        } else if (days > 0) {
            // Формат: Дни, Часы, Минуты
            sb.append(days).append(getDaySuffix(days)).append(" ");
            if (hours > 0) sb.append(hours).append(getHourSuffix(hours)).append(" ");
            if (minutes > 0) sb.append(minutes).append(getMinuteSuffix(minutes));
        } else {
            // Формат: Часы, Минуты
            if (hours > 0) sb.append(hours).append(getHourSuffix(hours)).append(" ");
            sb.append(minutes).append(getMinuteSuffix(minutes));
        }

        if (sb.length() == 0) {
            return "Только что";
        }

        return sb.toString().trim();
    }

    // ▲▲▲ КОНЕЦ: НОВЫЕ МЕТОДЫ ▲▲▲

    // ▼▼▼ Старые методы (get...Suffix) все еще НУЖНЫ для formatDuration ▼▼▼

    private String getYearSuffix(long years) {
        long lastDigit = years % 10;
        long lastTwoDigits = years % 100;

        if (lastDigit == 1 && lastTwoDigits != 11) return " год";
        if (lastDigit >= 2 && lastDigit <= 4 && (lastTwoDigits < 10 || lastTwoDigits >= 20))
            return " года";
        return " лет";
    }

    private String getMonthSuffix(long months) {
        long lastDigit = months % 10;
        long lastTwoDigits = months % 100;

        if (lastDigit == 1 && lastTwoDigits != 11) return " месяц";
        if (lastDigit >= 2 && lastDigit <= 4 && (lastTwoDigits < 10 || lastTwoDigits >= 20))
            return " месяца";
        return " месяцев";
    }

    private String getDaySuffix(long days) {
        long lastDigit = days % 10;
        long lastTwoDigits = days % 100;

        if (lastDigit == 1 && lastTwoDigits != 11) return " день";
        if (lastDigit >= 2 && lastDigit <= 4 && (lastTwoDigits < 10 || lastTwoDigits >= 20))
            return " дня";
        return " дней";
    }

    private String getHourSuffix(long hours) {
        long lastDigit = hours % 10;
        long lastTwoDigits = hours % 100;

        if (lastDigit == 1 && lastTwoDigits != 11) return " час";
        if (lastDigit >= 2 && lastDigit <= 4 && (lastTwoDigits < 10 || lastTwoDigits >= 20))
            return " часа";
        return " часов";
    }

    private String getMinuteSuffix(long minutes) {
        long lastDigit = minutes % 10;
        long lastTwoDigits = minutes % 100;

        if (lastDigit == 1 && lastTwoDigits != 11) return " минута";
        if (lastDigit >= 2 && lastDigit <= 4 && (lastTwoDigits < 10 || lastTwoDigits >= 20))
            return " минуты";
        return " минут";
    }


    @Override
    public void onGroupInvitationAccepted() {
        if (getContext() != null && isAdded()) {
            Toast.makeText(getContext(), "Приглашение принято! Обновление списка групп...", Toast.LENGTH_SHORT).show();
        }
    }

    // --- МЕТОДЫ ДЛЯ БЛОКА НАСТРОЕНИЯ (с PieChart) ---
    private void loadMoodData() {
        if (currentUser == null || !isAdded()) {
            showMoodMessage("Ошибка: пользователь не найден.", true);
            return;
        }

        // Удаляем старый слушатель, чтобы не дублировать
        if (moodListener != null) {
            moodListener.remove();
        }

        showMoodMessage("Загрузка данных...", false);

        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);
        calendar.set(java.util.Calendar.MINUTE, 0);
        calendar.set(java.util.Calendar.SECOND, 0);
        calendar.set(java.util.Calendar.MILLISECOND, 0);
        java.util.Date startOfDay = calendar.getTime();
        com.google.firebase.Timestamp startTimestamp = new com.google.firebase.Timestamp(startOfDay);

        calendar.add(java.util.Calendar.DAY_OF_YEAR, 1);
        java.util.Date startOfNextDay = calendar.getTime();
        com.google.firebase.Timestamp endTimestamp = new com.google.firebase.Timestamp(startOfNextDay);

        // СЛУШАЕМ изменения в реальном времени
        moodListener = db.collection("users_family").document(currentUser.getUid())
                .collection("emotions")
                .whereGreaterThanOrEqualTo("timestamp", startTimestamp)
                .whereLessThan("timestamp", endTimestamp)
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        android.util.Log.w(TAG, "Listen failed.", e);
                        if (isAdded()) {
                            showMoodMessage("Не удалось загрузить данные.", true);
                        }
                        return;
                    }

                    if (!isAdded()) return;

                    if (snapshots != null && !snapshots.isEmpty()) {
                        processMoodData(snapshots);
                    } else {
                        showNoMoodDataToday();
                    }
                });
    }


    private void processMoodData(com.google.firebase.firestore.QuerySnapshot snapshots) {
        if (!isAdded() || getContext() == null || llMoodDetailsRight == null || moodPieChart == null) {
            android.util.Log.w(TAG, "processMoodData: Prerequisites not met.");
            return;
        }

        // 1. Убираем "пустое" состояние
        llMoodEmptyState.setVisibility(View.GONE);

        // 2. Возвращаем заголовок
        tvMoodTitle.setText("Настроение (Сегодня)");

        // 3. ВАЖНО: Устанавливаем слушатель нажатия для навигации
        cardMoodOverview.setOnClickListener(v -> {
            if (sharedViewModel != null) {
                sharedViewModel.requestHighlightEmotionWidget();
                sharedViewModel.requestCalendarNavigation();
            }
        });

        // 4. Показываем элементы
        llMoodDetailsRight.setVisibility(View.VISIBLE);
        moodPieChart.setVisibility(View.VISIBLE);
        btnMoodDetails.setVisibility(View.VISIBLE);

        // Логика построения графика (без изменений, но приведена полностью)
        java.util.Map<String, Long> emotionCounts = snapshots.getDocuments().stream()
                .map(doc -> doc.getString("emotion"))
                .filter(emotionId -> emotionId != null && !emotionId.equals("unknown"))
                .collect(java.util.stream.Collectors.groupingBy(java.util.function.Function.identity(), java.util.stream.Collectors.counting()));

        if (emotionCounts.isEmpty()) {
            showNoMoodDataToday();
            return;
        }

        llMoodDetailsRight.removeAllViews();
        if (tvMoodMessage != null) tvMoodMessage.setVisibility(View.GONE);

        long totalEmotions = 0;
        java.util.List<String> emotionOrder = java.util.List.of("radost", "neitral", "grust", "gnev", "strax");
        java.util.ArrayList<com.github.mikephil.charting.data.PieEntry> entries = new java.util.ArrayList<>();
        java.util.ArrayList<Integer> colors = new java.util.ArrayList<>();

        for (String emotionId : emotionOrder) {
            long count = emotionCounts.getOrDefault(emotionId, 0L);
            totalEmotions += count;
            if (count > 0) {
                addEmojiCounter(llMoodDetailsRight, emotionId, count);
                entries.add(new com.github.mikephil.charting.data.PieEntry(count, getEmotionName(emotionId)));
                colors.add(androidx.core.content.ContextCompat.getColor(getContext(), getColorResForEmotion(emotionId)));
            }
        }

        com.github.mikephil.charting.data.PieDataSet dataSet = new com.github.mikephil.charting.data.PieDataSet(entries, "Emotions");
        dataSet.setDrawIcons(false);
        dataSet.setSliceSpace(3f);
        dataSet.setSelectionShift(5f);
        dataSet.setColors(colors);

        // Настройка линий значений
        dataSet.setValueLinePart1OffsetPercentage(80.f);
        dataSet.setValueLinePart1Length(0.3f);
        dataSet.setValueLinePart2Length(0.5f);
        dataSet.setYValuePosition(com.github.mikephil.charting.data.PieDataSet.ValuePosition.OUTSIDE_SLICE);
        dataSet.setXValuePosition(com.github.mikephil.charting.data.PieDataSet.ValuePosition.OUTSIDE_SLICE);
        dataSet.setValueTextColor(android.graphics.Color.WHITE);
        dataSet.setValueTextSize(12f);

        com.github.mikephil.charting.data.PieData data = new com.github.mikephil.charting.data.PieData(dataSet);
        data.setDrawValues(true);
        data.setValueFormatter(new com.github.mikephil.charting.formatter.DefaultValueFormatter(0));

        moodPieChart.setCenterText(String.valueOf(totalEmotions) + "\n" + getRecordSuffix(totalEmotions));
        moodPieChart.setCenterTextColor(androidx.core.content.ContextCompat.getColor(getContext(), R.color.tab_color_profile));
        moodPieChart.setCenterTextSize(14f);
        moodPieChart.setData(data);
        moodPieChart.invalidate();
        moodPieChart.animateY(1000, com.github.mikephil.charting.animation.Easing.EaseInOutQuad);
    }

    /**
     * Добавляет анимацию уменьшения при нажатии (Scale effect)
     */
    private void addScaleAnimation(View view) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate()
                            .scaleX(0.95f)
                            .scaleY(0.95f)
                            .setDuration(100)
                            .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                            .start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(100)
                            .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                            .start();
                    break;
            }
            // Возвращаем false, чтобы OnClickListener (который ниже) тоже сработал
            return false;
        });
    }

    private void addEmojiCounter(LinearLayout container, String emotionId, long count) {
        if (getContext() == null || !isAdded() || container == null) return;

        // 1. "Надуваем" макет
        View counterView = LayoutInflater.from(getContext()).inflate(R.layout.item_emoji_counter, container, false);

        // 2. Находим View
        ImageView ivEmoji = counterView.findViewById(R.id.iv_emoji_counter_icon);
        TextView tvCount = counterView.findViewById(R.id.tv_emoji_counter_count);
        TextView tvName = counterView.findViewById(R.id.tv_emoji_counter_name);

        if (ivEmoji == null || tvCount == null || tvName == null) {
            Log.e(TAG, "addEmojiCounter: Could not find views inside item_emoji_counter layout.");
            return;
        }

        // 3. Заполняем данными
        Glide.with(this)
                .load(EmotionIconResolver.getIconRes(emotionId))
                .error(R.drawable.ic_placeholder_image)
                .into(ivEmoji);
        tvCount.setText(String.valueOf(count));
        tvCount.setTextColor(ContextCompat.getColor(getContext(), getColorResForEmotion(emotionId)));
        tvName.setText(getEmotionName(emotionId));

        // ▼▼▼ НОВЫЙ БЛОК: Настройка LayoutParams для адаптивного размера ▼▼▼
        // Так как 'container' - это LinearLayout, мы можем использовать LinearLayout.LayoutParams
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, // Ширина - во всю родителя (llMoodDetailsRight)
                0 // ВЫСОТА = 0dp
        );
        params.weight = 1.0f; // ВЕС = 1

        // Добавим небольшие отступы между элементами, если их несколько
        if (container.getChildCount() > 0) {
            params.topMargin = (int) (4 * getResources().getDisplayMetrics().density); // 4dp
        }

        // Применяем новые параметры к 'counterView'
        counterView.setLayoutParams(params);
        // ▲▲▲ КОНЕЦ НОВОГО БЛОКА ▲▲▲

        // 4. Добавляем View в контейнер
        container.addView(counterView);
    }

    // ▼▼▼ ИЗМЕНЕННЫЙ МЕТОД (Теперь показывает "Грусть", а не пустую диаграмму) ▼▼▼
    private void showNoMoodDataToday() {
        if (!isAdded() || getContext() == null || cardMoodOverview == null) return;

        tvMoodTitle.setText("Настроение (Сегодня)");

        moodPieChart.setVisibility(View.GONE);
        llMoodDetailsRight.setVisibility(View.GONE);
        tvMoodMessage.setVisibility(View.GONE);
        btnMoodDetails.setVisibility(View.GONE);

        llMoodEmptyState.setVisibility(View.VISIBLE);

        if (llMoodEmptyStateIcon != null) {
            com.bumptech.glide.Glide.with(this)
                    .load(EmotionIconResolver.getIconRes("grust"))
                    .error(R.drawable.ic_placeholder_image)
                    .into(llMoodEmptyStateIcon);
        }

        if (tvMoodEmptyStateText != null) {
            tvMoodEmptyStateText.setText("Как вы себя чувствуете сегодня?");
        }

        // ВАЖНО: Навигация при клике
        cardMoodOverview.setOnClickListener(v -> {
            if (sharedViewModel != null) {
                sharedViewModel.requestHighlightEmotionWidget();
                sharedViewModel.requestCalendarNavigation();
            }
        });
    }


    private void showMoodMessage(String message, boolean isError) {
        if (!isAdded() || llMoodDetailsRight == null || moodPieChart == null || getContext() == null)
            return;

        // ▼▼▼ ДОБАВЛЕНО ▼▼▼
        // Убираем "пустое" состояние
        llMoodEmptyState.setVisibility(View.GONE);
        cardMoodOverview.setOnClickListener(null); // Убираем листенер
        tvMoodTitle.setText("Настроение (Сегодня)"); // Возвращаем заголовок

        // Показываем "data" views
        llMoodDetailsRight.setVisibility(View.VISIBLE);
        btnMoodDetails.setVisibility(View.VISIBLE);
        // ▲▲▲ КОНЕЦ ▲▲▲

        llMoodDetailsRight.removeAllViews();
        llMoodDetailsRight.setVisibility(View.VISIBLE);

        if (tvMoodMessage != null) {
            tvMoodMessage.setText(message);
            tvMoodMessage.setVisibility(View.VISIBLE);
            if (isError) {
                tvMoodMessage.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark));
            } else {
                tvMoodMessage.setTextColor(ContextCompat.getColor(requireContext(), R.color.grey_icon_tint));
            }
            if (tvMoodMessage.getParent() == null) {
                llMoodDetailsRight.addView(tvMoodMessage);
            }
        } else {
            TextView messageView = new TextView(getContext());
            messageView.setText(message);
            if (isError) {
                messageView.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark));
            } else {
                messageView.setTextColor(ContextCompat.getColor(requireContext(), R.color.grey_icon_tint));
            }
            messageView.setGravity(android.view.Gravity.CENTER_VERTICAL);
            llMoodDetailsRight.addView(messageView);
        }


        moodPieChart.setVisibility(View.INVISIBLE);
        moodPieChart.clear();
    }

    private int getColorResForEmotion(String emotionId) {
        switch (emotionId) {
            case "radost":
                return R.color.emotion_radost_color;
            case "grust":
                return R.color.emotion_grust_color;
            case "gnev":
                return R.color.emotion_gnev_color;
            case "strax":
                return R.color.emotion_strax_color;
            case "neitral":
            default:
                return R.color.emotion_neitral_color;
        }
    }

    private String getEmotionName(String emotionId) {
        switch (emotionId) {
            case "radost":
                return "Радость";
            case "grust":
                return "Грусть";
            case "gnev":
                return "Гнев";
            case "strax":
                return "Страх";
            case "neitral":
            default:
                return "Нейтраль";
        }
    }


    private String getRecordSuffix(long count) {
        if (count % 10 == 1 && count % 100 != 11) return "запись";
        if (count % 10 >= 2 && count % 10 <= 4 && (count % 100 < 10 || count % 100 >= 20))
            return "записи";
        return "записей";
    }

    private void handleHighlightRequest(HighlightTarget target) {
        if (nestedScrollView == null) return;

        View targetView = null;
        switch (target) {
            case FAMILY_MANAGEMENT:
                // Выбираем видимую карточку семьи (создание или управление)
                targetView = (cardManageFamily.getVisibility() == View.VISIBLE) ? cardManageFamily : cardCreateFamily;
                break;
            case GROUP_MANAGEMENT:
                targetView = cardGroupsContainer;
                break;
        }

        if (targetView != null) {
            // Запускаем прокрутку и подсветку
            // Добавляем небольшую задержку, чтобы ViewPager успел прорисовать фрагмент
            View finalTargetView = targetView;
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (isAdded() && nestedScrollView != null && finalTargetView != null) {
                    // Прокручиваем NestedScrollView до нужной карточки
                    nestedScrollView.smoothScrollTo(0, finalTargetView.getTop() - 20); // 20px отступ
                    // Применяем эффект подсветки
                    applyHighlight(finalTargetView);
                }
            }, 100); // 100 мс задержка
        }
    }

    private void applyHighlight(View targetView) {
        if (getContext() == null || !isAdded()) {
            return;
        }
        // Запускаем цикл анимации 3 раза
        runHighlightAnimation(targetView, 3);
    }

    private void runHighlightAnimation(View targetView, int repetitionsLeft) {
        if (getContext() == null || !isAdded() || repetitionsLeft <= 0) {
            // Если вышли из фрагмента или повторы закончились, выходим.
            return;
        }

        // Сбрасываем состояние перед каждой итерацией
        targetView.clearAnimation();
        targetView.setScaleX(1.0f);
        targetView.setScaleY(1.0f);
        targetView.setAlpha(1.0f);

        // --- ЭТАП 1: "Вдох" (Потускнение и сжатие) ---
        targetView.animate()
                .alpha(0.4f)
                .scaleX(0.98f)
                .scaleY(0.98f)
                .setDuration(150) // Немного быстрее для цикла
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        super.onAnimationEnd(animation);
                        if (!isAdded()) return;

                        // --- ЭТАП 2: "Рывок" (Яркость и "выпрыгивание") ---
                        targetView.animate()
                                .alpha(1.0f)
                                .scaleX(1.04f) // Чуть больше нормы
                                .scaleY(1.04f)
                                .setDuration(250) // Немного быстрее
                                .setInterpolator(new android.view.animation.OvershootInterpolator(2.0f)) // Эффект "пружины"
                                .setListener(new AnimatorListenerAdapter() {
                                    @Override
                                    public void onAnimationEnd(Animator animation) {
                                        super.onAnimationEnd(animation);
                                        if (!isAdded()) return;

                                        // --- ЭТАП 3: "Возврат" (Возвращение в норму) ---
                                        targetView.animate()
                                                .scaleX(1.0f)
                                                .scaleY(1.0f)
                                                .setDuration(200) // Быстрый возврат
                                                .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                                                .setListener(new AnimatorListenerAdapter() {
                                                    @Override
                                                    public void onAnimationEnd(Animator animation) {
                                                        super.onAnimationEnd(animation);
                                                        // --- ЭТАП 4: ПОВТОР ---
                                                        // После завершения, запускаем следующий цикл
                                                        runHighlightAnimation(targetView, repetitionsLeft - 1);
                                                    }
                                                })
                                                .start();
                                    }
                                })
                                .start();
                    }
                })
                .start();
    }

    // =========================================================
    // ЛОГИКА АДМИНА (ПУБЛИКАЦИЯ ОБНОВЛЕНИЙ)
    // =========================================================

    // 5. Диалог АДМИНА (Публикация) - ИСПРАВЛЕН ПУТЬ К ФАЙЛУ
// 5. Диалог АДМИНА (Публикация)
// 5. Диалог АДМИНА (Публикация) - ИСПРАВЛЕННЫЙ
// 5. Диалог АДМИНА (Публикация) - ОБНОВЛЕННОЕ ИМЯ ФАЙЛА
    private void showAdminUpdateDialog() {
        if (getContext() == null) return;

        toggleBlur(true);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_admin_publish, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        android.widget.EditText etCode = dialogView.findViewById(R.id.et_version_code);
        android.widget.EditText etName = dialogView.findViewById(R.id.et_version_name);
        android.widget.EditText etChanges = dialogView.findViewById(R.id.et_changes);
        android.widget.EditText etUrl = dialogView.findViewById(R.id.et_url);
        MaterialButton btnPublish = dialogView.findViewById(R.id.btn_publish);

        try {
            android.content.pm.PackageInfo pInfo = getContext().getPackageManager().getPackageInfo(getContext().getPackageName(), 0);
            long currentCode = android.os.Build.VERSION.SDK_INT >= 28 ? pInfo.getLongVersionCode() : pInfo.versionCode;
            etCode.setText(String.valueOf(currentCode + 1));
            etName.setText(pInfo.versionName);
        } catch (Exception e) { e.printStackTrace(); }

        db.collection("app_info_family").document("update").get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                String oldChanges = doc.getString("changes");
                if (oldChanges != null) etChanges.setText(oldChanges);
                etUrl.setText("");
            }
        });

        btnPublish.setOnClickListener(v -> {
            String codeStr = etCode.getText().toString().trim();
            String name = etName.getText().toString().trim();
            String changes = etChanges.getText().toString().trim();
            String manualUrl = (etUrl != null) ? etUrl.getText().toString().trim() : "";

            if (codeStr.isEmpty()) {
                Toast.makeText(getContext(), "Введите код версии!", Toast.LENGTH_SHORT).show();
                return;
            }

            btnPublish.setEnabled(false);
            btnPublish.setText("Поиск файла...");

            if (manualUrl.isEmpty()) {
                // ▼▼▼ ИЗМЕНЕНИЕ: Ищем FamilyCalendar.apk ▼▼▼
                String storagePath = "updates_family/FamilyCalendar.apk";

                StorageReference fileRef = storage.getReference().child(storagePath);

                fileRef.getDownloadUrl()
                        .addOnSuccessListener(uri -> {
                            String downloadUrl = uri.toString();
                            saveUpdateToFirestore(Long.parseLong(codeStr), name, downloadUrl, changes, dialog);
                        })
                        .addOnFailureListener(e -> {
                            btnPublish.setEnabled(true);
                            btnPublish.setText("Опубликовать");
                            Log.e(TAG, "Storage Error", e);
                            Toast.makeText(getContext(), "Ошибка: Файл " + storagePath + " не найден в Storage!", Toast.LENGTH_LONG).show();
                        });
            } else {
                saveUpdateToFirestore(Long.parseLong(codeStr), name, manualUrl, changes, dialog);
            }
        });

        dialog.setOnDismissListener(d -> toggleBlur(false));
        dialog.show();
    }


    private void saveUpdateToFirestore(long code, String name, String url, String changes, android.app.Dialog dialog) {
        Map<String, Object> updateData = new HashMap<>();
        updateData.put("version_code", code);
        updateData.put("version_name", name);
        updateData.put("download_url", url);
        updateData.put("changes", changes);
        updateData.put("timestamp", FieldValue.serverTimestamp());

        // ▼▼▼ ИЗМЕНЕНИЕ: Пишем в "app_info_family" ▼▼▼
        db.collection("app_info_family").document("update")
                .set(updateData)
                .addOnSuccessListener(aVoid -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Обновление опубликовано! 🔥", Toast.LENGTH_SHORT).show();
                    }
                    dialog.dismiss();
                    // Сразу проверяем у себя
                    checkAppVersionSystem();
                })
                .addOnFailureListener(e -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Ошибка записи в БД: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
    // === ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ИНТЕРФЕЙСА ===

    private void toggleBlur(boolean blur) {
        if (getContext() == null || clProfileContent == null) return;

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            // Для Android 12+ используем настоящее размытие
            if (blur) {
                clProfileContent.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(
                        10f, 10f, android.graphics.Shader.TileMode.CLAMP));
            } else {
                clProfileContent.setRenderEffect(null);
            }
        } else {
            // Для старых версий просто затемняем экран
            clProfileContent.animate()
                    .alpha(blur ? 0.3f : 1.0f)
                    .setDuration(300)
                    .start();
        }
    }
}