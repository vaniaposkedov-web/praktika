package com.example.calendarfamely.events.ui;

import android.Manifest;
import android.animation.AnimatorSet; // Добавлен для групповой анимации
import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.DialogFragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
// import com.example.calendarfamely.R; // Если R не виден, раскомментируйте

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FullScreenImageFragment extends DialogFragment {

    private static final String ARG_IMAGE_URL = "image_url";

    private String imageUrl;
    private ImageView imageView;
    private View container;
    private ImageButton closeButton, shareButton, downloadButton;
    private LinearLayout buttonsLayout;
    private ProgressBar progressBar;

    // Переменные для свайпа
    private float startY;
    private boolean isClosing = false;
    private static final int BASE_ALPHA = 204; // 0xCC из XML
    // Настройка чувствительности свайпа
    private static final float MAX_DRAG_DISTANCE = 1000f; // Дистанция для полной прозрачности/минимального масштаба
    private static final float MIN_SCALE = 0.6f; // Минимальный масштаб (60%) при перетаскивании вниз
    private static final float DISMISS_THRESHOLD = 250f; // Порог закрытия (чуть увеличил для надежности)

    private ActivityResultLauncher<String> requestPermissionLauncher;

    private final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainThreadHandler = new Handler(Looper.getMainLooper());

    public static FullScreenImageFragment newInstance(String imageUrl) {
        FullScreenImageFragment fragment = new FullScreenImageFragment();
        Bundle args = new Bundle();
        args.putString(ARG_IMAGE_URL, imageUrl);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NORMAL, android.R.style.Theme_Black_NoTitleBar_Fullscreen);

        if (getArguments() != null) {
            imageUrl = getArguments().getString(ARG_IMAGE_URL);
        }

        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        startDownloadImageProcess();
                    } else {
                        Toast.makeText(getContext(), "Необходимо разрешение на запись для сохранения файла.", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Убедитесь, что импорт R.layout правильный для вашего пакета
        return inflater.inflate(com.example.calendarfamely.R.layout.fragment_full_screen_image, container, false);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        container = view.findViewById(com.example.calendarfamely.R.id.container_full_screen);
        imageView = view.findViewById(com.example.calendarfamely.R.id.full_screen_image_view);
        closeButton = view.findViewById(com.example.calendarfamely.R.id.close_button);
        shareButton = view.findViewById(com.example.calendarfamely.R.id.share_button);
        downloadButton = view.findViewById(com.example.calendarfamely.R.id.download_button);
        buttonsLayout = view.findViewById(com.example.calendarfamely.R.id.buttons_layout);
        progressBar = view.findViewById(com.example.calendarfamely.R.id.progress_bar);

        Glide.with(this)
                .load(imageUrl)
                .fitCenter()
                .into(imageView);

        closeButton.setOnClickListener(v -> dismiss());

        shareButton.setOnClickListener(v -> startShareImageProcess());
        downloadButton.setOnClickListener(v -> checkPermissionAndDownload());

        // ▼▼▼ ОБНОВЛЕННАЯ ЛОГИКА СВАЙПА С МАСШТАБИРОВАНИЕМ ▼▼▼
        imageView.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startY = event.getRawY();
                    // Устанавливаем точку масштабирования по центру изображения
                    imageView.setPivotX(imageView.getWidth() / 2f);
                    imageView.setPivotY(imageView.getHeight() / 2f);
                    return true;

                case MotionEvent.ACTION_MOVE:
                    float currentY = event.getRawY();
                    float deltaY = currentY - startY;

                    // Разрешаем тянуть только вниз
                    if (deltaY > 0) {
                        // 1. Перемещение
                        v.setTranslationY(deltaY);

                        // 2. Вычисление процента "протаскивания" (от 0.0 до 1.0)
                        float dragPercent = deltaY / MAX_DRAG_DISTANCE;
                        if (dragPercent > 1f) dragPercent = 1f;

                        // 3. Масштабирование (чем ниже тянем, тем меньше картинка, до MIN_SCALE)
                        // Формула: от 1.0 отнимаем долю, зависящую от расстояния
                        float scale = 1.0f - (dragPercent * (1.0f - MIN_SCALE));
                        v.setScaleX(scale);
                        v.setScaleY(scale);

                        // 4. Прозрачность фона
                        float alphaPercent = 1f - dragPercent;
                        int alpha = (int) (BASE_ALPHA * alphaPercent);
                        container.setBackgroundColor(Color.argb(alpha, 0, 0, 0));
                    }
                    return true;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    float endY = event.getRawY();
                    float totalDrag = endY - startY;

                    if (totalDrag > DISMISS_THRESHOLD && !isClosing) {
                        isClosing = true;
                        // Для плавности можно добавить короткую анимацию исчезновения перед закрытием
                        animateDismiss(v);
                    } else {
                        // Возвращаем картинку на место с анимацией (позиция + масштаб)
                        animateBackToOriginalPosition(v);
                    }
                    return true;
            }
            return false;
        });
        // ▲▲▲ КОНЕЦ ОБНОВЛЕННОЙ ЛОГИКИ ▲▲▲
    }

    // Анимация возврата в исходное состояние
    private void animateBackToOriginalPosition(View view) {
        // Используем AnimatorSet, чтобы проиграть анимации движения и масштаба одновременно
        AnimatorSet animatorSet = new AnimatorSet();

        ObjectAnimator translateY = ObjectAnimator.ofFloat(view, "translationY", 0f);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, "scaleX", 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, "scaleY", 1f);

        animatorSet.playTogether(translateY, scaleX, scaleY);
        animatorSet.setDuration(250); // Чуть медленнее для плавности
        animatorSet.start();

        // Возвращаем исходный полупрозрачный черный фон
        container.setBackgroundColor(Color.argb(BASE_ALPHA, 0, 0, 0));
    }

    // Короткая анимация перед закрытием (опционально, для большей плавности)
    private void animateDismiss(View view) {
        AnimatorSet animatorSet = new AnimatorSet();
        // Продолжаем движение вниз и уменьшение прозрачности
        ObjectAnimator translateY = ObjectAnimator.ofFloat(view, "translationY", view.getTranslationY() + 100);
        ObjectAnimator alpha = ObjectAnimator.ofFloat(view, "alpha", 0f);

        animatorSet.playTogether(translateY, alpha);
        animatorSet.setDuration(150);
        animatorSet.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                dismiss();
            }
        });
        animatorSet.start();
        container.setBackgroundColor(Color.TRANSPARENT);
    }


    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            buttonsLayout.setVisibility(View.GONE);
            closeButton.setVisibility(View.GONE);
        } else {
            progressBar.setVisibility(View.GONE);
            buttonsLayout.setVisibility(View.VISIBLE);
            closeButton.setVisibility(View.VISIBLE);
        }
    }

    // =====================================================================================
    // Методы Share и Download оставлены без изменений, так как они работали корректно
    // =====================================================================================

    private void startShareImageProcess() {
        if (imageUrl == null || getContext() == null) return;
        showLoading(true);
        Glide.with(this).asBitmap().load(imageUrl).into(new CustomTarget<Bitmap>() {
            @Override
            public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                compressAndShareBitmapInBackground(resource);
            }
            @Override public void onLoadCleared(@Nullable Drawable placeholder) { }
            @Override public void onLoadFailed(@Nullable Drawable errorDrawable) {
                Toast.makeText(getContext(), "Не удалось загрузить изображение", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void compressAndShareBitmapInBackground(@NonNull Bitmap bitmap) {
        if (getContext() == null) { showLoading(false); return; }
        Context context = getContext().getApplicationContext();
        backgroundExecutor.execute(() -> {
            try {
                File cachePath = new File(context.getCacheDir(), "shared_images");
                cachePath.mkdirs();
                File file = new File(cachePath, "image_to_share.jpg");
                FileOutputStream stream = new FileOutputStream(file);
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream);
                stream.close();
                mainThreadHandler.post(() -> launchShareIntent(context, file));
            } catch (Exception e) {
                mainThreadHandler.post(() -> {
                    Toast.makeText(context, "Ошибка: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    showLoading(false);
                });
            }
        });
    }

    private void launchShareIntent(Context context, File file) {
        try {
            if (getContext() == null) return;
            Uri contentUri = FileProvider.getUriForFile(context, "com.example.calendarfamely.provider", file);
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("image/jpeg");
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Поделиться..."));
            showLoading(false);
        } catch (Exception e) {
            Toast.makeText(context, "Ошибка sharing: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            showLoading(false);
        }
    }

    private void checkPermissionAndDownload() {
        if (getContext() == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startDownloadImageProcess();
            return;
        }
        if (ContextCompat.checkSelfPermission(getContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
            startDownloadImageProcess();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
        }
    }

    private void startDownloadImageProcess() {
        if (imageUrl == null || getContext() == null) return;
        showLoading(true);
        Glide.with(this).asBitmap().load(imageUrl).into(new CustomTarget<Bitmap>() {
            @Override
            public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                saveBitmapToGalleryInBackground(resource);
            }
            @Override public void onLoadCleared(@Nullable Drawable placeholder) { }
            @Override public void onLoadFailed(@Nullable Drawable errorDrawable) {
                Toast.makeText(getContext(), "Не удалось скачать изображение", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void saveBitmapToGalleryInBackground(@NonNull Bitmap bitmap) {
        if (getContext() == null) { showLoading(false); return; }
        Context context = getContext().getApplicationContext();
        backgroundExecutor.execute(() -> {
            String fileName = "IMG_" + UUID.randomUUID().toString() + ".jpg";
            OutputStream fos = null;
            boolean saved = false;
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentResolver resolver = context.getContentResolver();
                    ContentValues contentValues = new ContentValues();
                    contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                    contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
                    contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + File.separator + "CalendarFamily");
                    Uri imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues);
                    if (imageUri != null) fos = resolver.openOutputStream(imageUri);
                } else {
                    File imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES);
                    File appDir = new File(imagesDir, "CalendarFamily");
                    if (!appDir.exists()) appDir.mkdirs();
                    File image = new File(appDir, fileName);
                    fos = new FileOutputStream(image);
                }
                if (fos != null) {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                    saved = true;
                }
            } catch (IOException e) { e.printStackTrace(); } finally {
                if (fos != null) try { fos.close(); } catch (IOException e) { e.printStackTrace(); }
            }
            boolean finalSaved = saved;
            mainThreadHandler.post(() -> {
                if (getContext() != null) {
                    Toast.makeText(context, finalSaved ? "Сохранено в Галерею" : "Ошибка сохранения", Toast.LENGTH_SHORT).show();
                    showLoading(false);
                }
            });
        });
    }
}