package com.example.calendarfamely.wishmap;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.calendarfamely.R;
import com.google.android.material.textfield.TextInputLayout;

public class WishMapFragment extends Fragment {

    private EditText etGoalInput;
    private WishCalendarView wishCalendarView;
    private String selectedDate = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_wish_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        try {
            etGoalInput = view.findViewById(R.id.et_goal_input);
            wishCalendarView = view.findViewById(R.id.wish_calendar_view);
            ImageButton btnExit = view.findViewById(R.id.btn_exit);
            Button btnCancel = view.findViewById(R.id.btn_cancel);
            Button btnNext = view.findViewById(R.id.btn_next);

            // --- ИСПРАВЛЕНИЕ 3: ПРИВЯЗКА КНОПОК КАЛЕНДАРЯ ---
            // Находим кнопки из XML
            ImageButton btnPrevMonth = view.findViewById(R.id.btn_prev_month);
            ImageButton btnNextMonth = view.findViewById(R.id.btn_next_month);

            // Привязываем их к методам календаря
            btnPrevMonth.setOnClickListener(v -> wishCalendarView.changeMonth(-1));
            btnNextMonth.setOnClickListener(v -> wishCalendarView.changeMonth(1));
            // ------------------------------------------------

            // Элементы для анимации
            View tvGoalLabel = view.findViewById(R.id.tv_goal_label);
            TextInputLayout tilGoalInput = view.findViewById(R.id.til_goal_input);
            View tvDateLabel = view.findViewById(R.id.tv_date_label);
            View calendarCard = view.findViewById(R.id.calendar_card);

            // --- ИСПРАВЛЕНИЕ 1: ПРАВИЛЬНЫЙ ЗАПУСК АНИМАЦИИ ---
            // Сначала делаем все невидимым, чтобы не было "дергания"
            prepareForAnimation(tvGoalLabel, tilGoalInput, tvDateLabel, calendarCard, btnCancel, btnNext);

            // Запускаем анимацию через post - это гарантирует, что она начнется
            // только когда View будет полностью готов и отрисован
            view.post(() -> runCascadeAnimation(tvGoalLabel, tilGoalInput, tvDateLabel, calendarCard, btnCancel, btnNext));
            // -------------------------------------------------

            wishCalendarView.setOnDateSelectedListener(day -> {
                selectedDate = wishCalendarView.getSelectedFullDate();
            });

            etGoalInput.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                    }
                    v.clearFocus();
                    return true;
                }
                return false;
            });

            btnExit.setOnClickListener(v -> {
                if (getActivity() != null && getActivity().getSupportFragmentManager() != null) {
                    getActivity().getSupportFragmentManager().popBackStack();
                }
            });

            View.OnTouchListener touchListener = (v, event) -> {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(100).start();
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.animate().scaleX(1f).scaleY(1f).setDuration(100).start();
                        break;
                }
                return false;
            };

            btnCancel.setOnTouchListener(touchListener);
            btnNext.setOnTouchListener(touchListener);

            btnCancel.setOnClickListener(v -> {
                selectedDate = null;
                wishCalendarView.clearSelection();
                if (getActivity() != null && getActivity().getSupportFragmentManager() != null) {
                    getActivity().getSupportFragmentManager().popBackStack();
                }
            });

            btnNext.setOnClickListener(v -> {
                String goalText = etGoalInput.getText().toString();
                if (selectedDate != null && !goalText.isEmpty()) {
                    Bundle bundle = new Bundle();
                    bundle.putString("goal_text", goalText);
                    bundle.putString("selected_date", selectedDate);

                    WishNextFragment nextFragment = new WishNextFragment();
                    nextFragment.setArguments(bundle);

                    getParentFragmentManager().beginTransaction()
                            .replace(R.id.fragment_container, nextFragment)
                            .addToBackStack(null)
                            .commit();
                } else {
                    Toast.makeText(getContext(), "Введите цель и выберите дату", Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            Log.e("WishMapFragment", "Error initializing view: " + e.getMessage(), e);
        }
    }

    // Подготовка (скрытие)
    private void prepareForAnimation(View... views) {
        for (View view : views) {
            if (view != null) {
                view.setAlpha(0f);
                view.setTranslationY(50f);
            }
        }
    }

    // Запуск анимации
    private void runCascadeAnimation(View... views) {
        long delay = 50; // Небольшая задержка перед стартом
        for (View view : views) {
            if (view == null) continue;

            view.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(delay)
                    .setDuration(400)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();

            delay += 50;
        }
    }
}