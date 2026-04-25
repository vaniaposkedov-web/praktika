package com.example.calendarfamely;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Random;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        TextView appTitle = findViewById(R.id.appTitle);
        ImageView logoImage = findViewById(R.id.logoImage);
        View backgroundView = findViewById(R.id.backgroundView);
        FrameLayout particlesContainer = findViewById(R.id.particlesContainer);

        // 1. Анимация фона (Переход от Ночи к Жидкому стеклу)
        if (backgroundView != null) {
            animateBackground(backgroundView);
        }

        // 2. Генерация частиц
        generateParticles(particlesContainer, 25);

        // 3. Запуск основных анимаций
        appTitle.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                appTitle.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                if (appTitle.getWidth() > 0) {
                    startMainAnimations(appTitle, logoImage);
                }
            }
        });
    }

    private void generateParticles(ViewGroup container, int count) {
        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(metrics);
        int screenWidth = metrics.widthPixels;
        int screenHeight = metrics.heightPixels;
        Random random = new Random();

        for (int i = 0; i < count; i++) {
            ImageView particle = new ImageView(this);
            particle.setImageResource(R.drawable.magic_particle);

            int size = (int) dpToPx(random.nextInt(50) + 10);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(size, size);
            params.leftMargin = random.nextInt(screenWidth);
            params.topMargin = random.nextInt(screenHeight);
            container.addView(particle, params);

            particle.setAlpha(0.1f + random.nextFloat() * 0.5f);

            float moveDistance = -dpToPx(50 + random.nextInt(150));
            long duration = 3000 + random.nextInt(4000);

            ObjectAnimator moveAnim = ObjectAnimator.ofFloat(particle, "translationY", 0f, moveDistance);
            moveAnim.setDuration(duration);
            moveAnim.setRepeatCount(ValueAnimator.INFINITE);
            moveAnim.setRepeatMode(ValueAnimator.REVERSE);
            moveAnim.setInterpolator(new AccelerateDecelerateInterpolator());

            float scaleFactor = 1f + (random.nextFloat() * 0.5f);
            ObjectAnimator scaleX = ObjectAnimator.ofFloat(particle, "scaleX", 1f, scaleFactor);
            ObjectAnimator scaleY = ObjectAnimator.ofFloat(particle, "scaleY", 1f, scaleFactor);
            scaleX.setRepeatCount(ValueAnimator.INFINITE);
            scaleY.setRepeatCount(ValueAnimator.INFINITE);
            scaleX.setRepeatMode(ValueAnimator.REVERSE);
            scaleY.setRepeatMode(ValueAnimator.REVERSE);
            scaleX.setDuration(duration + 1000);
            scaleY.setDuration(duration + 1000);

            moveAnim.setStartDelay(random.nextInt(2000));
            scaleX.setStartDelay(random.nextInt(2000));

            AnimatorSet set = new AnimatorSet();
            set.playTogether(moveAnim, scaleX, scaleY);
            set.start();
        }
    }

    private void animateBackground(View backgroundView) {
        GradientDrawable gradientDrawable = (GradientDrawable) backgroundView.getBackground();
        gradientDrawable.mutate();

        // --- ЦВЕТОВОЙ ПЕРЕХОД ---

        // НАЧАЛО: Твоя глубокая, темная палитра (Космос/Магия)
        int[] colorsStart = new int[]{
                Color.parseColor("#2A428C"), // Глубокий синий
                Color.parseColor("#4527A0"), // Фиолетовый
                Color.parseColor("#16234D")  // Темный нави
        };

        // КОНЕЦ: Палитра "Жидкого Стекла" (с экрана LoginActivity)
        // Чтобы переход был идеальным к следующему экрану
        int[] colorsEnd = new int[]{
                Color.parseColor("#E0F7FA"), // Светло-голубой
                Color.parseColor("#E1BEE7"), // Светло-фиолетовый
                Color.parseColor("#C5CAE9")  // Индиго (пастельный)
        };

        // Анимация цвета: Один раз (не повторяем), длится 3.5 секунды
        // К моменту перехода на следующий экран фон станет светлым
        ValueAnimator colorAnimator = ValueAnimator.ofFloat(0.0f, 1.0f);
        colorAnimator.setDuration(3500);
        colorAnimator.setRepeatCount(0); // Важно: 0, чтобы остановиться на светлом

        ArgbEvaluator evaluator = new ArgbEvaluator();
        colorAnimator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            int c1 = (int) evaluator.evaluate(fraction, colorsStart[0], colorsEnd[0]);
            int c2 = (int) evaluator.evaluate(fraction, colorsStart[1], colorsEnd[1]);
            int c3 = (int) evaluator.evaluate(fraction, colorsStart[2], colorsEnd[2]);
            gradientDrawable.setColors(new int[]{c1, c2, c3});
        });

        // Дыхание фона (Scale) оставляем
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(backgroundView, "scaleX", 1.0f, 1.15f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(backgroundView, "scaleY", 1.0f, 1.15f);
        scaleX.setDuration(6000);
        scaleY.setDuration(6000);
        scaleX.setRepeatCount(ValueAnimator.INFINITE);
        scaleY.setRepeatCount(ValueAnimator.INFINITE);
        scaleX.setRepeatMode(ValueAnimator.REVERSE);
        scaleY.setRepeatMode(ValueAnimator.REVERSE);

        colorAnimator.start();
        scaleX.start();
        scaleY.start();
    }

    private void startMainAnimations(TextView textView, ImageView logoView) {
        float textWidth = textView.getWidth();
        float textHeight = textView.getHeight();

        // Добавляем тень (помогает читаемости на светлом фоне)
        textView.setShadowLayer(15f, 0f, 0f, Color.parseColor("#40000000"));

        // ИСПРАВЛЕНИЕ: Делаем градиент шире (x2.0) и белую зону больше
        // 0.0 -> 0.6 = Чисто белый (это 120% ширины текста, с запасом)
        // 0.6 -> 1.0 = Уход в прозрачность
        Shader textShader = new LinearGradient(0, 0, textWidth * 2.0f, textHeight * 2,
                new int[]{Color.WHITE, Color.WHITE, Color.TRANSPARENT},
                new float[]{0f, 0.6f, 1.0f}, Shader.TileMode.CLAMP);

        textView.getPaint().setShader(textShader);
        textView.setTextColor(Color.WHITE);

        // Анимация начинается еще левее (-textWidth * 2.0f), чтобы текст плавно выезжал
        ValueAnimator textAnimator = ValueAnimator.ofFloat(-textWidth * 2.0f, 0);
        textAnimator.setDuration(1200); // Чуть медленнее, чтобы насладиться эффектом
        textAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        textAnimator.addUpdateListener(animation -> {
            float translate = (float) animation.getAnimatedValue();
            Matrix matrix = new Matrix();
            matrix.setTranslate(translate, 0);
            textShader.setLocalMatrix(matrix);
            textView.invalidate();
        });

        // 3D Переворот Логотипа
        ObjectAnimator flipAnim = ObjectAnimator.ofFloat(logoView, "rotationY", -90f, 0f);
        ObjectAnimator alphaAnim = ObjectAnimator.ofFloat(logoView, "alpha", 0f, 1f);

        AnimatorSet logoAnimatorSet = new AnimatorSet();
        logoAnimatorSet.playTogether(flipAnim, alphaAnim);
        logoAnimatorSet.setDuration(1200);
        logoAnimatorSet.setInterpolator(new DecelerateInterpolator());

        // Очередность
        textAnimator.start();

        textAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                logoAnimatorSet.start();
            }
        });

        logoAnimatorSet.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                new android.os.Handler().postDelayed(() -> {
                    checkAuthAndNavigate();
                }, 800);
            }
        });
    }
    private void checkAuthAndNavigate() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        Intent intent;
        if (currentUser != null) {
            intent = new Intent(SplashActivity.this, MainActivity.class);
        } else {
            intent = new Intent(SplashActivity.this, LoginActivity.class);
        }
        startActivity(intent);
        // Плавное исчезновение
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }
}