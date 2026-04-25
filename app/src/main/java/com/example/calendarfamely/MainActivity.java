package com.example.calendarfamely;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.splashscreen.SplashScreen;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
// CustomTarget больше не нужен, мы используем простой .into(imageView)
import com.example.calendarfamely.wishmap.WishMapNavigator;
import com.example.calendarfamely.wishmap.WishNextFragment;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;

import com.example.calendarfamely.HighlightTarget;

public class MainActivity extends AppCompatActivity implements WishMapNavigator {

    private static final String TAG = "MainActivity";
    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private View indicatorLine;
    private int[] tabColors = {0xFF4C78D9, 0xFF2A428C, 0xFF16234D};
    private int[] tabBackgrounds = {R.drawable.tab_background_events, R.drawable.tab_background_daily};

    private SharedViewModel sharedViewModel;
    private ViewPagerAdapter pagerAdapter;
    private SharedPreferences prefs; // Вынес в поле класса для удобства

    @Override
    public void onCreate(Bundle savedInstanceState) {
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);

        sharedViewModel = new ViewModelProvider(this).get(SharedViewModel.class);
        prefs = getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);

        // --- УПРОЩЕНИЕ: УБРАНА СЛОЖНАЯ ПРЕДЗАГРУЗКА АВАТАРА (исправление из прошлого шага) ---
        // Мы больше не держим сплэш-скрин ради картинки. Пусть интерфейс грузится сразу.

        splashScreen.setKeepOnScreenCondition(() -> {
            Boolean generalLoading = sharedViewModel.isLoading.getValue();
            // Держим экран только если грузятся критические данные, аватар грузим асинхронно
            return generalLoading != null && generalLoading;
        });

        super.onCreate(savedInstanceState);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, RegisterActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        viewPager = findViewById(R.id.viewPager);
        tabLayout = findViewById(R.id.tabLayout);
        indicatorLine = findViewById(R.id.indicator_line);

        // Подписка на обновление аватара (если пользователь сменит его в профиле)
        sharedViewModel.userAvatarUrl.observe(this, url -> {
            if (url != null && !url.isEmpty()) {
                updateProfileTabIcon(url);
                prefs.edit().putString("cached_user_avatar", url).apply();
            }
        });

        sharedViewModel.getHighlightRequest().observe(this, target -> {
            if (target != null && target != HighlightTarget.NONE) {
                if (viewPager.getCurrentItem() != 2) {
                    viewPager.setCurrentItem(2);
                }
            }
        });

        // ▼▼▼ ИСПРАВЛЕНИЕ БАГА ПРИНУДИТЕЛЬНОГО ПЕРЕКЛЮЧЕНИЯ ▼▼▼
        // Убрана строка viewPager.setCurrentItem(0, true);
        // Теперь, после проставления эмоции, приложение остается на текущей вкладке.
        // EventFragment по-прежнему ловит этот сигнал и запускает анимацию,
        // как только пользователь вручную переходит на вкладку Календарь (если сигнал еще активен).
        sharedViewModel.getHighlightEmotionWidget().observe(this, shouldHighlight -> {
            // Оставляем логику в MainActivity пустой.
        });

        sharedViewModel.getNavigateToCalendar().observe(this, shouldNavigate -> {
            if (shouldNavigate != null && shouldNavigate) {
                // Переключаем на первую вкладку (Календарь - индекс 0)
                if (viewPager != null) {
                    viewPager.setCurrentItem(0, true);
                }
                // Сбрасываем сигнал, чтобы не переключалось повторно
                sharedViewModel.clearCalendarNavigation();
            }
        });

        pagerAdapter = new ViewPagerAdapter(this);
        viewPager.setAdapter(pagerAdapter);
        viewPager.setOffscreenPageLimit(3);

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            // Создаем View для таба
            View customTab = LayoutInflater.from(this).inflate(R.layout.tab_item, null);

            // Находим элементы внутри tab_item.xml
            LinearLayout rectContainer = customTab.findViewById(R.id.tab_container_rect);
            TextView tabText = customTab.findViewById(R.id.tab_text);
            MaterialCardView circleContainer = customTab.findViewById(R.id.tab_container_circle);
            ImageView tabIcon = customTab.findViewById(R.id.tab_icon);

            tabText.setTypeface(ResourcesCompat.getFont(this, R.font.comfortaa_bold), Typeface.BOLD);
            tabText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);

            switch (position) {
                case 0:
                case 1:
                    rectContainer.setVisibility(View.VISIBLE);
                    circleContainer.setVisibility(View.GONE);
                    tabText.setText(position == 0 ? "Календарь" : "Ежедневник");
                    break;
                case 2:
                    rectContainer.setVisibility(View.GONE);
                    circleContainer.setVisibility(View.VISIBLE);

                    // --- НОВАЯ ПРОСТАЯ ЛОГИКА (исправление из прошлого шага) ---
                    // Просто загружаем картинку прямо в ImageView
                    String cachedAvatarUrl = prefs.getString("cached_user_avatar", null);

                    if (cachedAvatarUrl != null) {
                        Glide.with(this)
                                .load(cachedAvatarUrl)
                                .placeholder(R.drawable.profile_avatar_tab)
                                .error(R.drawable.profile_avatar_tab)
                                .circleCrop() // Обрезаем в круг
                                .into(tabIcon); // Вставляем в ImageView
                    } else {
                        tabIcon.setImageResource(R.drawable.profile_avatar_tab);
                    }
                    break;
            }
            tab.setCustomView(customTab);
        }).attach();

        setupTabAnimationsAndLayout(getResources().getDisplayMetrics().density,
                getResources().getDimension(R.dimen.tab_translation) * getResources().getDisplayMetrics().density);

        if (getIntent().getBooleanExtra("open_daily_tab", false)) {
            switchToDailyTab();
        }
        handleIntent(getIntent());

        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            if (getSupportFragmentManager().getBackStackEntryCount() == 0) {
                View tabContainer = findViewById(R.id.tab_layout_container);
                if (tabContainer != null) {
                    tabContainer.setVisibility(View.VISIBLE);
                }
                viewPager.setVisibility(View.VISIBLE);
            }
        });

        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w("FCM", "Fetching FCM registration token failed", task.getException());
                        return;
                    }
                    String token = task.getResult();
                    if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
                        FirebaseFirestore.getInstance()
                                .collection("users_family")
                                .document(userId)
                                .update("fcmToken", token);
                    }
                });
    }

    private void updateProfileTabIcon(String url) {
        if (tabLayout == null || tabLayout.getTabCount() < 3) return;

        TabLayout.Tab profileTab = tabLayout.getTabAt(2);
        if (profileTab != null && profileTab.getCustomView() != null) {
            ImageView tabIcon = profileTab.getCustomView().findViewById(R.id.tab_icon);
            if (tabIcon != null) {
                // Используем стандартный Glide загрузчик
                Glide.with(this)
                        .load(url)
                        .placeholder(R.drawable.profile_avatar_tab)
                        .error(R.drawable.profile_avatar_tab)
                        .circleCrop()
                        .into(tabIcon);
            }
        }
    }

    private void setupTabAnimationsAndLayout(float density, float translationDp) {
        tabLayout.post(() -> {
            if (tabLayout.getChildCount() == 0) return;

            LinearLayout tabStrip = (LinearLayout) tabLayout.getChildAt(0);
            int spaceBetweenPx = (int) (16 * density);

            for (int i = 0; i < tabStrip.getChildCount(); i++) {
                View tabView = tabStrip.getChildAt(i);
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) tabView.getLayoutParams();

                if (i < 2) {
                    params.weight = 1;
                    params.width = 0;
                } else {
                    params.weight = 0;
                    params.width = ViewGroup.LayoutParams.WRAP_CONTENT;
                }

                if (i == 0) {
                    params.rightMargin = spaceBetweenPx / 2;
                } else if (i == tabStrip.getChildCount() - 1) {
                    params.leftMargin = spaceBetweenPx / 2;
                } else {
                    params.leftMargin = spaceBetweenPx / 2;
                    params.rightMargin = spaceBetweenPx / 2;
                }

                tabView.setLayoutParams(params);
            }

            for (int i = 0; i < tabLayout.getTabCount(); i++) {
                updateTabState(tabLayout.getTabAt(i), i == tabLayout.getSelectedTabPosition(), translationDp);
            }

            int initialPosition = tabLayout.getSelectedTabPosition();
            if (initialPosition != -1) {
                TabLayout.Tab initialTab = tabLayout.getTabAt(initialPosition);
                if (initialPosition < 2) {
                    animateRectTab(initialTab, true);
                } else {
                    animateProfileTab(true);
                }
            }
        });

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int position = tab.getPosition();
                if (position < tabColors.length) {
                    indicatorLine.setBackgroundColor(tabColors[position]);
                } else {
                    indicatorLine.setBackgroundColor(tabColors[0]);
                }

                updateTabState(tab, true, translationDp);

                if (position < 2) {
                    animateRectTab(tab, true);
                } else {
                    animateProfileTab(true);
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                updateTabState(tab, false, translationDp);
                int position = tab.getPosition();
                if (position < 2) {
                    animateRectTab(tab, false);
                } else {
                    animateProfileTab(false);
                }
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        indicatorLine.setBackgroundColor(tabColors[0]);
    }

    private void animateProfileTab(boolean isSelected) {
        TabLayout.Tab profileTab = tabLayout.getTabAt(2);
        if (profileTab == null || profileTab.getCustomView() == null) {
            return;
        }
        final MaterialCardView circleContainer = profileTab.getCustomView().findViewById(R.id.tab_container_circle);

        float density = getResources().getDisplayMetrics().density;
        int unselectedSize = (int) (50 * density);
        int selectedSize = (int) (60 * density);

        int startSize = isSelected ? unselectedSize : selectedSize;
        int endSize = isSelected ? selectedSize : unselectedSize;

        ValueAnimator sizeAnimator = ValueAnimator.ofInt(startSize, endSize);
        sizeAnimator.setDuration(250);
        sizeAnimator.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            ViewGroup.LayoutParams params = circleContainer.getLayoutParams();
            params.width = value;
            params.height = value;
            circleContainer.setLayoutParams(params);
            circleContainer.setRadius((float) value / 2);
        });
        sizeAnimator.start();
    }

    private void animateRectTab(TabLayout.Tab tab, boolean isSelected) {
        if (tab == null || tab.getCustomView() == null) {
            return;
        }
        final View rectContainer = tab.getCustomView().findViewById(R.id.tab_container_rect);

        float density = getResources().getDisplayMetrics().density;
        int unselectedHeight = (int) (50 * density);
        int selectedHeight = (int) (60 * density);

        int startHeight = isSelected ? unselectedHeight : selectedHeight;
        int endHeight = isSelected ? selectedHeight : unselectedHeight;

        ValueAnimator heightAnimator = ValueAnimator.ofInt(startHeight, endHeight);
        heightAnimator.setDuration(250);
        heightAnimator.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            ViewGroup.LayoutParams params = rectContainer.getLayoutParams();
            params.height = value;
            rectContainer.setLayoutParams(params);
        });
        heightAnimator.start();
    }

    private void updateTabState(TabLayout.Tab tab, boolean isSelected, float translationDp) {
        if (tab == null || tab.getCustomView() == null) return;

        int position = tab.getPosition();
        if (position < 2) {
            View rectContainer = tab.getCustomView().findViewById(R.id.tab_container_rect);

            if (rectContainer.getBackground() == null) {
                rectContainer.setBackgroundResource(tabBackgrounds[position]);
            }

            float targetTranslationY = isSelected ? 0 : -translationDp;
            tab.getCustomView().animate().translationY(targetTranslationY).setDuration(200).start();

            updateTabCorners(rectContainer, !isSelected);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(getIntent());
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;

        if (intent.getAction() == null) {
            Log.w(TAG, "Intent action is null, setting default MAIN");
            intent.setAction(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
        }

        // НОВАЯ ЛОГИКА: Переключение табов по уведомлению
        if (intent.hasExtra("TARGET_TAB_INDEX")) {
            int targetTab = intent.getIntExtra("TARGET_TAB_INDEX", 0);

            // Используем post, чтобы ViewPager успел инициализироваться
            if (viewPager != null) {
                viewPager.post(() -> {
                    viewPager.setCurrentItem(targetTab, true);
                });
            }

            // Удаляем extra, чтобы при повороте экрана не прыгало снова
            intent.removeExtra("TARGET_TAB_INDEX");
        }
    }
    public void switchToDailyTab() {
        if (viewPager != null) {
            viewPager.setCurrentItem(1);
        }
    }


    private void updateTabCorners(View tabView, boolean fullRound) {
        if (tabView.getBackground() instanceof GradientDrawable) {
            GradientDrawable drawable = (GradientDrawable) tabView.getBackground().mutate();
            float radius = getResources().getDimension(R.dimen.tab_corner_radius);
            float[] radii = fullRound ?
                    new float[]{radius, radius, radius, radius, radius, radius, radius, radius} :
                    new float[]{radius, radius, radius, radius, 0, 0, 0, 0};
            drawable.setCornerRadii(radii);
        }
    }

    @Override
    public void navigateToWishNext(Bundle bundle) {
        WishNextFragment nextFragment = new WishNextFragment();
        nextFragment.setArguments(bundle);

        View tabContainer = findViewById(R.id.tab_layout_container);
        if (tabContainer != null) {
            tabContainer.setVisibility(View.GONE);
        }
        viewPager.setVisibility(View.GONE);

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, nextFragment)
                .addToBackStack(null)
                .commit();
    }
}