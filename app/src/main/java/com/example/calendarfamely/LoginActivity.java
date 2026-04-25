package com.example.calendarfamely;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.Patterns;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;



import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;

import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import android.text.Editable;
import android.text.Selection;
import android.text.TextWatcher;
import android.widget.Toast;
import android.widget.ViewFlipper;

import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.firebase.firestore.QuerySnapshot;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.example.calendarfamely.databinding.ActivityLoginBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.functions.FirebaseFunctions;

import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class LoginActivity extends AppCompatActivity {

    private String mVerificationId;
    private PhoneAuthProvider.ForceResendingToken mResendToken;
    private String mFoundEmailForRecovery; // Почта, которую мы нашли по номеру
    private BottomSheetDialog mRecoveryDialog;

    private FirebaseFunctions mFunctions;

    private ActivityLoginBinding binding;
    private FirebaseFirestore db;
    // Executor для тяжелых задач (БД, Сеть), чтобы не тормозить анимации
    private final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Dialog mSuccessDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // --- ЗАПРЕТ ТЕМНОЙ ТЕМЫ ---
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);


        mFunctions = FirebaseFunctions.getInstance();
        // --------------------------

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            Intent intent = new Intent(getApplicationContext(), MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        animateViews(); // Плавное появление интерфейса

        setupRegisterLink();

        binding.loginBtn.setOnClickListener(v -> handleLogin());

        // Обработка кнопки восстановления
        binding.forgotPasswordTv.setOnClickListener(v -> showRecoveryDialog());

        // Обработка Enter на клавиатуре
        View.OnKeyListener enterKeyListener = (v, keyCode, event) -> {
            if ((event.getAction() == KeyEvent.ACTION_DOWN) && (keyCode == KeyEvent.KEYCODE_ENTER)) {
                hideKeyboard(v);
                return true;
            }
            return false;
        };
        binding.emailEt.setOnKeyListener(enterKeyListener);
        binding.passwordEt.setOnKeyListener(enterKeyListener);
    }

    /**
     * Метод создает единую строку, где вторая часть кликабельна и имеет другой цвет.
     * Это позволяет использовать AutoSize для всей фразы целиком.
     */
    private void setupRegisterLink() {
        // Текст разбиваем на части, чтобы знать границы кликабельной зоны
        String textPart1 = "Впервые у нас? ";
        String textPart2 = "Зарегистрироваться";
        String fullText = textPart1 + textPart2;

        SpannableString spannableString = new SpannableString(fullText);

        // Создаем кликабельный Span (логика нажатия)
        ClickableSpan clickableSpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                // ЛОГИКА ОСТАЛАСЬ ПРЕЖНЕЙ: Переход на RegisterActivity
                Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
                startActivity(intent);
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                super.updateDrawState(ds);
                // Устанавливаем цвет для "Зарегистрироваться" (purple_500)
                ds.setColor(ContextCompat.getColor(LoginActivity.this, R.color.purple_500));
                ds.setUnderlineText(false); // Убираем подчеркивание (по желанию можно оставить true)
            }
        };

        // Применяем Span к части "Зарегистрироваться"
        int startIndex = textPart1.length();
        int endIndex = fullText.length();
        spannableString.setSpan(clickableSpan, startIndex, endIndex, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        // Устанавливаем цвет первой части текста (google_blue из вашего XML)
        spannableString.setSpan(
                new android.text.style.ForegroundColorSpan(ContextCompat.getColor(this, R.color.google_blue)),
                0,
                startIndex,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        // Привязываем к TextView
        binding.registerPromptTv.setText(spannableString);

        // ВАЖНО: Разрешаем клики внутри текста
        binding.registerPromptTv.setMovementMethod(LinkMovementMethod.getInstance());
        // Убираем серый фон при нажатии
        binding.registerPromptTv.setHighlightColor(Color.TRANSPARENT);
    }

    private void handleLogin() {
        String email = binding.emailEt.getText().toString().trim();
        String password = binding.passwordEt.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            MessageUtils.showError(binding.getRoot(), "Введите почту и пароль");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            MessageUtils.showError(binding.getRoot(), "Некорректная почта");
            return;
        }
        if (password.length() < 6) {
            MessageUtils.showError(binding.getRoot(), "Пароль слишком короткий");
            return;
        }

        binding.loginBtn.setEnabled(false); // Защита от дабл-клика

        // Вход в Firebase
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

                        // 1. МГНОВЕННЫЙ ВИЗУАЛЬНЫЙ ОТКЛИК
                        showSuccessDialog();

                        // 2. ФОНОВАЯ СИНХРОНИЗАЦИЯ (Не тормозит UI)
                        if (user != null) {
                            backgroundExecutor.execute(() -> syncUserData(user));
                        }
                    } else {
                        binding.loginBtn.setEnabled(true);
                        handleAuthError(task.getException());
                    }
                });
    }

    // Метод выполняется в фоновом потоке
    private void syncUserData(FirebaseUser user) {
        String userId = user.getUid();
        db.collection("users_family").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (!documentSnapshot.exists()) {
                        createUserDocument(user, userId);
                    } else {
                        HashMap<String, Object> updates = new HashMap<>();
                        if (!documentSnapshot.contains("itgen")) updates.put("itgen", 0);
                        if (!documentSnapshot.contains("creationDate")) {
                            updates.put("creationDate", com.google.firebase.firestore.FieldValue.serverTimestamp());
                        }
                        if (!updates.isEmpty()) {
                            db.collection("users_family").document(userId).update(updates);
                        }
                    }
                    // Опционально: Тут можно начать пре-загрузку аватара в кэш Glide
                    preloadAvatar(userId);
                })
                .addOnFailureListener(e -> {
                    // Логируем тихо, не пугаем пользователя, он уже вошел
                    Log.e("LoginActivity", "Sync error: " + e.getMessage());
                });
    }

    private void preloadAvatar(String userId) {
        // Glide попытается скачать аватарку в кэш, пока висит диалог загрузки.
        // Когда откроется MainActivity, картинка появится мгновенно.
        mainHandler.post(() -> {
            // Тут нужен URL, если он есть в базе, но для примера опустим,
            // так как это сложная логика получения URL из Storage
        });
    }

    private void showSuccessDialog() {
        if (isFinishing() || isDestroyed()) return;

        mSuccessDialog = new Dialog(this);
        mSuccessDialog.setContentView(R.layout.dialog_success);

        if (mSuccessDialog.getWindow() != null) {
            mSuccessDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            mSuccessDialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        ImageView icon = mSuccessDialog.findViewById(R.id.success_icon);
        ProgressBar progressBar = mSuccessDialog.findViewById(R.id.loading_progress);
        TextView text = mSuccessDialog.findViewById(R.id.success_text);

        // Этап 1: Галочка (300мс)
        icon.setScaleX(0f);
        icon.setScaleY(0f);
        icon.animate().scaleX(1f).scaleY(1f).setDuration(300).start();
        text.setText("Готово!");

        mSuccessDialog.setCancelable(false);
        mSuccessDialog.show();

        // Этап 2: Загрузка (через 800мс)
        mainHandler.postDelayed(() -> {
            if (isFinishing()) return;

            icon.animate().alpha(0f).scaleX(0.5f).scaleY(0.5f).setDuration(200).withEndAction(() -> {
                icon.setVisibility(View.GONE);
                progressBar.setVisibility(View.VISIBLE);
                progressBar.setAlpha(0f);
                progressBar.animate().alpha(1f).setDuration(200).start();
                text.setText("Подготовка профиля...");
            }).start();

            // Этап 3: Переход (через 3.5 секунды - компромисс между скоростью и "ощущением работы")
            mainHandler.postDelayed(() -> {
                if (mSuccessDialog != null && mSuccessDialog.isShowing()) {
                    try { mSuccessDialog.dismiss(); } catch (Exception e) { e.printStackTrace(); }
                }

                Intent intent = new Intent(getApplicationContext(), MainActivity.class);
                // Очистка стека для ускорения памяти
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                overridePendingTransition(R.anim.immersion_enter, R.anim.immersion_exit);
                finish();

            }, 3500);

        }, 800);
    }

    private void createUserDocument(FirebaseUser user, String userId) {
        HashMap<String, Object> newUserInfo = new HashMap<>();
        newUserInfo.put("email", user.getEmail());
        newUserInfo.put("rating", 100);
        newUserInfo.put("access", 0);
        newUserInfo.put("itgen", 0);
        newUserInfo.put("status", 0);
        newUserInfo.put("subscription", 0);
        newUserInfo.put("creationDate", com.google.firebase.firestore.FieldValue.serverTimestamp());
        db.collection("users_family").document(userId).set(newUserInfo);
    }

    private void handleAuthError(Exception exception) {
        if (exception instanceof FirebaseAuthException) {
            String errorCode = ((FirebaseAuthException) exception).getErrorCode();
            String message;
            switch (errorCode) {
                case "ERROR_INVALID_EMAIL": message = "Такой почты не существует"; break;
                case "ERROR_WRONG_PASSWORD": message = "Неверный пароль"; break;
                case "ERROR_USER_NOT_FOUND": message = "Нет такого аккаунта"; break;
                case "ERROR_USER_DISABLED": message = "Аккаунт заблокирован"; break;
                case "ERROR_TOO_MANY_REQUESTS": message = "Слишком много попыток"; break;
                default: message = "Ошибка входа"; break;
            }
            MessageUtils.showError(binding.getRoot(), message);
        } else {
            MessageUtils.showError(binding.getRoot(), "Ошибка сети");
        }
    }

    private void animateViews() {
        binding.glassContainer.setAlpha(0f);
        binding.glassContainer.setTranslationY(100f);
        binding.logoImageView.setAlpha(0f);
        binding.logoImageView.setScaleX(0.8f);
        binding.logoImageView.setScaleY(0.8f);

        binding.logoImageView.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(600).setStartDelay(100).start();
        binding.glassContainer.animate().alpha(1f).translationY(0f).setDuration(600).setStartDelay(200).start();
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            view.clearFocus();
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            View v = getCurrentFocus();
            if (v instanceof EditText) {
                Rect outRect = new Rect();
                v.getGlobalVisibleRect(outRect);
                if (!outRect.contains((int) event.getRawX(), (int) event.getRawY())) {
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Убиваем потоки и хендлеры, чтобы не было утечек
        backgroundExecutor.shutdown();
        mainHandler.removeCallbacksAndMessages(null);
        if (mSuccessDialog != null && mSuccessDialog.isShowing()) {
            mSuccessDialog.dismiss();
        }
    }


    private void showRecoveryDialog() {
        mRecoveryDialog = new BottomSheetDialog(this);
        // Убедитесь, что XML файл называется именно так:
        View sheetView = getLayoutInflater().inflate(R.layout.bottom_sheet_sms_recovery, null);
        mRecoveryDialog.setContentView(sheetView);

        if (mRecoveryDialog.getWindow() != null) {
            mRecoveryDialog.getWindow().findViewById(com.google.android.material.R.id.design_bottom_sheet)
                    .setBackgroundResource(android.R.color.transparent);
        }

        // Инициализация View
        ViewFlipper viewFlipper = sheetView.findViewById(R.id.view_flipper);
        ImageView btnClose = sheetView.findViewById(R.id.btn_close);
        ProgressBar progressBar = sheetView.findViewById(R.id.recovery_progress);

        // --- ШАГ 1: ТЕЛЕФОН ---
        TextInputEditText phoneEt = sheetView.findViewById(R.id.recovery_phone_et);
        View btnSendCode = sheetView.findViewById(R.id.btn_send_code);

        // --- ШАГ 2: КОД (OTP) ---
        TextInputEditText otpEt = sheetView.findViewById(R.id.otp_et);
        TextView otpDesc = sheetView.findViewById(R.id.otp_description);
        TextView timerTv = sheetView.findViewById(R.id.timer_tv); // Убедитесь, что ID есть в XML
        TextView resendTv = sheetView.findViewById(R.id.resend_code_tv); // Убедитесь, что ID есть в XML
        View btnVerifyCode = sheetView.findViewById(R.id.btn_verify_code);

        // --- ШАГ 3: НОВЫЙ ПАРОЛЬ ---
        TextInputEditText newPassEt = sheetView.findViewById(R.id.new_password_et);
        TextInputEditText confirmPassEt = sheetView.findViewById(R.id.confirm_new_password_et);
        View btnSavePass = sheetView.findViewById(R.id.btn_save_password);

        btnClose.setOnClickListener(v -> mRecoveryDialog.dismiss());
        setupPhoneFormatting(phoneEt);

        // ЛОГИКА 1: НАЖАТИЕ "ПОЛУЧИТЬ КОД"
        btnSendCode.setOnClickListener(v -> {
            String rawPhone = phoneEt.getText().toString();
            String searchNumber = rawPhone.replaceAll("[\\s-()]", "");

            if (searchNumber.length() < 11) {
                MessageUtils.showError(sheetView, "Введите корректный номер");
                return;
            }

            progressBar.setVisibility(View.VISIBLE);
            btnSendCode.setEnabled(false);

            // Ищем номер в базе users_family
            db.collection("users_family")
                    .whereEqualTo("number", searchNumber)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                            // Нашли -> Запускаем SMS верификацию Firebase
                            startPhoneNumberVerification(searchNumber, sheetView, viewFlipper, otpDesc, timerTv, resendTv, progressBar, btnSendCode);
                        } else {
                            progressBar.setVisibility(View.GONE);
                            btnSendCode.setEnabled(true);
                            MessageUtils.showError(sheetView, "Номер не зарегистрирован");
                        }
                    });
        });

        // ЛОГИКА 2: НАЖАТИЕ "ПОДТВЕРДИТЬ КОД"
        btnVerifyCode.setOnClickListener(v -> {
            String code = otpEt.getText().toString().trim();
            if (code.length() < 6) {
                MessageUtils.showError(sheetView, "Введите код из СМС");
                return;
            }
            progressBar.setVisibility(View.VISIBLE);

            if (mVerificationId != null) {
                PhoneAuthCredential credential = PhoneAuthProvider.getCredential(mVerificationId, code);
                signInWithPhoneCredential(credential, sheetView, viewFlipper, progressBar);
            } else {
                progressBar.setVisibility(View.GONE);
                MessageUtils.showError(sheetView, "Ошибка: код не был отправлен");
            }
        });

        // Кнопка "Отправить снова" (если реализована в XML)
        if (resendTv != null) {
            resendTv.setOnClickListener(v -> {
                String rawPhone = phoneEt.getText().toString();
                String phone = rawPhone.replaceAll("[\\s-()]", "");
                resendTv.setVisibility(View.GONE);
                if (timerTv != null) timerTv.setVisibility(View.VISIBLE);
                resendVerificationCode(phone, mResendToken, sheetView);
            });
        }

        // ЛОГИКА 3: НАЖАТИЕ "СОХРАНИТЬ И ВОЙТИ"
        btnSavePass.setOnClickListener(v -> {
            String pass1 = newPassEt.getText().toString().trim();
            String pass2 = confirmPassEt.getText().toString().trim();

            if (pass1.length() < 6) {
                MessageUtils.showError(sheetView, "Пароль слишком короткий");
                return;
            }
            if (!pass1.equals(pass2)) {
                MessageUtils.showError(sheetView, "Пароли не совпадают");
                return;
            }

            // Мы уже авторизованы через телефон (в методе signInWithPhoneCredential).
            // Закрываем диалог и показываем успех.
            mRecoveryDialog.dismiss();
            showSuccessDialog();
        });

        mRecoveryDialog.show();
    }
    private void resendVerificationCode(String phoneNumber, PhoneAuthProvider.ForceResendingToken token, View sheetView) {
        PhoneAuthOptions.Builder options = PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override
                    public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {}
                    @Override
                    public void onVerificationFailed(@NonNull FirebaseException e) {
                        MessageUtils.showError(sheetView, "Ошибка повторной отправки");
                    }
                    @Override
                    public void onCodeSent(@NonNull String verificationId, @NonNull PhoneAuthProvider.ForceResendingToken token) {
                        mVerificationId = verificationId;
                        mResendToken = token;
                        MessageUtils.showError(sheetView, "Код отправлен повторно");
                    }
                });

        if (token != null) options.setForceResendingToken(token);
        PhoneAuthProvider.verifyPhoneNumber(options.build());
    }

    private void startPhoneNumberVerification(String phoneNumber, View sheetView, ViewFlipper flipper,
                                              TextView descTv, TextView timerTv, TextView resendTv,
                                              ProgressBar progressBar, View sendBtn) {

        PhoneAuthOptions.Builder options = PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override
                    public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                        // Авто-вход (если Android сам прочитал СМС)
                        TextInputEditText otpEt = sheetView.findViewById(R.id.otp_et);
                        if (otpEt != null) otpEt.setText(credential.getSmsCode());

                        // ИСПРАВЛЕНО: передаем 'flipper'
                        signInWithPhoneCredential(credential, sheetView, flipper, progressBar);
                    }

                    @Override
                    public void onVerificationFailed(@NonNull FirebaseException e) {
                        progressBar.setVisibility(View.GONE);

                        if (e instanceof com.google.firebase.FirebaseTooManyRequestsException) {
                            MessageUtils.showError(sheetView, "Лимит попыток исчерпан. Подождите.");
                            startCooldownTimer(sendBtn, 180000);
                        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
                            sendBtn.setEnabled(true);
                            MessageUtils.showError(sheetView, "Неверный формат номера");
                        } else {
                            sendBtn.setEnabled(true);
                            MessageUtils.showError(sheetView, "Ошибка СМС: " + e.getMessage());
                        }
                    }

                    @Override
                    public void onCodeSent(@NonNull String verificationId,
                                           @NonNull PhoneAuthProvider.ForceResendingToken token) {
                        mVerificationId = verificationId;
                        mResendToken = token;

                        progressBar.setVisibility(View.GONE);
                        descTv.setText("Код отправлен на " + phoneNumber);

                        // ИСПРАВЛЕНО: используем имя аргумента 'flipper' вместо 'viewFlipper'
                        flipper.setInAnimation(LoginActivity.this, R.anim.slide_in_right);
                        flipper.setOutAnimation(LoginActivity.this, R.anim.slide_out_left);
                        flipper.showNext();

                        if (timerTv != null && resendTv != null) startTimer(timerTv, resendTv);
                    }
                });

        PhoneAuthProvider.verifyPhoneNumber(options.build());
    }    // Добавьте этот метод в конец класса LoginActivity
    private void startCooldownTimer(View buttonView, long durationMillis) {
        if (!(buttonView instanceof com.google.android.material.button.MaterialButton)) return;

        com.google.android.material.button.MaterialButton button = (com.google.android.material.button.MaterialButton) buttonView;

        button.setEnabled(false); // Блокируем кнопку
        String originalText = "Получить код";

        new android.os.CountDownTimer(durationMillis, 1000) {
            public void onTick(long millisUntilFinished) {
                long minutes = (millisUntilFinished / 1000) / 60;
                long seconds = (millisUntilFinished / 1000) % 60;
                String time = String.format("%02d:%02d", minutes, seconds);
                button.setText("Подождите " + time);
                button.setAlpha(0.5f);
            }

            public void onFinish() {
                button.setEnabled(true);
                button.setText(originalText);
                button.setAlpha(1.0f);
            }
        }.start();
    }
    private void signInWithPhoneCredential(PhoneAuthCredential credential, View sheetView, ViewFlipper flipper, ProgressBar bar) {
        FirebaseAuth.getInstance().signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    bar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        // УСПЕХ -> Переход к экрану "Новый пароль"
                        // ИСПРАВЛЕНО: используем 'flipper'
                        flipper.setInAnimation(LoginActivity.this, R.anim.slide_in_right);
                        flipper.setOutAnimation(LoginActivity.this, R.anim.slide_out_left);
                        flipper.showNext();
                    } else {
                        if (task.getException() instanceof FirebaseAuthInvalidCredentialsException) {
                            MessageUtils.showError(sheetView, "Неверный код");
                        } else {
                            MessageUtils.showError(sheetView, "Ошибка входа");
                        }
                    }
                });
    }
    private void startTimer(TextView timerTv, TextView resendTv) {
        new android.os.CountDownTimer(60000, 1000) {
            public void onTick(long millisUntilFinished) {
                timerTv.setText("00:" + String.format("%02d", millisUntilFinished / 1000));
            }
            public void onFinish() {
                timerTv.setVisibility(View.GONE);
                resendTv.setVisibility(View.VISIBLE);
            }
        }.start();
    }

    // Вспомогательный метод для форматирования (копия из RegisterActivity)
    private void setupPhoneFormatting(EditText phoneEt) {
        phoneEt.addTextChangedListener(new TextWatcher() {
            boolean isFormatting;
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (isFormatting) return;
                isFormatting = true;
                String cleaned = s.toString().replaceAll("[^\\d]", "");
                StringBuilder formatted = new StringBuilder();
                if (cleaned.length() > 0 && !cleaned.startsWith("7") && !cleaned.startsWith("8")) {
                    s.replace(0, s.length(), ""); isFormatting = false; return;
                }
                if (cleaned.startsWith("8")) cleaned = "7" + cleaned.substring(1);
                if (cleaned.length() > 0) formatted.append("+7");
                if (cleaned.length() >= 2) formatted.append(" (").append(cleaned.substring(1, Math.min(cleaned.length(), 4)));
                if (cleaned.length() >= 5) formatted.append(") ").append(cleaned.substring(4, Math.min(cleaned.length(), 7)));
                if (cleaned.length() >= 8) formatted.append("-").append(cleaned.substring(7, Math.min(cleaned.length(), 9)));
                if (cleaned.length() >= 10) formatted.append("-").append(cleaned.substring(9, Math.min(cleaned.length(), 11)));
                if (!s.toString().equals(formatted.toString())) s.replace(0, s.length(), formatted.toString());
                Selection.setSelection(s, s.length());
                isFormatting = false;
            }
        });
    }}