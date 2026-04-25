package com.example.calendarfamely.events.ui; // Убедись, что пакет правильный

// ▼▼▼ ДОБАВЛЕНЫ ИМПОРТЫ ▼▼▼
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import com.example.calendarfamely.UserActivityLogger;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SnapHelper;

// ▼▼▼ ДОБАВЛЕНЫ ИМПОРТЫ ▼▼▼
import com.bumptech.glide.Glide;
import com.example.calendarfamely.R;
import com.example.calendarfamely.emotions.adapter.EmotionAdapter;
import com.example.calendarfamely.emotions.model.EmotionItem;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EmotionDialogFragment extends DialogFragment implements EmotionAdapter.OnEmotionInteractionListener {

    private static final String ARG_USER_ID = "userId";
    private String userId;
    private FirebaseFirestore db;

    private RecyclerView emotionCarousel;
    private EmotionAdapter emotionAdapter;

    // ▼▼▼ ИЗМЕНЕНИЕ: Список теперь static ▼▼▼
    private static List<EmotionItem> emotionItems;
    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

    private EditText etEmotionNote;
    private Button btnSave;
    private Animation clickAnimation;

    private SnapHelper snapHelper;
    private LinearLayoutManager layoutManager;

    private String selectedEmotionId = null;

    // Константы для масштабирования
    private final float MAX_SCALE = 1.0f;
    private final float MIN_SCALE = 0.65f;

    // ▼▼▼ НОВОЕ: Ширина "невидимого квадрата" (центральной зоны) в пикселях ▼▼▼
    private float centralZoneWidthPx = -1f;
    // ▲▲▲ КОНЕЦ НОВОГО ▲▲▲


    // ▼▼▼ НОВЫЙ БЛОК: Инициализация списка эмоций (теперь static) ▼▼▼
    static {
        emotionItems = new ArrayList<>();
        emotionItems.add(new EmotionItem("radost", R.drawable.emotion_radost, "Радость", R.color.emotion_radost_color));
        emotionItems.add(new EmotionItem("neitral", R.drawable.emotion_neitral, "Нейтраль", R.color.emotion_neitral_color));
        emotionItems.add(new EmotionItem("grust", R.drawable.emotion_grust, "Грусть", R.color.emotion_grust_color));
        emotionItems.add(new EmotionItem("gnev", R.drawable.emotion_gnev, "Гнев", R.color.emotion_gnev_color));
        emotionItems.add(new EmotionItem("strax", R.drawable.emotion_strax, "Страх", R.color.emotion_strax_color));
    }

    /**
     * Возвращает статический список эмоций
     */
    public static List<EmotionItem> getEmotionItems() {
        return emotionItems;
    }

    /**
     * РЕШЕНИЕ 1: Предзагружает иконки эмоций в кэш Glide.
     * Вызывайте этот метод ДО .show() диалога.
     */
    public static void preloadEmotionImages(Context context) {
        if (context == null) return;

        Log.d("EmotionDialog", "Начало предзагрузки " + emotionItems.size() + " иконок...");

        for (EmotionItem item : emotionItems) {
            Glide.with(context.getApplicationContext())
                    .load(item.getIconResId())
                    .preload(); // Команда Glide "загрузи и сохрани в кэш"
        }
    }
    // ▲▲▲ КОНЕЦ НОВОГО БЛОКА ▲▲▲


    // Фабричный метод
    public static EmotionDialogFragment newInstance(String userId) {
        EmotionDialogFragment fragment = new EmotionDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_USER_ID, userId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            userId = getArguments().getString(ARG_USER_ID);
        }
        db = FirebaseFirestore.getInstance();

        // ▼▼▼ ИЗМЕНЕНИЕ: Просто получаем статический список ▼▼▼
        // (Инициализация удалена отсюда)
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

        setStyle(DialogFragment.STYLE_NO_TITLE, R.style.CustomEmotionDialog);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // ▼▼▼ ИЗМЕНЕНИЕ: Ссылка на layout dialog_emotion.xml ▼▼▼
        View view = inflater.inflate(R.layout.dialog_emotion, container, false);
        // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

        emotionCarousel = view.findViewById(R.id.rv_emotion_carousel);
        etEmotionNote = view.findViewById(R.id.et_emotion_note);
        btnSave = view.findViewById(R.id.btn_save_emotion);
        if (getContext() != null) {
            clickAnimation = AnimationUtils.loadAnimation(getContext(), R.anim.button_click_scale);
        }

        layoutManager = new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false);
        emotionCarousel.setLayoutManager(layoutManager);
        snapHelper = new LinearSnapHelper();
        snapHelper.attachToRecyclerView(emotionCarousel);

        // Передаем 'this' и статический список
        emotionAdapter = new EmotionAdapter(getEmotionItems(), this);
        emotionCarousel.setAdapter(emotionAdapter);

        // Центрирование "Нейтрали" при запуске
        int neutralIndex = -1;
        for (int i = 0; i < emotionItems.size(); i++) {
            if (emotionItems.get(i).getId().equals("neitral")) {
                neutralIndex = i;
                break;
            }
        }
        if (neutralIndex == -1) neutralIndex = 0;

        selectedEmotionId = emotionItems.get(neutralIndex).getId();
        emotionAdapter.setSelectedEmotion(selectedEmotionId);
        btnSave.setEnabled(true);

        int startPosition = Integer.MAX_VALUE / 2;
        int offset = startPosition % emotionItems.size();
        int targetPosition = startPosition - offset + neutralIndex;

        layoutManager.scrollToPosition(targetPosition);

        emotionCarousel.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                scaleVisibleViews(); // Масштабируем при каждой прокрутке
            }

            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    updateSelectionAfterScroll();
                }
            }
        });

        // Применяем начальное масштабирование
        emotionCarousel.post(this::scaleVisibleViews);

        btnSave.setOnClickListener(v -> {
            if (clickAnimation != null) {
                v.startAnimation(clickAnimation);
            }
            saveEmotion();
        });

        etEmotionNote.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnSave.setEnabled(selectedEmotionId != null || !s.toString().trim().isEmpty());
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        return view;
    }

    @Override
    public void onEmotionClicked(int adapterPosition) {
        if (layoutManager == null || snapHelper == null || emotionCarousel == null) return;

        View centerView = snapHelper.findSnapView(layoutManager);
        int centerPosition = centerView != null ? layoutManager.getPosition(centerView) : RecyclerView.NO_POSITION;

        if (adapterPosition != centerPosition) {
            emotionCarousel.smoothScrollToPosition(adapterPosition);
        } else {
            if (centerView != null && clickAnimation != null) {
                centerView.animate().scaleX(1.05f).scaleY(1.05f).setDuration(100).withEndAction(() -> {
                    centerView.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start();
                }).start();
            }
        }
    }

    private void updateSelectionAfterScroll() {
        if (layoutManager == null || snapHelper == null) return;

        View centerView = snapHelper.findSnapView(layoutManager);
        if (centerView != null) {
            int centerPosition = layoutManager.getPosition(centerView);
            if (centerPosition != RecyclerView.NO_POSITION) {
                EmotionItem centerEmotion = getEmotionItems().get(centerPosition % getEmotionItems().size());
                onEmotionSelected(centerEmotion);
            }
        }
    }

    @Override
    public void onEmotionSelected(EmotionItem emotion) {
        if (emotion != null && !emotion.getId().equals(selectedEmotionId)) {
            selectedEmotionId = emotion.getId();
            emotionAdapter.setSelectedEmotion(selectedEmotionId);
            btnSave.setEnabled(true);
            Log.d("EmotionDialog", "Selected (centered): " + selectedEmotionId);
        }
    }

    // ▼▼▼ РЕШЕНИЕ 2 & 3: ПОЛНОСТЬЮ ПЕРЕПИСАННЫЙ МЕТОД МАСШТАБИРОВАНИЯ ▼▼▼
    /**
     * Новая логика масштабирования на основе "центральной зоны" (невидимого квадрата).
     */
    private void scaleVisibleViews() {
        if (getContext() == null || emotionCarousel == null || layoutManager == null) return;

        // 1. Инициализируем ширину "центральной зоны" (90dp) один раз
        if (centralZoneWidthPx == -1f) {
            DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
            // 90dp - это наш "невидимый квадрат". Можете поменять это значение.
            centralZoneWidthPx = 90 * displayMetrics.density;
        }

        float centralZoneHalfWidth = centralZoneWidthPx / 2f;
        float rvCenterX = emotionCarousel.getWidth() / 2f;
        float scaleRange = MAX_SCALE - MIN_SCALE; // Диапазон (например, 1.0 - 0.65 = 0.35)

        // 2. Перебираем все видимые элементы
        for (int i = 0; i < layoutManager.getChildCount(); i++) {
            View child = layoutManager.getChildAt(i);
            if (child == null) continue;

            // 3. Находим центр элемента и расстояние до центра RecyclerView
            float childCenterX = (child.getLeft() + child.getRight()) / 2f;
            float distance = Math.abs(rvCenterX - childCenterX);

            float scale;

            // 4. Логика "невидимого квадрата"
            if (distance < centralZoneHalfWidth) {
                // ВНУТРИ "квадрата":
                // Плавно интерполируем масштаб от 1.0 (в центре) до MIN_SCALE (на краю "квадрата")

                // (distance / centralZoneHalfWidth) дает % "удаленности" от центра (от 0.0 до 1.0)
                float progress = distance / centralZoneHalfWidth;
                scale = MAX_SCALE - (scaleRange * progress);

            } else {
                // СНАРУЖИ "квадрата":
                // Масштаб всегда минимальный
                scale = MIN_SCALE;
            }

            // 5. Применяем масштаб (с защитой от ошибок)
            scale = Math.min(MAX_SCALE, Math.max(MIN_SCALE, scale));
            child.setScaleX(scale);
            child.setScaleY(scale);
        }
    }
    // ▲▲▲ КОНЕЦ ПЕРЕПИСАННОГО МЕТОДА ▲▲▲


    // Метод сохранения данных в Firestore (без изменений)
// (в EmotionDialogFragment.java)

    // Метод сохранения данных в Firestore (без изменений)
// (в EmotionDialogFragment.java)

    // Метод сохранения данных в Firestore (без изменений)
    private void saveEmotion() {
        if (selectedEmotionId == null && etEmotionNote.getText().toString().trim().isEmpty()) {
            Toast.makeText(getContext(), "Пожалуйста, выберите эмоцию или добавьте заметку", Toast.LENGTH_SHORT).show();
            return;
        }
        if (userId == null) {
            Toast.makeText(getContext(), "Ошибка: пользователь не авторизован", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSave.setEnabled(false);

        Map<String, Object> emotionData = new HashMap<>();
        emotionData.put("userId", userId);
        emotionData.put("emotion", selectedEmotionId != null ? selectedEmotionId : "unknown");
        emotionData.put("timestamp", FieldValue.serverTimestamp());

        String note = etEmotionNote.getText().toString().trim();
        if (!note.isEmpty()) {
            emotionData.put("note", note);
        }

        db.collection("users_family").document(userId)
                .collection("emotions")
                .add(emotionData)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(getContext(), "Эмоция и заметка сохранены!", Toast.LENGTH_SHORT).show();

                    // ▼▼▼ ИЗМЕНЕНИЕ: Используем тип LOG_TYPE_MOOD ▼▼▼
                    String desc = "Выбрал(а) эмоцию: " + selectedEmotionId;
                    if (!note.isEmpty()) {
                        desc += " (с заметкой)";
                    }
                    // Теперь эти логи НЕ попадут в историю календаря
                    UserActivityLogger.logActivity(
                            userId,
                            UserActivityLogger.LOG_TYPE_MOOD,
                            desc
                    );
                    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

                    dismiss();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Ошибка сохранения: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    if (btnSave != null) {
                        btnSave.setEnabled(true);
                    }
                });
    }}