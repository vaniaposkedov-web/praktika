package com.example.calendarfamely;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.snackbar.Snackbar;

public class MessageUtils {

    public static void showError(View view, String message) {
        if (view == null) return;

        // Создаем Snackbar
        Snackbar snackbar = Snackbar.make(view, message, Snackbar.LENGTH_LONG);

        // Получаем доступ к View самого снекбара
        View snackbarView = snackbar.getView();

        // 1. Убираем стандартный серый фон
        snackbarView.setBackgroundColor(Color.TRANSPARENT);

        // 2. Ставим наш красный фон (ВАШ РЕСУРС)
        snackbarView.setBackgroundResource(R.drawable.bg_snackbar_error);

        // Настраиваем текст (ВАША ЛОГИКА)
        TextView textView = snackbarView.findViewById(com.google.android.material.R.id.snackbar_text);
        textView.setTextColor(Color.WHITE);
        textView.setTextSize(16); // Делаем текст крупнее
        textView.setMaxLines(4);

        // Пытаемся применить жирный шрифт проекта
        try {
            Typeface typeface = ResourcesCompat.getFont(view.getContext(), R.font.comfortaa_bold);
            textView.setTypeface(typeface);
        } catch (Exception e) {
            textView.setTypeface(Typeface.DEFAULT_BOLD);
        }

        // --- ИСПРАВЛЕНИЕ КРАША ЗДЕСЬ ---
        // Мы проверяем тип LayoutParams перед тем, как делать каст (приведение типов).

        ViewGroup.LayoutParams params = snackbarView.getLayoutParams();

        if (params instanceof FrameLayout.LayoutParams) {
            // Старая логика для обычных экранов
            FrameLayout.LayoutParams fParams = (FrameLayout.LayoutParams) params;
            fParams.gravity = Gravity.BOTTOM;
            fParams.setMargins(40, 0, 40, 40);
            snackbarView.setLayoutParams(fParams);
        }
        else if (params instanceof CoordinatorLayout.LayoutParams) {
            // Новая логика для BottomSheet и CoordinatorLayout (чтобы не падало)
            CoordinatorLayout.LayoutParams cParams = (CoordinatorLayout.LayoutParams) params;
            cParams.gravity = Gravity.BOTTOM;
            cParams.setMargins(40, 0, 40, 40);
            snackbarView.setLayoutParams(cParams);
        }
        else if (params instanceof ViewGroup.MarginLayoutParams) {
            // Универсальный запасной вариант (если родитель не Frame и не Coordinator)
            ViewGroup.MarginLayoutParams mParams = (ViewGroup.MarginLayoutParams) params;
            mParams.setMargins(40, 0, 40, 40);
            snackbarView.setLayoutParams(mParams);
        }

        snackbar.show();
    }
}