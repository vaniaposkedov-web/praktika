package com.example.calendarfamely.events.ui;

import static java.lang.Math.abs;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ViewSwitcher;
import android.util.TypedValue;
import android.view.Window;
import android.view.WindowManager;
import android.util.DisplayMetrics;

import com.example.calendarfamely.UserActivityLogger;
import com.example.calendarfamely.events.ui.adapters.OnTaskInteractionListener;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.CompositePageTransformer;
import androidx.viewpager2.widget.MarginPageTransformer;
import androidx.viewpager2.widget.ViewPager2;

import com.example.calendarfamely.R;
import com.example.calendarfamely.SharedViewModel;
import com.example.calendarfamely.events.model.Event;
import com.example.calendarfamely.events.ui.adapters.CalendarMonthPagerAdapter;
import com.example.calendarfamely.events.ui.adapters.EventAdapter;
import com.example.calendarfamely.events.ui.adapters.MiniMonthAdapter;
import com.example.calendarfamely.events.ui.adapters.TaskAdapter;
import com.example.calendarfamely.events.ui.adapters.YearPagerAdapter;
import com.example.calendarfamely.events.ui.view.CustomCalendarView;
import com.example.calendarfamely.util.CalendarParser;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import androidx.core.widget.TextViewCompat;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EventFragment extends Fragment
        implements MiniMonthAdapter.OnMonthClickListener,
        EventAdapter.OnEventInteractionListener,
        ImageSourceBottomSheetFragment.ImageSourceListener,
        EditEventDialogFragment.OnEventUpdatedListener,
        CalendarMonthFragment.CalendarInteractionListener,
        OnTaskInteractionListener{

    private static final String TAG = "EventFragment";

    private Button btnAddEvent;
    private FrameLayout notificationOverlay;
    private TabLayout tabLayoutEvents;
    private ViewPager2 viewPagerEvents;
    private ViewSwitcher motivationalViewSwitcher;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private String userId;
    private ListenerRegistration personalEventsListener;
    private ListenerRegistration groupEventsListener;
    public List<Event> personalEvents = new ArrayList<>();
    public List<Event> groupEvents = new ArrayList<>();
    public List<Event> tasks = new ArrayList<>();
    public EventAdapter personalEventAdapter;
    public EventAdapter groupEventAdapter;
    public TaskAdapter taskAdapter;
    private SharedViewModel sharedViewModel;
    private final ColorDrawable highlightDrawable = new ColorDrawable(Color.WHITE);
    private int phraseIndex = 0;
    private final Handler phraseHandler = new Handler(Looper.getMainLooper());
    private final String[] motivationalPhrases = {
            "Новый день — новый шанс стать лучше.",
            "Маленькие шаги ведут к большим результатам.",
            "Верь в себя, и всё получится.",
            "Двигайся к цели, и она станет ближе.",
            "Ошибка — не страшно. Страшно стоять на месте.",
            "Будущее создается сегодня, а не завтра.",
            "Порядок в мыслях — порядок в делах.",
            "Успех — это сумма ежедневных маленьких усилий.",
            "Начни с тем, что есть. Делай то, что можешь.",
            "Лучшее время действовать — сейчас."
    };
    private String selectedEventId;
    private float density;
    private ActivityResultLauncher<Intent> addEventLauncher;
    private ActivityResultLauncher<Intent> pickImageLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private Uri tempImageUri;
    private View calendarCard, calendarCardMini;
    private ViewPager2 calendarGridViewPager;
    private CalendarMonthPagerAdapter calendarMonthAdapter;
    private ViewPager2 miniMonthsViewPager;
    private YearPagerAdapter yearPagerAdapter;
    private TextView todayButton;
    private List<WidgetItem> widgetItemsList;
    private View yearViewTrigger, yearViewTriggerMini;

    private TextView yearTextHeader, monthTextHeader;
    private TextView yearTextHeaderMini, monthTextHeaderMini;
    private ImageView yearHeaderIcon;
    private Calendar currentDisplayedDate = Calendar.getInstance();
    private Animation buttonClickAnimation;
    private ViewPager2 widgetsViewPager;
    private ImageView widgetArrowLeft, widgetArrowRight;
    private WidgetAdapter widgetAdapter;
    private ImageView yearHeaderIconMini;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private ActivityResultLauncher<String> requestPermissionLauncher;



    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        addEventLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        updateCombinedEventDates();
                        // Listener сам обновит список, когда увидит новое событие
                    }
                }
        );

        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                        Uri imageUri = result.getData().getData();
                        uploadImageToStorage(selectedEventId, imageUri);
                    }
                }
        );

        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success) {
                        if (tempImageUri != null) {
                            uploadImageToStorage(selectedEventId, tempImageUri);
                        }
                    }
                }
        );

        // ▼▼▼ НОВЫЙ БЛОК: Регистрация лаунчера для запроса разрешения КАМЕРЫ ▼▼▼
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        // Разрешение получено, запускаем камеру
                        dispatchTakePictureIntent();
                    } else {
                        // Разрешение отклонено, показываем сообщение
                        Toast.makeText(getContext(), "Для использования камеры необходимо разрешение.", Toast.LENGTH_SHORT).show();
                    }
                }
        );
        // ▲▲▲ КОНЕЦ НОВОГО БЛОКА ▲▲▲
    }
    private String getFormattedDate(Calendar cal) {
        if (cal == null) return null;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return sdf.format(cal.getTime());
    }



    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @NonNull ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_event, container, false);

        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        initViews(view);
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }

        setupAdapters();
        setupViewPager();
        setupTabs();
        setupViewListeners();
        setupCalendarLogic();
        setupWidgets(); // <-- Логика приветственного диалога теперь внутри этого метода

        sharedViewModel.setSelectedDate(currentDisplayedDate);
        loadEventsForDate(getFormattedDate(currentDisplayedDate));

        sharedViewModel.calendarSettingsChanged.observe(getViewLifecycleOwner(), changed -> {
            if (changed != null && changed) {
                updateCombinedEventDates();
                sharedViewModel.calendarSettingsChanged.setValue(false);
            }
        });

        // ▼▼▼ НАЧАЛО: НОВЫЙ НАБЛЮДАТЕЛЬ (ДЛЯ АНИМАЦИИ) ▼▼▼
        sharedViewModel.getHighlightEmotionWidget().observe(getViewLifecycleOwner(), shouldHighlight -> {
            if (shouldHighlight != null && shouldHighlight) {
                // Получили сигнал из ProfileFragment
                runWidgetHighlightAnimation();
                // Сбрасываем флаг, чтобы не повторялось
                sharedViewModel.clearHighlightEmotionWidget();
            }
        });
        // ▲▲▲ КОНЕЦ: НОВЫЙ НАБЛЮДАТЕЛЬ ▼▲▲

        updateCombinedEventDates();

        return view;
    }
    // ▼▼▼ ИЗМЕНЕННЫЙ МЕТОД (Добавлено отключение "обрезки") ▼▼▼
// ▼▼▼ ИЗМЕНЕННЫЙ МЕТОД (Добавлено отключение "обрезки") ▼▼▼
    private void initViews(View view) {
        density = getResources().getDisplayMetrics().density;

        btnAddEvent = view.findViewById(R.id.btn_add_event);
        notificationOverlay = view.findViewById(R.id.notification_overlay);
        tabLayoutEvents = view.findViewById(R.id.tab_layout_events);
        viewPagerEvents = view.findViewById(R.id.view_pager_events);
        motivationalViewSwitcher = view.findViewById(R.id.vs_motivational_phrase);

        calendarGridViewPager = view.findViewById(R.id.calendar_grid_view_pager);
        calendarCard = view.findViewById(R.id.calendar_card);
        calendarCardMini = view.findViewById(R.id.calendar_card_mini);

        yearViewTrigger = view.findViewById(R.id.year_view_trigger);
        yearViewTriggerMini = view.findViewById(R.id.year_view_trigger_mini);

        miniMonthsViewPager = view.findViewById(R.id.mini_months_view_pager);

        todayButton = view.findViewById(R.id.today_button);

        yearTextHeader = view.findViewById(R.id.year_text_header);
        monthTextHeader = view.findViewById(R.id.month_text_header);
        yearHeaderIcon = view.findViewById(R.id.year_header_icon);

        yearTextHeaderMini = view.findViewById(R.id.year_text_header_mini);
        monthTextHeaderMini = view.findViewById(R.id.month_text_header_mini);

        // ▼▼▼ ИСПРАВЛЕНИЕ: Инициализация yearHeaderIconMini ▼▼▼
        yearHeaderIconMini = view.findViewById(R.id.year_header_icon_mini); // Добавлено!
        // ▲▲▲

        if (getContext() != null) {
            buttonClickAnimation = AnimationUtils.loadAnimation(getContext(), R.anim.button_click);
        }

        setupMotivationalSwitcher();

        widgetsViewPager = view.findViewById(R.id.widgets_view_pager);
        widgetArrowLeft = view.findViewById(R.id.widget_arrow_left);
        widgetArrowRight = view.findViewById(R.id.widget_arrow_right);

        if (widgetsViewPager != null) {
            setClippingRecursively(widgetsViewPager, false);
        }
    }// ▼▼▼ ИЗМЕНЕННЫЙ МЕТОД (Логика SharedPreferences) ▼▼▼


    // Добавьте это поле в начало класса EventFragment, если его там нет,
    // или убедитесь, что вы используете поле класса, а не локальную переменную.


    private void setupWidgets() {
        // 1. Инициализация списка и кэша (Без изменений)
        widgetItemsList = new ArrayList<>();
        WidgetItem galleryWidget = new WidgetItem(R.drawable.ic_widget_gallery, "Галерея", R.drawable.bg_widget_gallery);

        try {
            if (getContext() != null && userId != null) {
                android.content.SharedPreferences prefs = requireContext().getSharedPreferences("WidgetCache", android.content.Context.MODE_PRIVATE);
                java.util.Set<String> savedUrls = prefs.getStringSet("cached_photo_urls_" + userId, null);

                if (savedUrls != null && !savedUrls.isEmpty()) {
                    java.util.List<String> cachedUrls = new ArrayList<>(savedUrls);
                    java.util.Collections.shuffle(cachedUrls);
                    galleryWidget.setPhotoUrls(cachedUrls);
                } else {
                    galleryWidget.setPhotoUrls(new ArrayList<>());
                }
            }
        } catch (Exception e) {
            android.util.Log.e(TAG, "Ошибка чтения кэша виджета", e);
        }

        widgetItemsList.add(galleryWidget);
        widgetItemsList.add(new WidgetItem(R.drawable.ic_widget_emotion, "Эмоция", R.drawable.bg_widget_emotion));

        WidgetAdapter.OnWidgetClickListener widgetClickListener = position -> {
            if (position == 0) {
                getParentFragmentManager().beginTransaction()
                        .add(R.id.fragment_container, new GalleryFragment())
                        .addToBackStack(null)
                        .commit();
            } else if (position == 1) {
                if (userId != null) checkFirstEmotionLaunch();
            }
        };

        widgetAdapter = new WidgetAdapter(widgetItemsList, widgetClickListener);
        widgetsViewPager.setAdapter(widgetAdapter);

        // ▼▼▼ НАСТРОЙКИ СКРОЛЛА И АНИМАЦИИ ▼▼▼

        // 2. Горизонтальная ориентация
        widgetsViewPager.setOrientation(ViewPager2.ORIENTATION_HORIZONTAL);
        widgetsViewPager.setOffscreenPageLimit(3);

        // 3. iOS Анимация (Уменьшение при свайпе)
        CompositePageTransformer compositeTransformer = new CompositePageTransformer();
        // Добавляем небольшой маргин, чтобы виджеты не слипались при прокрутке
        compositeTransformer.addTransformer(new MarginPageTransformer((int) (4 * density)));
        compositeTransformer.addTransformer((page, position) -> {
            float absPos = Math.abs(position);
            // Плавное уменьшение масштаба от 1.0 до 0.85
            float scale = 0.85f + (1f - 0.85f) * (1f - Math.min(1f, absPos));

            page.setScaleX(scale);
            page.setScaleY(scale);

            // Легкая прозрачность для уходящих элементов
            page.setAlpha(0.5f + (1f - 0.5f) * (1f - Math.min(1f, absPos)));
        });
        widgetsViewPager.setPageTransformer(compositeTransformer);

        // 4. Фикс свайпов и обрезка
        RecyclerView recyclerView = (RecyclerView) widgetsViewPager.getChildAt(0);
        if (recyclerView != null) {
            recyclerView.setOverScrollMode(RecyclerView.OVER_SCROLL_NEVER);

            // Включаем обрезку, чтобы элементы не вылезали за 120dp
            recyclerView.setClipToPadding(true);
            recyclerView.setClipChildren(true);

            // Обработчик касаний для корректного горизонтального свайпа
            recyclerView.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
                @Override
                public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
                    if (rv.canScrollHorizontally(1) || rv.canScrollHorizontally(-1)) {
                        switch (e.getAction()) {
                            case MotionEvent.ACTION_DOWN:
                                rv.getParent().requestDisallowInterceptTouchEvent(true);
                                break;
                            case MotionEvent.ACTION_UP:
                            case MotionEvent.ACTION_CANCEL:
                                rv.getParent().requestDisallowInterceptTouchEvent(false);
                                break;
                        }
                    }
                    return false;
                }
                @Override
                public void onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {}
                @Override
                public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {}
            });
        }

        // 5. Стрелки
        widgetsViewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                widgetArrowLeft.setVisibility(position == 0 ? View.INVISIBLE : View.VISIBLE);
                widgetArrowRight.setVisibility(position == widgetAdapter.getItemCount() - 1 ? View.INVISIBLE : View.VISIBLE);
            }
        });

        widgetArrowLeft.setOnClickListener(v -> {
            int current = widgetsViewPager.getCurrentItem();
            if (current > 0) widgetsViewPager.setCurrentItem(current - 1, true);
        });

        widgetArrowRight.setOnClickListener(v -> {
            int current = widgetsViewPager.getCurrentItem();
            if (current < widgetAdapter.getItemCount() - 1) widgetsViewPager.setCurrentItem(current + 1, true);
        });

        loadWidgetPhotosFromHistory();
    }// ==========================================================
    // МЕТОД 1: Мгновенная загрузка из кэша телефона
    // ==========================================================

    private void loadWidgetPhotosFromHistory() {
        if (userId == null || widgetAdapter == null || widgetItemsList == null || widgetItemsList.isEmpty()) return;

        Task<QuerySnapshot> personalTask = db.collection("event_family")
                .whereEqualTo("userId", userId)
                .orderBy("date", Query.Direction.DESCENDING)
                .limit(50)
                .get();

        Task<QuerySnapshot> groupTask = db.collection("users_family").document(userId).get().onSuccessTask(userDoc -> {
            List<String> groupIds = (List<String>) userDoc.get("groupIds");
            if (groupIds != null && !groupIds.isEmpty()) {
                return db.collection("event_family")
                        .whereIn("groupId", groupIds)
                        .orderBy("date", Query.Direction.DESCENDING)
                        .limit(50)
                        .get();
            } else {
                return Tasks.forResult(null);
            }
        });

        Tasks.whenAllSuccess(personalTask, groupTask).addOnSuccessListener(results -> {
            if (!isAdded()) return;

            List<String> allHistoryUrls = new ArrayList<>();

            // ... (Логика сбора URL остается прежней) ...
            QuerySnapshot personalSnap = (QuerySnapshot) results.get(0);
            if (personalSnap != null) {
                for (QueryDocumentSnapshot doc : personalSnap) {
                    Event event = doc.toObject(Event.class);
                    if (event.getImageUrls() != null) allHistoryUrls.addAll(event.getImageUrls());
                }
            }
            Object result2 = results.get(1);
            if (result2 instanceof QuerySnapshot) {
                QuerySnapshot groupSnap = (QuerySnapshot) result2;
                for (QueryDocumentSnapshot doc : groupSnap) {
                    Event event = doc.toObject(Event.class);
                    if (event.getImageUrls() != null) allHistoryUrls.addAll(event.getImageUrls());
                }
            }

            // ▼▼▼ ИЗОЛЯЦИЯ ДАННЫХ: Сохраняем с ID пользователя ▼▼▼
            SharedPreferences prefs = requireContext().getSharedPreferences("WidgetCache", Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();

            if (!allHistoryUrls.isEmpty()) {
                // Сохраняем под уникальным ключом
                editor.putStringSet("cached_photo_urls_" + userId, new HashSet<>(allHistoryUrls));
                editor.apply();

                Collections.shuffle(allHistoryUrls);
                WidgetItem galleryWidget = widgetItemsList.get(0);
                galleryWidget.setPhotoUrls(allHistoryUrls);
                widgetAdapter.notifyItemChanged(0);
            } else {
                // Если фото нет - очищаем кэш этого пользователя и сам виджет
                editor.remove("cached_photo_urls_" + userId).apply();
                WidgetItem galleryWidget = widgetItemsList.get(0);
                galleryWidget.setPhotoUrls(new ArrayList<>()); // Пустой список
                widgetAdapter.notifyItemChanged(0);
            }
            // ▲▲▲

        }).addOnFailureListener(e -> {
            Log.e(TAG, "Ошибка загрузки истории для виджета", e);
        });
    }

    private void checkFirstEmotionLaunch() {
        if (getContext() == null) return;

        // Используем "AppPrefs"
        SharedPreferences prefs = requireActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);

        boolean hasSeenEmotionIntro = prefs.getBoolean("hasSeenEmotionIntro", false);

        if (!hasSeenEmotionIntro) {

            // 1. Создаем Builder, используя наш НОВЫЙ стиль
            AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), R.style.WelcomeEmotionDialogTheme);

            // 2. "Надуваем" (inflate) наш НОВЫЙ макет
            View dialogView = LayoutInflater.from(getContext())
                    .inflate(R.layout.dialog_welcome_emotion, null);

            // 3. Находим кнопку ВНУТРИ нашего макета
            Button btnAccept = dialogView.findViewById(R.id.btn_accept_welcome);

            // 4. Устанавливаем макет в билдер
            builder.setView(dialogView);
            builder.setCancelable(true);

            // 5. Создаем сам диалог
            AlertDialog dialog = builder.create();

            // Разрешаем закрытие по клику на фон
            if (dialog.getWindow() != null) {
                dialog.setCanceledOnTouchOutside(true);
            }

            // 6. Вешаем слушатель на НАШУ кнопку
            btnAccept.setOnClickListener(v -> {
                // Сохраняем флаг, чтобы больше не показывать
                prefs.edit().putBoolean("hasSeenEmotionIntro", true).apply();

                // Закрываем этот (приветственный) диалог
                dialog.dismiss();

                // Открываем "барабан" эмоций
                showEmotionDialog();
            });

            // 7. Показываем кастомный диалог
            dialog.show();

            // ▼▼▼ НОВЫЙ БЛОК: Настройка ширины окна ▼▼▼
            // (Этот код должен быть ПОСЛЕ dialog.show())
            if (dialog.getWindow() != null && getContext() != null && getActivity() != null) {
                // 1. Получаем окно диалога
                Window window = dialog.getWindow();

                // 2. Получаем размеры экрана
                DisplayMetrics displayMetrics = new DisplayMetrics();
                // Используем WindowManager из Activity
                getActivity().getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);

                // 3. Вычисляем желаемую ширину (90% от ширины экрана)
                // (Ты можешь поменять 0.90 на 0.95, если хочешь еще шире)
                int dialogWidth = (int) (displayMetrics.widthPixels * 0.90);

                // 4. Устанавливаем ширину окна
                WindowManager.LayoutParams params = window.getAttributes();
                params.width = dialogWidth;
                // Высота остается "по содержимому"
                params.height = WindowManager.LayoutParams.WRAP_CONTENT;
                window.setAttributes(params);
            }
            // ▲▲▲ КОНЕЦ НОВОГО БЛОКА ▲▲▲

        } else {
            // Пользователь уже видел диалог, просто открываем "барабан"
            showEmotionDialog();
        }
    }
    private void showEmotionDialog() {
        if (userId == null || getContext() == null) return;

        // ▼▼▼ ДОБАВЛЕНО РЕШЕНИЕ ▼▼▼
        // Вызываем статический метод предзагрузки из EmotionDialogFragment
        // Это загрузит иконки в кэш ДО того, как диалог появится.
        EmotionDialogFragment.preloadEmotionImages(requireContext());
        // ▲▲▲ КОНЕЦ РЕШЕНИЯ ▲▲▲

        // Показ диалога (остальная часть без изменений)
        EmotionDialogFragment.newInstance(userId)
                .show(getParentFragmentManager(), "emotion_dialog");
    }



    private void runWidgetHighlightAnimation() {
        if (widgetsViewPager == null) return;

        // 1. Плавно прокручиваем ViewPager виджетов ко 2-му элементу (индекс 1)
        widgetsViewPager.setCurrentItem(1, true);

        // 2. Запускаем анимацию с небольшой задержкой, чтобы прокрутка успела начаться
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!isAdded() || widgetsViewPager == null) return;

            // ▼▼▼ ИЗМЕНЕНИЕ: Рекурсивно отключаем обрезку ▼▼▼
            setClippingRecursively(widgetsViewPager, false);
            // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

            RecyclerView rv = (RecyclerView) widgetsViewPager.getChildAt(0);
            if (rv == null) return; // Проверка

            // 3. Находим View элемента (ViewHolder) по его позиции
            RecyclerView.ViewHolder vh = rv.findViewHolderForAdapterPosition(1);
            if (vh != null) {
                // 4. Запускаем анимацию (копия из ProfileFragment)
                applyHighlight(vh.itemView);
            } else {
                // Если ViewHolder еще не создан (маловероятно),
                // попробуем снова через мгновение
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (!isAdded() || widgetsViewPager == null) return;
                    RecyclerView rvRetry = (RecyclerView) widgetsViewPager.getChildAt(0);
                    if (rvRetry == null) return;
                    RecyclerView.ViewHolder vhRetry = rvRetry.findViewHolderForAdapterPosition(1);
                    if (vhRetry != null) {
                        applyHighlight(vhRetry.itemView);
                    }
                }, 300); // Доп. задержка
            }
        }, 300); // 300мс на начало скролла
    }    private void applyHighlight(View targetView) {
        if (getContext() == null || !isAdded()) {
            return;
        }
        // Запускаем цикл анимации 3 раза (около 3 секунд)
        runHighlightAnimation(targetView, 3);
    }


    private void setClippingRecursively(View view, boolean clip) {
        if (view == null) {
            return;
        }

        // 1. Применяем к самому ViewPager2 и его внутреннему RecyclerView
        if (view instanceof ViewPager2) {
            ((ViewPager2) view).setClipToPadding(clip);
            ((ViewPager2) view).setClipChildren(clip);

            View rv = ((ViewPager2) view).getChildAt(0);
            if (rv instanceof RecyclerView) {
                ((RecyclerView) rv).setClipToPadding(clip);
                ((RecyclerView) rv).setClipChildren(clip);
            }
        }

        // 2. Идем вверх по иерархии
        View current = view;
        while (current.getParent() != null && current.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) current.getParent();
            parent.setClipChildren(clip);
            parent.setClipToPadding(clip);

            // 3. Останавливаемся, когда дойдем до корневого View фрагмента (R.id.fragment_container или похожего)
            if (current == getView()) {
                break;
            }
            current = parent;
        }
    }
    // ▼▼▼ ИЗМЕНЕННЫЙ МЕТОД (Теперь использует setClippingRecursively для очистки) ▼▼▼
// ▼▼▼ ИЗМЕНЕННЫЙ МЕТОД (Теперь использует setClippingRecursively для очистки) ▼▼▼
    private void runHighlightAnimation(View targetView, int repetitionsLeft) {
        if (getContext() == null || !isAdded() || targetView == null) {
            return;
        }

        // Выходим из рекурсии и очищаем
        if (repetitionsLeft <= 0) {
            targetView.clearAnimation();
            targetView.setScaleX(1.0f);
            targetView.setScaleY(1.0f);
            targetView.setAlpha(1.0f);
            targetView.setForeground(null); // <-- Очищаем подсветку
            highlightDrawable.setAlpha(0);

            // ▼▼▼ ИЗМЕНЕНИЕ: Эту строку нужно УДАЛИТЬ! ▼▼▼
            // Она ломает прокрутку, включая обрезку обратно.
            // setClippingRecursively(widgetsViewPager, true);
            // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
            return;
        }

        // --- Устанавливаем Drawable для подсветки ---
        targetView.setForeground(highlightDrawable);
        highlightDrawable.setAlpha(0); // Начинаем с прозрачного

        targetView.clearAnimation();
        targetView.setScaleX(1.0f);
        targetView.setScaleY(1.0f);
        targetView.setAlpha(1.0f);

        // --- ЭТАП 1: "Вдох" ---
        targetView.animate()
                .alpha(0.4f)
                .scaleX(0.98f)
                .scaleY(0.98f)
                .setDuration(150)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        super.onAnimationEnd(animation);
                        if (!isAdded() || targetView == null) return;

                        // --- ЭТАП 2: "Рывок" (Масштаб + Подсветка) ---

                        // ▼▼▼ Аниматор для белой подсветки (0 -> 150 -> 0) ▼▼▼
                        ValueAnimator highlightAnimator = ValueAnimator.ofInt(0, 150, 0);
                        highlightAnimator.addUpdateListener(anim -> {
                            if (targetView.getForeground() != null) { // Проверка, что Drawable еще на месте
                                highlightDrawable.setAlpha((Integer) anim.getAnimatedValue());
                            }
                        });
                        highlightAnimator.setDuration(450); // (250 + 200)
                        highlightAnimator.start();
                        // ▲▲▲ КОНЕЦ АНИМАТОРА ПОДСВЕТКИ ▲▲▲

                        targetView.animate()
                                .alpha(1.0f)
                                .scaleX(1.04f) // Чуть больше нормы (выходит за рамки)
                                .scaleY(1.04f)
                                .setDuration(250)
                                .setInterpolator(new android.view.animation.OvershootInterpolator(2.0f))
                                .setListener(new AnimatorListenerAdapter() {
                                    @Override
                                    public void onAnimationEnd(Animator animation) {
                                        super.onAnimationEnd(animation);
                                        if (!isAdded() || targetView == null) return;

                                        // --- ЭТАП 3: "Возврат" ---
                                        targetView.animate()
                                                .scaleX(1.0f)
                                                .scaleY(1.0f)
                                                .setDuration(200)
                                                .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                                                .setListener(new AnimatorListenerAdapter() {
                                                    @Override
                                                    public void onAnimationEnd(Animator animation) {
                                                        super.onAnimationEnd(animation);
                                                        // --- ЭТАП 4: ПОВТОР ---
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
    }private void setupCalendarLogic() {
        // 1. Настройка ViewPager'а МЕСЯЦЕВ
        calendarMonthAdapter = new CalendarMonthPagerAdapter(this);
        calendarGridViewPager.setAdapter(calendarMonthAdapter);
        calendarGridViewPager.setCurrentItem(CalendarMonthPagerAdapter.START_POSITION, false);

        // Оптимизация свайпа
        calendarGridViewPager.setOffscreenPageLimit(2);

        // Исправление "кражи" скролла (У ТЕБЯ ЭТО УЖЕ ЕСТЬ ДЛЯ БОЛЬШОГО КАЛЕНДАРЯ)
        RecyclerView calendarRecyclerView = (RecyclerView) calendarGridViewPager.getChildAt(0);
        calendarRecyclerView.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
                boolean canScrollHorizontally = rv.canScrollHorizontally(1) || rv.canScrollHorizontally(-1);
                int action = e.getAction();
                switch (action) {
                    case MotionEvent.ACTION_DOWN:
                        if (canScrollHorizontally) {
                            rv.getParent().requestDisallowInterceptTouchEvent(true);
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        rv.getParent().requestDisallowInterceptTouchEvent(false);
                        break;
                }
                return false;
            }

            @Override
            public void onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {}

            @Override
            public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {}
        });


        calendarGridViewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                // ИСПРАВЛЕН СИНТАКСИС
                super.onPageSelected(position);
                Calendar newDate = Calendar.getInstance();
                newDate.add(Calendar.MONTH, position - CalendarMonthPagerAdapter.START_POSITION);

                currentDisplayedDate.set(Calendar.YEAR, newDate.get(Calendar.YEAR));
                currentDisplayedDate.set(Calendar.MONTH, newDate.get(Calendar.MONTH));

                updateHeaderText();
            }
        });

        // 2. Настройка ViewPager'а ГОДОВ
        yearPagerAdapter = new YearPagerAdapter(getContext(), this);
        miniMonthsViewPager.setAdapter(yearPagerAdapter);

        // (Код оптимизации высоты НЕ здесь, он вызывается при клике)


        // ▼▼▼ НАЧАЛО: ОБЯЗАТЕЛЬНЫЙ ФИКС СКРОЛЛА ▼▼▼
        // Добавляем тот же обработчик, что и у большого календаря,
        // чтобы родитель не "крал" свайп у ViewPager2
        RecyclerView miniCalendarRecyclerView = (RecyclerView) miniMonthsViewPager.getChildAt(0);
        miniCalendarRecyclerView.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
                // Проверяем, может ли ViewPager скроллиться (т.е. есть ли куда)
                boolean canScrollHorizontally = rv.canScrollHorizontally(1) || rv.canScrollHorizontally(-1);
                int action = e.getAction();
                switch (action) {
                    case MotionEvent.ACTION_DOWN:
                        // При нажатии "захватываем" фокус
                        if (canScrollHorizontally) {
                            rv.getParent().requestDisallowInterceptTouchEvent(true);
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        // При отпускании - отпускаем
                        rv.getParent().requestDisallowInterceptTouchEvent(false);
                        break;
                }
                return false;
            }

            @Override
            public void onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {}

            @Override
            public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {}
        });
        // ▲▲▲ КОНЕЦ: ОБЯЗАТЕЛЬНЫЙ ФИКС СКРОЛЛА ▲▲▲


        int currentYearPosition = currentDisplayedDate.get(Calendar.YEAR) - YearPagerAdapter.START_YEAR;
        miniMonthsViewPager.setCurrentItem(currentYearPosition, false);

        miniMonthsViewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                int selectedYear = YearPagerAdapter.START_YEAR + position;
                currentDisplayedDate.set(Calendar.YEAR, selectedYear);
                updateHeaderText();
            }
        });


        // 3. Логика переключения (Switcher)
        yearViewTrigger.setOnClickListener(v -> {
            v.startAnimation(buttonClickAnimation);
            int yearPos = currentDisplayedDate.get(Calendar.YEAR) - YearPagerAdapter.START_YEAR;
            miniMonthsViewPager.setCurrentItem(yearPos, false);
            calendarCard.setVisibility(View.GONE);
            calendarCardMini.setVisibility(View.VISIBLE);

            // Вызываем расчет высоты (этот метод ты добавил отдельно)
            calculateAndSetMiniCalendarHeight();

            updateHeaderText();
        });

        yearViewTriggerMini.setOnClickListener(v -> {
            v.startAnimation(buttonClickAnimation);
            calendarCard.setVisibility(View.VISIBLE);
            calendarCardMini.setVisibility(View.GONE);
            updateHeaderText();
        });

        // 4. Кнопки навигации (закомментированы, как ты просил)
        /*
        prevYearButtonMini.setOnClickListener(v -> {
            v.startAnimation(buttonClickAnimation);
            miniMonthsViewPager.setCurrentItem(miniMonthsViewPager.getCurrentItem() - 1, true);
        });

        nextYearButtonMini.setOnClickListener(v -> {
            v.startAnimation(buttonClickAnimation);
            miniMonthsViewPager.setCurrentItem(miniMonthsViewPager.getCurrentItem() + 1, true);
        });
        */

        // 5. Кнопка "Сегодня" (исправленная логика)
        todayButton.setOnClickListener(v -> {
            v.startAnimation(buttonClickAnimation);
            Calendar today = Calendar.getInstance();
            int targetPosition = CalendarMonthPagerAdapter.START_POSITION;
            calendarGridViewPager.setCurrentItem(targetPosition, false);
            onDateChanged(today);
        });

        updateHeaderText();
    }    private void calculateAndSetMiniCalendarHeight() {
        // Запускаем в post(), чтобы убедиться, что ViewPager2 получил размеры
        miniMonthsViewPager.post(() -> {
            if (getContext() == null || miniMonthsViewPager == null || miniMonthsViewPager.getWidth() == 0) {
                // Если ширина 0 (еще не отрисовалось), ничего не делаем
                return;
            }

            // 1. Инфлейтим один элемент месяца для измерения
            View monthItem = LayoutInflater.from(getContext())
                    .inflate(R.layout.mini_month_item, miniMonthsViewPager, false);

            // 2. Рассчитываем ширину одной ячейки (в гриде 3 колонки)
            int yearPageHorizontalPadding = (int) (16 * density); // 8dp + 8dp
            int availableWidth = miniMonthsViewPager.getWidth() - yearPageHorizontalPadding;
            int cellWidth = availableWidth / 3;

            // 3. Измеряем высоту ячейки, зная ее точную ширину
            int widthSpec = View.MeasureSpec.makeMeasureSpec(cellWidth, View.MeasureSpec.EXACTLY);
            int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
            monthItem.measure(widthSpec, heightSpec);

            // 4. Получаем измеренную высоту (она включает padding="4dp" из mini_month_item.xml)
            int monthItemHeight = monthItem.getMeasuredHeight();

            // 5. Считаем общую высоту:
            // (Высота 4-х рядов) + (Верхний и нижний отступ year_page_item.xml (8dp * 2))
            int yearPageVerticalPadding = (int) (16 * density); // 8dp + 8dp
            int totalHeight = (monthItemHeight * 4) + yearPageVerticalPadding;

            // 6. Применяем точную высоту к ViewPager2
            ViewGroup.LayoutParams params = miniMonthsViewPager.getLayoutParams();

            // Применяем, только если высота еще не установлена или изменилась
            if (params.height != totalHeight) {
                params.height = totalHeight;
                miniMonthsViewPager.setLayoutParams(params);
            }
        });
    }

    private void updateHeaderText() {
        SimpleDateFormat monthFormat = new SimpleDateFormat("LLLL", new Locale("ru"));
        String monthName = monthFormat.format(currentDisplayedDate.getTime());
        monthName = monthName.substring(0, 1).toUpperCase() + monthName.substring(1);
        String yearName = String.valueOf(currentDisplayedDate.get(Calendar.YEAR));

        monthTextHeader.setText(monthName);
        yearTextHeader.setText(yearName);
        monthTextHeaderMini.setText(monthName);
        yearTextHeaderMini.setText(yearName);

        if (getContext() == null) return;

        Calendar today = Calendar.getInstance();

        // Логика для обычного календаря (Месяц + Год)
        boolean isCurrentMonthAndYear = currentDisplayedDate.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                currentDisplayedDate.get(Calendar.MONTH) == today.get(Calendar.MONTH);

        // ▼▼▼ НОВАЯ ЛОГИКА: Только Год (для большого календаря) ▼▼▼
        boolean isCurrentYear = currentDisplayedDate.get(Calendar.YEAR) == today.get(Calendar.YEAR);
        // ▲▲▲

        int activeColor = ContextCompat.getColor(getContext(), R.color.tab_color_events);
        int inactiveColor = Color.WHITE;

        // --- Обновляем обычный календарь (по месяцу) ---
        yearViewTrigger.setBackgroundResource(isCurrentMonthAndYear ? R.drawable.current_item_background : android.R.color.transparent);
        yearTextHeader.setTextColor(isCurrentMonthAndYear ? activeColor : inactiveColor);
        monthTextHeader.setTextColor(isCurrentMonthAndYear ? activeColor : inactiveColor);
        yearHeaderIcon.setColorFilter(isCurrentMonthAndYear ? activeColor : inactiveColor, PorterDuff.Mode.SRC_IN);

        // --- Обновляем большой календарь (по году) ---
        yearViewTriggerMini.setBackgroundResource(isCurrentYear ? R.drawable.current_item_background : android.R.color.transparent);
        yearTextHeaderMini.setTextColor(isCurrentYear ? activeColor : inactiveColor);
        monthTextHeaderMini.setTextColor(isCurrentYear ? activeColor : inactiveColor);

        // ▼▼▼ ИСПРАВЛЕНИЕ: Красим иконку в зависимости от года ▼▼▼
        yearHeaderIconMini.setColorFilter(isCurrentYear ? activeColor : inactiveColor, PorterDuff.Mode.SRC_IN);
        // ▲▲▲
    }
    @Override
    public void onMiniMonthClick(int month) {
        currentDisplayedDate.set(Calendar.MONTH, month);

        calendarCard.setVisibility(View.VISIBLE);
        calendarCardMini.setVisibility(View.GONE);

        Calendar today = Calendar.getInstance();
        int monthDiff = (currentDisplayedDate.get(Calendar.YEAR) - today.get(Calendar.YEAR)) * 12 + (currentDisplayedDate.get(Calendar.MONTH) - today.get(Calendar.MONTH));

        calendarGridViewPager.setCurrentItem(CalendarMonthPagerAdapter.START_POSITION + monthDiff, true);

        updateHeaderText();
        loadEventsForDate(getFormattedDate(currentDisplayedDate));

        sharedViewModel.setSelectedDate(currentDisplayedDate);
    }

    @Override
    public void onDateChanged(Calendar newDate) {
        currentDisplayedDate = (Calendar) newDate.clone();
        sharedViewModel.setSelectedDate(currentDisplayedDate);
        updateHeaderText();
        loadEventsForDate(getFormattedDate(currentDisplayedDate));
    }

    @Override
    public Calendar getCurrentSelectedDate() {
        return currentDisplayedDate;
    }

// (в EventFragment.java)

    private void setupAdapters() {
        personalEventAdapter = new EventAdapter(this, false);
        groupEventAdapter = new EventAdapter(this, true);

        // ▼▼▼ ИЗМЕНЕНИЕ: Передаем 'this' (EventFragment) как OnTaskInteractionListener ▼▼▼
        taskAdapter = new TaskAdapter(this);
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
    }
    @Override
    public void onEventDeleted() {
        updateCombinedEventDates();
        // Listener сам обновит список, когда событие исчезнет
    }

    @Override
    public void onEventUpdated() {
        updateCombinedEventDates();
        // Listener сам обновит список, когда увидит изменения
    }

    @Override
    public void showEditEventDialog(Event event) {
        EditEventDialogFragment dialog = EditEventDialogFragment.newInstance(event);
        // Устанавливаем TargetFragment для callback
        dialog.setTargetFragment(this, 0);
        dialog.show(getParentFragmentManager(), "edit_event_dialog");
    }

    @Override
    public void onAddPhotoClicked(Event event) {
        if (event.getImageUrls() != null && event.getImageUrls().size() >= 5) {
            Toast.makeText(getContext(), "Можно добавить не более 5 фотографий", Toast.LENGTH_SHORT).show();
            return;
        }
        this.selectedEventId = event.getId();
        showImageSourceDialog();
    }

    @Override
    public void onPhotoClicked(String imageUrl) {
        FullScreenImageFragment.newInstance(imageUrl)
                .show(getChildFragmentManager(), "full_screen_image");
    }

    public void setSelectedEventId(String eventId) {
        this.selectedEventId = eventId;
    }

    private void showImageSourceDialog() {
        ImageSourceBottomSheetFragment bottomSheet = new ImageSourceBottomSheetFragment();
        bottomSheet.show(getChildFragmentManager(), "image_source_dialog");
    }

    @Override
    public void onCameraSelected() {
        // ▼▼▼ ИЗМЕНЕНИЕ: Вызываем метод проверки/запроса ▼▼▼
        requestCameraPermission();
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
    }

    private void requestCameraPermission() {
        // Проверяем, есть ли уже разрешение
        if (ContextCompat.checkSelfPermission(
                requireContext(),
                android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            // Разрешение уже есть, запускаем камеру
            dispatchTakePictureIntent();
        } else {
            // Разрешения нет, запрашиваем его.
            // Результат будет обработан в 'requestPermissionLauncher',
            // который мы зарегистрировали в onCreate()
            requestPermissionLauncher.launch(android.Manifest.permission.CAMERA);
        }
    }

    @Override
    public void onGallerySelected() {
        Intent pickPhoto = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        pickImageLauncher.launch(pickPhoto);
    }

    private void dispatchTakePictureIntent() {
        try {
            tempImageUri = createImageFileUri();
            takePictureLauncher.launch(tempImageUri);
        } catch (IOException ex) {
            Toast.makeText(getContext(), "Ошибка создания файла для фото", Toast.LENGTH_SHORT).show();
        }
    }

// В классе: EventFragment.java

    private Uri createImageFileUri() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new java.util.Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getActivity().getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(
                imageFileName,
                ".jpg",
                storageDir
        );

        // --- ИЗМЕНЕНИЕ ЗДЕСЬ ---
        // Мы динамически получаем authority из Context, а не хардкодим
        String authority = requireContext().getPackageName() + ".provider";
        Log.d(TAG, "createImageFileUri: Using authority: " + authority);
        // --- КОНЕЦ ИЗМЕНЕНИЯ ---

        return FileProvider.getUriForFile(requireContext(),
                authority, // Используем динамическую authority
                image);
    }


// Вставьте этот обновленный метод в EventFragment.java вместо старого

// (Внутри EventFragment.java)

    private void uploadImageToStorage(String eventId, Uri imageUri) {
        if (eventId == null || imageUri == null) {
            Toast.makeText(getContext(), "Ошибка: данные не найдены", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        final String activeUserId = currentUser.getUid();

        // --- ШАГ 1: МГНОВЕННОЕ ОТОБРАЖЕНИЕ (Оптимистичный UI) ---
        // Мы показываем фото с телефона еще ДО того, как оно улетит на сервер.
        updateLocalAdapterWithImage(eventId, imageUri.toString());
        showNotification("Загрузка фото...");

        // --- ШАГ 2: СЖАТИЕ И ЗАГРУЗКА В ФОНЕ ---
        executor.execute(() -> {
            try {
                if (getContext() == null) return;

                // Сжимаем (ваша утилита ImageUtils работает отлично)
                byte[] compressedData = com.example.calendarfamely.util.ImageUtils.getCompressedImageBytes(getContext(), imageUri);

                mainHandler.post(() -> {
                    if (!isAdded()) return;

                    String imageBase64 = "data:image/jpeg;base64," + android.util.Base64.encodeToString(compressedData, android.util.Base64.NO_WRAP);

                    // --- ШАГ 3: СОХРАНЕНИЕ В БАЗУ (Приватность) ---
                    savePrivatePhotoLink(eventId, imageBase64, activeUserId);

                    // --- ШАГ 4: ПОДМЕНА ЛОКАЛЬНОЙ ССЫЛКИ ---
                    swapLocalUriToRemoteUrl(eventId, imageUri.toString(), imageBase64);
                });

            } catch (IOException e) {
                mainHandler.post(() -> showNotification("Ошибка обработки файла"));
            }
        });
    }
    // Новый метод: Сохраняет ссылку в под-коллекцию
    private void savePrivatePhotoLink(String eventId, String imageUrl, String userId) {
        Map<String, Object> photoData = new HashMap<>();
        photoData.put("url", imageUrl);
        photoData.put("userId", userId);
        photoData.put("timestamp", FieldValue.serverTimestamp());

        db.collection("event_family").document(eventId)
                .collection("private_photos")
                .add(photoData)
                .addOnSuccessListener(doc -> showNotification("Фото сохранено в облаке!"))
                .addOnFailureListener(e -> Log.e(TAG, "Save failed", e));
    }

    // Метод для плавного обновления счетчика на табе
    private void updateTabCounter(int tabIndex, int count) {
        if (tabLayoutEvents == null) return;

        TabLayout.Tab tab = tabLayoutEvents.getTabAt(tabIndex);
        if (tab == null || tab.getCustomView() == null) return;

        TextView counterView = tab.getCustomView().findViewById(R.id.tab_counter);
        if (counterView == null) return;

        if (count > 0) {
            counterView.setText(String.valueOf(count));

            // Если был скрыт - показываем с анимацией
            if (counterView.getVisibility() != View.VISIBLE) {
                counterView.setAlpha(0f);
                counterView.setScaleX(0.5f);
                counterView.setScaleY(0.5f);
                counterView.setVisibility(View.VISIBLE);

                counterView.animate()
                        .alpha(1f)
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(300)
                        .setInterpolator(new OvershootInterpolator())
                        .start();
            }
        } else {
            // Если нужно скрыть
            if (counterView.getVisibility() == View.VISIBLE) {
                counterView.animate()
                        .alpha(0f)
                        .scaleX(0.5f)
                        .scaleY(0.5f)
                        .setDuration(200)
                        .withEndAction(() -> counterView.setVisibility(View.GONE))
                        .start();
            }
        }
    }


    private void swapLocalUriToRemoteUrl(String eventId, String localUri, String remoteUrl) {
        if (groupEvents == null) return;

        for (Event e : groupEvents) {
            if (e.getId().equals(eventId) && e.getImageUrls() != null) {
                int index = e.getImageUrls().indexOf(localUri);
                if (index != -1) {
                    e.getImageUrls().set(index, remoteUrl);
                    // notifyDataSetChanged не вызываем, так как картинка визуально та же самая
                }
                break;
            }
        }
    }

    private void removeLocalImageFromAdapter(String eventId, String localUri) {
        if (groupEvents == null || groupEventAdapter == null) return;

        for (int i = 0; i < groupEvents.size(); i++) {
            Event e = groupEvents.get(i);
            if (e.getId().equals(eventId) && e.getImageUrls() != null) {
                if (e.getImageUrls().remove(localUri)) {
                    groupEventAdapter.notifyItemChanged(i);
                }
                break;
            }
        }
    }

    // Новый метод: Обновляет адаптер вручную
    private void updateLocalAdapterWithImage(String eventId, String imageUriString) {
        if (groupEvents == null || groupEventAdapter == null) return;

        for (int i = 0; i < groupEvents.size(); i++) {
            Event e = groupEvents.get(i);
            if (e.getId().equals(eventId)) {
                if (e.getImageUrls() == null) e.setImageUrls(new ArrayList<>());

                // Добавляем в НАЧАЛО списка (индекс 0)
                e.getImageUrls().add(0, imageUriString);

                // Обновляем конкретную карточку
                groupEventAdapter.notifyItemChanged(i);
                break;
            }
        }
    }

    private void updateImageUrlsInFirestore(String eventId, String newImageUrl) {
        if (eventId == null) {
            Toast.makeText(getContext(), "Ошибка: ID события не определён", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("event_family").document(eventId)
                .update("imageUrls", FieldValue.arrayUnion(newImageUrl))
                .addOnSuccessListener(aVoid -> {
                    showNotification("Изображение успешно добавлено!");
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Ошибка добавления изображения: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }


    private void setupViewPager() {
        EventsPagerAdapter pagerAdapter = new EventsPagerAdapter(getChildFragmentManager(), getLifecycle());
        viewPagerEvents.setAdapter(pagerAdapter);

        // ▼▼▼ ВОТ РЕШЕНИЕ! ▼▼▼
        // Заставляем ViewPager2 загрузить все 3 вкладки сразу.
        // (2 = 3 вкладки - 1).
        viewPagerEvents.setOffscreenPageLimit(2);
        // ▲▲▲ КОНЕЦ РЕШЕНИЯ ▲▲▲
    }

    private void setupTabs() {
        int[] tabColors = {0xFF4C78D9, 0xFF2A428C, 0xFF16234D};

        new TabLayoutMediator(tabLayoutEvents, viewPagerEvents, (tab, position) -> {
            View customTab = LayoutInflater.from(getContext()).inflate(R.layout.layout_custom_tab, tabLayoutEvents, false);
            TextView tabText = customTab.findViewById(R.id.tab_text);

            if (tabText != null) {
                tabText.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));
                tabText.setTextColor(Color.WHITE);
                tabText.setGravity(Gravity.CENTER);
                tabText.setSingleLine(true);
                tabText.setMaxLines(1);

                TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                        tabText, 8, 14, 1, TypedValue.COMPLEX_UNIT_SP
                );

                switch (position) {
                    case 0: tabText.setText("События"); break;
                    case 1: tabText.setText("Задания"); break;
                    case 2: tabText.setText("Группа"); break;
                }
            }
            tab.setCustomView(customTab);
        }).attach();

        // Раскраска табов
        for (int i = 0; i < tabLayoutEvents.getTabCount(); i++) {
            TabLayout.Tab tab = tabLayoutEvents.getTabAt(i);
            if (tab != null && tab.getCustomView() != null) {
                if(getContext() != null) {
                    GradientDrawable tabBackground = (GradientDrawable) ContextCompat.getDrawable(getContext(), R.drawable.tab_background).mutate();
                    tabBackground.setColor(tabColors[i]);
                    tab.getCustomView().setBackground(tabBackground);
                }
            }
        }

        viewPagerEvents.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                tabLayoutEvents.selectTab(tabLayoutEvents.getTabAt(position));
            }
        });

        // ▼▼▼ ГЛАВНОЕ ИСПРАВЛЕНИЕ ОБРЕЗКИ ▼▼▼
        // Запускаем через post(), чтобы вся иерархия успела построиться
        tabLayoutEvents.post(() -> {
            if (!isAdded() || tabLayoutEvents == null) return;

            // 1. Отключаем у самого TabLayout
            tabLayoutEvents.setClipChildren(false);
            tabLayoutEvents.setClipToPadding(false);

            // 2. Ищем SlidingTabStrip (единственный ребенок TabLayout)
            if (tabLayoutEvents.getChildCount() > 0) {
                View tabStrip = tabLayoutEvents.getChildAt(0);
                if (tabStrip instanceof ViewGroup) {
                    ViewGroup groupStrip = (ViewGroup) tabStrip;
                    groupStrip.setClipChildren(false);
                    groupStrip.setClipToPadding(false);

                    // 3. Ищем каждый TabView (дети SlidingTabStrip) и отключаем обрезку у НИХ
                    // Именно TabView чаще всего обрезает контент
                    for (int i = 0; i < groupStrip.getChildCount(); i++) {
                        View tabView = groupStrip.getChildAt(i);
                        if (tabView instanceof ViewGroup) {
                            ((ViewGroup) tabView).setClipChildren(false);
                            ((ViewGroup) tabView).setClipToPadding(false);
                        }
                    }
                }
            }
        });
    }public void loadEventsForDate(String date) {
        if (date == null || userId == null) return;
        if (personalEventsListener != null) personalEventsListener.remove();
        if (groupEventsListener != null) {
            groupEventsListener.remove();
            groupEventsListener = null;
        }

        personalEventsListener = db.collection("event_family")
                .whereEqualTo("date", date)
                .whereEqualTo("userId", userId)
                .whereEqualTo("groupId", null)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null || !isAdded()) return;
                    personalEvents.clear();
                    tasks.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Event event = doc.toObject(Event.class);
                        event.setId(doc.getId());
                        if ("task".equals(event.getType())) {
                            tasks.add(event);
                        } else {
                            personalEvents.add(event);
                        }
                    }

                    // --- ИЗМЕНЕНИЕ: Предзагрузка фото для личных событий ---
                    preloadEventImages(personalEvents);
                    personalEventAdapter.updateEvents(personalEvents);

                    // --- ИЗМЕНЕНИЕ: Предзагрузка фото для задач ---
                    preloadEventImages(tasks);
                    taskAdapter.updateTasks(tasks);

                    // ▼▼▼ ОБНОВЛЕНИЕ СЧЕТЧИКОВ ▼▼▼
                    updateTabCounter(0, personalEvents.size()); // Таб 0 - События
                    updateTabCounter(1, tasks.size());          // Таб 1 - Задания
                    // ▲▲▲
                });

        db.collection("users_family").document(userId).get().addOnSuccessListener(userDoc -> {
            if (!userDoc.exists() || !isAdded()) return;

            List<String> userGroupIds = (List<String>) userDoc.get("groupIds");

            if (userGroupIds == null || userGroupIds.isEmpty()) {
                if (groupEventAdapter != null) {
                    groupEventAdapter.updateEvents(new ArrayList<>());
                }
                updateTabCounter(2, 0); // Обнуляем счетчик группы
                return;
            }

            Task<QuerySnapshot> forAllTask = db.collection("event_family")
                    .whereIn("groupId", userGroupIds)
                    .whereEqualTo("date", date)
                    .whereEqualTo("forAll", true)
                    .get();

            Task<QuerySnapshot> forIndividualTask = db.collection("event_family")
                    .whereIn("groupId", userGroupIds)
                    .whereEqualTo("date", date)
                    .whereArrayContains("participants", userId)
                    .get();

            Tasks.whenAllSuccess(forAllTask, forIndividualTask).addOnSuccessListener(results -> {
                if (!isAdded()) return;

                Map<String, Event> combinedEvents = new HashMap<>();
                for (Object snapshot : results) {
                    for (QueryDocumentSnapshot doc : (QuerySnapshot) snapshot) {
                        Event event = doc.toObject(Event.class);
                        event.setId(doc.getId());
                        combinedEvents.put(doc.getId(), event);
                    }
                }

                List<Event> finalGroupEvents = new ArrayList<>(combinedEvents.values());
                enrichGroupEvents(finalGroupEvents);
            }).addOnFailureListener(ex -> {
                if (isAdded()) {
                    Log.e(TAG, "Error fetching group events", ex);
                }
            });
        });
    }// (Внутри EventFragment.java)

    private void enrichGroupEvents(List<Event> events) {
        if (events.isEmpty()) {
            if (groupEventAdapter != null) groupEventAdapter.updateEvents(new ArrayList<>());
            updateTabCounter(2, 0); // Скрываем счетчик, если пусто
            return;
        }

        // 1. Задачи для получения названий групп (как было)
        List<Task<DocumentSnapshot>> groupTasks = new ArrayList<>();
        for(Event event : events) {
            if (event.getGroupId() != null) {
                groupTasks.add(db.collection("groups").document(event.getGroupId()).get());
            }
        }

        // 2. Задачи для получения ПРИВАТНЫХ ФОТО
        List<Task<QuerySnapshot>> photoTasks = new ArrayList<>();
        String currentUserId = userId; // ID текущего юзера

        for (Event event : events) {
            photoTasks.add(
                    db.collection("event_family").document(event.getId())
                            .collection("private_photos")
                            .whereEqualTo("userId", currentUserId) // <-- ФИЛЬТР: Только мои фото
                            .get()
            );
        }

        Task<List<DocumentSnapshot>> allGroupsTask = Tasks.whenAllSuccess(groupTasks);
        Task<List<QuerySnapshot>> allPhotosTask = Tasks.whenAllSuccess(photoTasks);

        Tasks.whenAllComplete(allGroupsTask, allPhotosTask).addOnSuccessListener(voidResult -> {
            if (!isAdded()) return;

            // Обработка групп
            if (allGroupsTask.isSuccessful()) {
                List<DocumentSnapshot> groupDocs = allGroupsTask.getResult();
                int gIndex = 0;
                for (Event event : events) {
                    if (event.getGroupId() != null && gIndex < groupDocs.size()) {
                        DocumentSnapshot gDoc = groupDocs.get(gIndex++);
                        if (gDoc.exists()) {
                            event.setGroupName(gDoc.getString("groupName"));
                            Long color = gDoc.getLong("color");
                            event.setGroupColor(color != null ? color.intValue() : Color.WHITE);
                        }
                    }
                }
            }

            // Обработка фото
            if (allPhotosTask.isSuccessful()) {
                List<QuerySnapshot> photoSnaps = allPhotosTask.getResult();
                for (int i = 0; i < events.size(); i++) {
                    Event event = events.get(i);
                    QuerySnapshot snap = photoSnaps.get(i);

                    List<String> myUrls = new ArrayList<>();

                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            myUrls.add(doc.getString("url"));
                        }
                    }
                    // Важно: мы ПОДМЕНЯЕМ список URL в объекте события только для отображения
                    event.setImageUrls(myUrls);
                }
            }

            // Сортировка
            Collections.sort(events, (e1, e2) -> {
                if (e1.getTime() == null) return 1;
                if (e2.getTime() == null) return -1;
                return e1.getTime().compareTo(e2.getTime());
            });

            if (groupEventAdapter != null) {
                preloadEventImages(events);
                groupEventAdapter.updateEvents(events);

                // ▼▼▼ ОБНОВЛЕНИЕ СЧЕТЧИКА ГРУППЫ ▼▼▼
                updateTabCounter(2, events.size());
                // ▲▲▲
            }
        });
    }

    private void setupViewListeners() {
        btnAddEvent.setOnClickListener(v -> {
            v.startAnimation(buttonClickAnimation);
            Intent intent = new Intent(getActivity(), AddEventActivity.class);
            intent.putExtra("SELECTED_DATE", getFormattedDate(currentDisplayedDate));
            addEventLauncher.launch(intent);
        });
    }

    private void setupMotivationalSwitcher() {
        motivationalViewSwitcher.setFactory(() -> {
            TextView textView = new TextView(getContext());
            textView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            textView.setGravity(Gravity.CENTER);
            textView.setTextColor(Color.WHITE);

            // Увеличиваем лимит строк, чтобы текст мог сперва перенестись
            textView.setMaxLines(4);

            textView.setTypeface(ResourcesCompat.getFont(getContext(), R.font.comfortaa_bold));

            // --- ИЗМЕНЕНИЕ ---
            // Вместо 'setAutoSizeTextTypeWithDefaults'
            // мы вручную настраиваем параметры автоподбора.
            // Это и есть адаптация под размер устройства/длину текста.
            TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                    textView,
                    10, // 1. Минимальный размер текста (10sp)
                    16, // 2. Максимальный ("изначальный") размер (16sp)
                    1,  // 3. Шаг уменьшения (1sp)
                    TypedValue.COMPLEX_UNIT_SP // 4. Единица измерения - SP
            );

            return textView;
        });
        motivationalViewSwitcher.setInAnimation(AnimationUtils.loadAnimation(getContext(), R.anim.slide_in_left));
        motivationalViewSwitcher.setOutAnimation(AnimationUtils.loadAnimation(getContext(), R.anim.slide_out_right));
        TextView firstTextView = (TextView) motivationalViewSwitcher.getNextView();
        firstTextView.setText(motivationalPhrases[phraseIndex]);
        motivationalViewSwitcher.showNext();
    }    private final Runnable phraseRunnable = new Runnable() {
        @Override
        public void run() {
            phraseIndex = (phraseIndex + 1) % motivationalPhrases.length;
            ((TextView) motivationalViewSwitcher.getNextView()).setText(motivationalPhrases[phraseIndex]);
            motivationalViewSwitcher.showNext();
            phraseHandler.postDelayed(this, 30000);
        }
    };

    @Override
    public void onResume() {
        super.onResume();
        // Возобновляем смену мотивирующих фраз
        phraseHandler.postDelayed(phraseRunnable, 30000);

        // Обновляем фото в виджете (вдруг пользователь только что добавил новое фото)
        loadWidgetPhotosFromHistory();
    }

    @Override
    public void onPause() {
        super.onPause();
        phraseHandler.removeCallbacks(phraseRunnable);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        phraseHandler.removeCallbacks(phraseRunnable);
        if (personalEventsListener != null) personalEventsListener.remove();
        if (groupEventsListener != null) groupEventsListener.remove();
    }

    // --- ИСПРАВЛЕНИЕ 1 (Асинхронный метод) ---
// --- ИСПРАВЛЕНИЕ 1 (Асинхронный метод) ---
// --- ИСПРАВЛЕНИЕ 1 (Асинхронный метод) ---
    public void updateCombinedEventDates() {
        if (getContext() == null || userId == null) return;

        Log.d(TAG, "updateCombinedEventDates: Starting update...");

        executor.execute(() -> {
            Log.d(TAG, "updateCombinedEventDates: Background thread started.");

            Context context = getContext();
            if (context == null) {
                Log.w(TAG, "updateCombinedEventDates: Context is null, aborting.");
                return;
            }

            // Карта для хранения финальных типов дат (БАЗА + ПЕРЕОПРЕДЕЛЕНИЯ)
            // K: "2025-01-01", V: "holiday"
            final Map<String, String> academicTypeMap = new HashMap<>();

            SharedPreferences prefs = context.getSharedPreferences("CalendarSettings", Context.MODE_PRIVATE);
            boolean academicEnabled = prefs.getBoolean("academic_enabled", false);

            if (academicEnabled) {
                Log.d(TAG, "updateCombinedEventDates: Parsing academic calendar...");
                // 1. Загружаем базовый JSON в карту
                Map<String, String> academicDates = CalendarParser.getDateTypesFromAsset(context, "academic_calendar_2025.json");
                academicTypeMap.putAll(academicDates);
                Log.d(TAG, "updateCombinedEventDates: Academic calendar parsed.");
            }

            mainHandler.post(() -> {
                if (!isAdded()) {
                    Log.w(TAG, "updateCombinedEventDates: Fragment not attached, aborting main thread part.");
                    return;
                }
                Log.d(TAG, "updateCombinedEventDates: Back on main thread. Applying overrides.");
                // 2. Передаем карту (с базой) и флаг для применения пользовательских настроек
                applyUserOverrides(academicTypeMap, academicEnabled);
            });
        });
    }

    // --- ИСПРАВЛЕНИЕ 2: (Метод для применения правок Firestore) ---
// (В EventFragment.java)

    // --- ИСПРАВЛЕНИЕ 2: (Метод для применения правок Firestore) ---
    private void applyUserOverrides(Map<String, String> academicTypeMap, boolean academicEnabled) {

        // Если учебный календарь выключен, нам не нужно загружать
        // ни пользовательские настройки, ни строить маркеры.
        // Мы просто сразу загружаем маркеры событий Firebase (точки).
        if (!academicEnabled) {
            Log.d(TAG, "applyUserOverrides: Academic calendar disabled. Loading event markers only.");
            // Передаем пустую карту, чтобы в нее добавились ТОЛЬКО маркеры событий
            // ▼▼▼ ИЗМЕНЕНИЕ: Передаем 'academicEnabled' (false) дальше ▼▼▼
            loadFirebaseEventMarkers(new HashMap<>(), false);
            return;
        }

        // Календарь включен, загружаем пользовательские правки
        Task<QuerySnapshot> acadOverridesTask = db.collection("users_family").document(userId).collection("academic_notes").get();

        acadOverridesTask.addOnCompleteListener(task -> {
            if (!isAdded()) return;

            if (task.isSuccessful() && task.getResult() != null) {
                Log.d(TAG, "applyUserOverrides: Applying user academic notes...");
                for (QueryDocumentSnapshot doc : task.getResult()) {
                    String date = doc.getId();
                    if (Boolean.TRUE.equals(doc.getBoolean("deleted"))) {
                        // 3. Пользователь удалил свою заметку,
                        // удаляем дату из итоговой карты (день станет "обычным")
                        academicTypeMap.remove(date);

                    } else {
                        // 4. Пользователь установил свой тип дня,
                        // перезаписываем базовое значение (если оно было)
                        academicTypeMap.put(date, doc.getString("type"));
                    }
                }
            } else {
                Log.w(TAG, "applyUserOverrides: Failed to load academic notes.", task.getException());
            }

            // 5. После применения всех правок, строим маркеры
            Log.d(TAG, "applyUserOverrides: Overrides applied. Building markers.");
            // ▼▼▼ ИЗМЕНЕНИЕ: Передаем 'academicEnabled' (true) дальше ▼▼▼
            buildCalendarMarkers(academicTypeMap, academicEnabled);
        });
    }
    // --- ИСПРАВЛЕНИЕ 3: (Метод для создания маркеров нужного цвета) ---
// --- ИСПРАВЛЕНИЕ 3: (Метод для создания маркеров нужного цвета) ---
// (В EventFragment.java)

    // --- ИСПРАВЛЕНИЕ 3: (Метод для создания маркеров нужного цвета) ---
    // ▼▼▼ ИЗМЕНЕНИЕ: Метод теперь принимает 'academicEnabled' ▼▼▼
    private void buildCalendarMarkers(Map<String, String> academicTypeMap, boolean academicEnabled) {
        // Карта, которую мы передадим в CustomCalendarView
        Map<String, Set<CustomCalendarView.CalendarMarker>> baseMarkerMap = new HashMap<>();

        // Цвет, который вы запросили
        int highlightColor;
        try {
            highlightColor = Color.parseColor("#34C924");
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "buildCalendarMarkers: Invalid color format #34C924", e);
            // Используем запасной цвет, если парсинг не удался
            highlightColor = Color.GREEN;
        }

        Log.d(TAG, "buildCalendarMarkers: Building markers for " + academicTypeMap.size() + " dates.");

        // 6. Строим карту маркеров, ИСПОЛЬЗУЯ НОВЫЙ ЦВЕТ
        for (Map.Entry<String, String> entry : academicTypeMap.entrySet()) {
            String date = entry.getKey();
            String type = entry.getValue();

            // ▼▼▼ ИЗМЕНЕННАЯ ЛОГИКА ▼▼▼
            // Проверяем, что тип существует и НЕ является "day_off"
            if (type != null && !type.equals("day_off")) {
                // Это "holiday", "vacation" или "work_day" (из пользовательских)
                // Создаем специальный маркер "date_color",
                // который CustomCalendarView должен будет отрисовать как цвет текста
                baseMarkerMap.computeIfAbsent(date, k -> new HashSet<>())
                        .add(new CustomCalendarView.CalendarMarker("date_color", highlightColor));
            }
            // ▲▲▲ КОНЕЦ ИЗМЕНЕННОЙ ЛОГИКИ ▲▲▲
        }

        Log.d(TAG, "buildCalendarMarkers: Date color markers built. Loading Firebase event markers.");
        // 7. Загружаем маркеры событий Firebase (точки),
        // которые добавятся к этой же карте
        // ▼▼▼ ИЗМЕНЕНИЕ: Передаем 'academicEnabled' дальше ▼▼▼
        loadFirebaseEventMarkers(baseMarkerMap, academicEnabled);
    }


// (В EventFragment.java)

    // ▼▼▼ ПОЛНОСТЬЮ ПЕРЕРАБОТАННЫЙ МЕТОД ▼▼▼
// --------------------------------------------------------------------------------------
    // Вставь этот метод в EventFragment.java ВМЕСТО старого loadFirebaseEventMarkers
    // --------------------------------------------------------------------------------------

// --------------------------------------------------------------------------------------
    // Вставь это в EventFragment.java (Замена метода loadFirebaseEventMarkers)
    // --------------------------------------------------------------------------------------

    private void loadFirebaseEventMarkers(Map<String, Set<CustomCalendarView.CalendarMarker>> finalMarkerMap, boolean academicEnabled) {
        // 1. Загрузка личных событий
        Task<QuerySnapshot> personalEventsTask = db.collection("event_family")
                .whereEqualTo("userId", userId)
                .whereEqualTo("groupId", null)
                .get();

        // 2. Загрузка групповых событий
        Task<QuerySnapshot> groupEventsTask = db.collection("users_family").document(userId).get().onSuccessTask(userDoc -> {
            List<String> groupIds = (List<String>) userDoc.get("groupIds");
            if (groupIds != null && !groupIds.isEmpty()) {
                return db.collection("event_family").whereIn("groupId", groupIds).get();
            } else {
                return Tasks.forResult(null);
            }
        });

        // 3. Обработка результатов
        Tasks.whenAllComplete(personalEventsTask, groupEventsTask).addOnCompleteListener(allTasks -> {
            if (!isAdded()) return;

            Map<String, List<Event>> eventsByDate = new HashMap<>();

            // Собираем личные
            if (personalEventsTask.isSuccessful() && personalEventsTask.getResult() != null) {
                for (QueryDocumentSnapshot doc : personalEventsTask.getResult()) {
                    Event event = doc.toObject(Event.class);
                    if (event.getDate() != null) {
                        eventsByDate.computeIfAbsent(event.getDate(), k -> new ArrayList<>()).add(event);
                    }
                }
            }

            // Собираем групповые
            if (groupEventsTask.isSuccessful() && groupEventsTask.getResult() != null) {
                for (QueryDocumentSnapshot doc : groupEventsTask.getResult()) {
                    Event event = doc.toObject(Event.class);
                    if (event.getDate() != null) {
                        eventsByDate.computeIfAbsent(event.getDate(), k -> new ArrayList<>()).add(event);
                    }
                }
            }

            // --- ГЛАВНАЯ ЛОГИКА ---
            for (Map.Entry<String, List<Event>> entry : eventsByDate.entrySet()) {
                String date = entry.getKey();
                List<Event> eventsOnDate = entry.getValue();
                if (eventsOnDate.isEmpty()) continue;

                Set<CustomCalendarView.CalendarMarker> markersForThisDay =
                        finalMarkerMap.computeIfAbsent(date, k -> new HashSet<>());

                Event firstPersonalEvent = null;
                Event firstGroupEvent = null;
                Event firstTask = null;

                // Ищем по одному представителю каждого типа
                for (Event event : eventsOnDate) {
                    if ("task".equals(event.getType())) {
                        if (firstTask == null) firstTask = event;
                    } else {
                        // Это событие
                        if (event.getGroupId() != null) {
                            if (firstGroupEvent == null) firstGroupEvent = event;
                        } else {
                            if (firstPersonalEvent == null) firstPersonalEvent = event;
                        }
                    }
                }

                // --- 1. ЛИЧНОЕ СОБЫТИЕ (Дает ФОН + Иконку) ---
                if (firstPersonalEvent != null) {
                    // !!! ТОЛЬКО ЗДЕСЬ ДОБАВЛЯЕМ ФОН ("firebase_event") !!!
                    markersForThisDay.add(new CustomCalendarView.CalendarMarker(
                            "firebase_event",
                            firstPersonalEvent.getEventColor()
                    ));

                    // Иконка
                    markersForThisDay.add(new CustomCalendarView.CalendarMarker(
                            "event_personal",
                            0,
                            firstPersonalEvent.getCategory()
                    ));
                }

                // --- 2. ГРУППОВОЕ СОБЫТИЕ (Только Иконка) ---
                if (firstGroupEvent != null) {
                    // Мы НЕ добавляем "firebase_event" здесь. Фон не нужен.

                    markersForThisDay.add(new CustomCalendarView.CalendarMarker(
                            "event_group",
                            0,
                            firstGroupEvent.getCategory()
                    ));
                }

                // --- 3. ЗАДАЧА (Только Иконка) ---
                if (firstTask != null) {
                    markersForThisDay.add(new CustomCalendarView.CalendarMarker(
                            "task",
                            firstTask.getEventColor(),
                            "ic_family_marker"
                    ));
                }
            }

            if (sharedViewModel != null) {
                sharedViewModel.setEventMarkers(finalMarkerMap);
                if (yearPagerAdapter != null) {
                    yearPagerAdapter.updateData(finalMarkerMap, academicEnabled);
                }
            }
        });
    }
    public void showNotification(String message) {
        if (getContext() == null) return;
        View notificationView = LayoutInflater.from(getContext()).inflate(R.layout.notification_box, null);
        TextView notificationText = notificationView.findViewById(R.id.notification_text);
        notificationText.setText(message);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        );
        int marginPx = (int) (8 * density);
        params.setMargins(marginPx, marginPx, marginPx, 0);
        notificationView.setLayoutParams(params);
        notificationOverlay.removeAllViews();
        notificationOverlay.addView(notificationView);
        notificationOverlay.setVisibility(View.VISIBLE);
        notificationOverlay.setAlpha(0f);
        notificationOverlay.animate()
                .alpha(1f)
                .setDuration(500)
                .setInterpolator(new OvershootInterpolator())
                .setListener(null);
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            notificationOverlay.animate()
                    .alpha(0f)
                    .setDuration(500)
                    .setListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator animation) {
                            notificationOverlay.setVisibility(View.GONE);
                        }
                    })
                    .start();
        }, 3000);
    }

    private static class EventsPagerAdapter extends FragmentStateAdapter {
        public EventsPagerAdapter(@NonNull FragmentManager fragmentManager, @NonNull Lifecycle lifecycle) {
            super(fragmentManager, lifecycle);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:
                    return new EventsTabFragment();
                case 1:
                    return new TasksTabFragment();
                case 2:
                    return new GroupTabFragment();
                default:
                    throw new IllegalArgumentException("Invalid position");
            }
        }

        @Override
        public int getItemCount() {
            return 3;
        }
    }

    public EventAdapter getPersonalEventAdapter() {
        return personalEventAdapter;
    }

    public EventAdapter getGroupEventAdapter() {
        return groupEventAdapter;
    }

    public TaskAdapter getTaskAdapter() {
        return taskAdapter;
    }

// В EventFragment.java

    // --- ИСПРАВЛЕННЫЙ МЕТОД: Убрано обновление виджета, оставлено только кэширование ---
    private void preloadEventImages(List<Event> events) {
        if (getContext() == null || events == null) return;

        // Мы просто "прогреваем" кэш Glide для картинок выбранного дня,
        // чтобы когда пользователь нажал на событие, фото открылось мгновенно.
        for (Event event : events) {
            List<String> urls = event.getImageUrls();
            if (urls != null && !urls.isEmpty()) {
                for (String url : urls) {
                    com.bumptech.glide.Glide.with(requireContext())
                            .load(url)
                            .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                            .preload();
                }
            }
        }

        // ВАЖНО: Мы УБРАЛИ блок кода, который обновлял widgetAdapter.
        // Теперь клик по дате не затирает список фотографий в виджете.
    }}