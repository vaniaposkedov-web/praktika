package com.example.calendarfamely;

import android.app.ActivityOptions;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.Selection;
import android.text.TextWatcher;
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
import android.widget.Toast;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.net.Uri;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.calendarfamely.databinding.ActivityRegisterBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;

public class RegisterActivity extends AppCompatActivity {

    private static final String TAG = "RegisterActivity";
    private ActivityRegisterBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private boolean isFormatting;

    // ПЕРЕМЕННЫЕ ДЛЯ ПРЕДОТВРАЩЕНИЯ УТЕЧЕК
    private Handler mHandler;
    private Runnable mRunnableStep2;
    private Runnable mRunnableStep3;
    private Dialog mSuccessDialog;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        mHandler = new Handler(Looper.getMainLooper());

        if (mAuth.getCurrentUser() != null) {
            Intent intent = new Intent(getApplicationContext(), MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
            return;
        }

        animateViews();

        // Инициализация кликабельного текста политики конфиденциальности
        setupPrivacyPolicyText();

        // Форматирование номера телефона
        binding.numberEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { if (isFormatting) return; }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { if (isFormatting) return; }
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

        // Кнопка регистрации
        binding.signUpBtn.setOnClickListener(v -> {
            String email = binding.emailEt.getText().toString().trim();
            String password = binding.passwordEt.getText().toString().trim();
            String username = binding.usernameEt.getText().toString().trim();
            String rawNumber = binding.numberEt.getText().toString().trim();
            String number = rawNumber.replaceAll("[\\s-()]+", "");

            if (!isNetworkConnected()) {
                MessageUtils.showError(binding.getRoot(), "Нет интернета");
                return;
            }

            // ПРОВЕРКА ЧЕКБОКСА (НОВОЕ)
            if (!binding.policyCheckbox.isChecked()) {
                MessageUtils.showError(binding.getRoot(), "Примите условия использования");
                return;
            }

            if (email.isEmpty() || password.isEmpty() || username.isEmpty() || number.isEmpty()) {
                MessageUtils.showError(binding.getRoot(), "Заполните все поля");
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

            String confirmPassword = binding.confirmPasswordEt.getText().toString().trim();
            if (!password.equals(confirmPassword)) {
                MessageUtils.showError(binding.getRoot(), "Пароли не совпадают");
                return;
            }

            // Блокируем кнопку, чтобы не нажимали дважды
            binding.signUpBtn.setEnabled(false);

            checkUserByNumber(number, exists -> {
                if (exists) {
                    binding.signUpBtn.setEnabled(true);
                    MessageUtils.showError(binding.getRoot(), "Этот номер уже занят");
                } else {
                    mAuth.createUserWithEmailAndPassword(email, password)
                            .addOnCompleteListener(task -> {
                                if (task.isSuccessful()) {
                                    FirebaseUser firebaseUser = mAuth.getCurrentUser();
                                    if (firebaseUser != null) {
                                        uploadDefaultAvatar(firebaseUser, avatarBase64 -> {
                                            HashMap<String, Object> firestoreUserInfo = new HashMap<>();
                                            firestoreUserInfo.put("email", email);
                                            firestoreUserInfo.put("username", username);
                                            firestoreUserInfo.put("number", number);
                                            firestoreUserInfo.put("photoUrl", avatarBase64);
                                            firestoreUserInfo.put("creationDate", FieldValue.serverTimestamp());

                                            db.collection("users_family").document(firebaseUser.getUid())
                                                    .set(firestoreUserInfo)
                                                    .addOnSuccessListener(aVoid -> {
                                                        createTestRegistrationRecord(firebaseUser.getUid(), email, username);
                                                        showSuccessDialog();
                                                    })
                                                    .addOnFailureListener(e -> {
                                                        binding.signUpBtn.setEnabled(true);
                                                        Log.e(TAG, "Ошибка записи", e);
                                                        MessageUtils.showError(binding.getRoot(), "Ошибка сохранения данных");
                                                    });
                                        });
                                    }
                                } else {
                                    binding.signUpBtn.setEnabled(true);
                                    if (task.getException() instanceof FirebaseAuthException) {
                                        String errorCode = ((FirebaseAuthException) task.getException()).getErrorCode();
                                        String message;
                                        switch (errorCode) {
                                            case "ERROR_WEAK_PASSWORD":
                                                message = "Пароль слишком простой";
                                                break;
                                            case "ERROR_INVALID_EMAIL":
                                                message = "Некорректная почта";
                                                break;
                                            case "ERROR_EMAIL_ALREADY_IN_USE":
                                                message = "Почта уже занята";
                                                break;
                                            default:
                                                message = "Ошибка регистрации";
                                                break;
                                        }
                                        MessageUtils.showError(binding.getRoot(), message);
                                    } else {
                                        MessageUtils.showError(binding.getRoot(), "Ошибка сети");
                                    }
                                }
                            });
                }
            });
        });

        // Переход на вход
        binding.loginBtn.setOnClickListener(v -> {
            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
            ActivityOptions options = ActivityOptions.makeSceneTransitionAnimation(
                    RegisterActivity.this,
                    android.util.Pair.create(binding.logoImageView, "logo_transition")
            );
            startActivity(intent, options.toBundle());
        });

        // Enter на клавиатуре
        View.OnKeyListener enterKeyListener = (v, keyCode, event) -> {
            if ((event.getAction() == KeyEvent.ACTION_DOWN) && (keyCode == KeyEvent.KEYCODE_ENTER)) {
                hideKeyboard(v);
                return true;
            }
            return false;
        };
        binding.passwordEt.setOnKeyListener(enterKeyListener);
        binding.confirmPasswordEt.setOnKeyListener(enterKeyListener);
        binding.usernameEt.setOnKeyListener(enterKeyListener);
        binding.numberEt.setOnKeyListener(enterKeyListener);
    }

    private void setupPrivacyPolicyText() {
        String baseText = "Я соглашаюсь с Правилами использования и Политикой конфиденциальности";
        String termsWord = "Правилами использования";
        String privacyWord = "Политикой конфиденциальности";

        SpannableString ss = new SpannableString(baseText);

        ClickableSpan termsSpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                // Вставьте сюда ссылку на ваши Правила (EULA)
                openUrl("https://docs.google.com/document/d/ВАША_ССЫЛКА_НА_ПРАВИЛА");
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                super.updateDrawState(ds);
                ds.setColor(ContextCompat.getColor(RegisterActivity.this, R.color.google_blue));
                ds.setUnderlineText(true);
            }
        };

        ClickableSpan privacySpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                // Вставьте сюда ссылку на Политику (Privacy Policy)
                openUrl("https://docs.google.com/document/d/ВАША_ССЫЛКА_НА_ПОЛИТИКУ");
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                super.updateDrawState(ds);
                ds.setColor(ContextCompat.getColor(RegisterActivity.this, R.color.google_blue));
                ds.setUnderlineText(true);
            }
        };

        int termsStart = baseText.indexOf(termsWord);
        int privacyStart = baseText.indexOf(privacyWord);

        if (termsStart != -1) {
            ss.setSpan(termsSpan, termsStart, termsStart + termsWord.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (privacyStart != -1) {
            ss.setSpan(privacySpan, privacyStart, privacyStart + privacyWord.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        binding.policyTextTv.setText(ss);
        binding.policyTextTv.setMovementMethod(LinkMovementMethod.getInstance());
        binding.policyTextTv.setHighlightColor(Color.TRANSPARENT);
    }

    private void openUrl(String url) {
        try {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(browserIntent);
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show();
        }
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

        // Этап 1: Галочка
        icon.setScaleX(0f);
        icon.setScaleY(0f);
        icon.animate().scaleX(1f).scaleY(1f).setDuration(300).start();
        text.setText("Регистрация успешна!");

        mSuccessDialog.setCancelable(false);
        mSuccessDialog.show();

        // --- ИНИЦИАЛИЗАЦИЯ RUNNABLES (чтобы можно было отменить) ---

        // Этап 2: Через 1 секунду -> Загрузка
        mRunnableStep2 = () -> {
            if (isFinishing() || isDestroyed()) return;
            icon.animate().alpha(0f).scaleX(0.5f).scaleY(0.5f).setDuration(200).withEndAction(() -> {
                icon.setVisibility(View.GONE);
                progressBar.setVisibility(View.VISIBLE);
                progressBar.setAlpha(0f);
                progressBar.animate().alpha(1f).setDuration(200).start();
                text.setText("Создание профиля...");
            }).start();
        };

        // Этап 3: Через 4 секунды -> Переход
        mRunnableStep3 = () -> {
            if (mSuccessDialog != null && mSuccessDialog.isShowing()) {
                try {
                    mSuccessDialog.dismiss();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            Intent intent = new Intent(getApplicationContext(), MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            overridePendingTransition(R.anim.immersion_enter, R.anim.immersion_exit);
            finish();
        };

        // Запуск таймеров
        mHandler.postDelayed(mRunnableStep2, 1000);
        mHandler.postDelayed(mRunnableStep3, 4000); // 4 секунды как просили
    }

    // --- БЕЗОПАСНАЯ РАБОТА С BITMAP ---
    // Этот метод предотвращает вылеты, если аватарка - это VectorDrawable (XML)
    private void uploadDefaultAvatar(FirebaseUser user, OnAvatarUploadCompleteListener listener) {
        // Безопасное получение Bitmap
        Bitmap bitmap = getBitmapFromVectorDrawable(this, R.drawable.utka_avatar);

        if (bitmap != null) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos);
            byte[] data = baos.toByteArray();
            listener.onComplete("data:image/png;base64," + Base64.encodeToString(data, Base64.NO_WRAP));
        } else {
            // Если не удалось загрузить картинку, просто продолжаем без неё
            listener.onComplete("");
        }
    }

    private void createTestRegistrationRecord(String uid, String email, String username) {
        HashMap<String, Object> payload = new HashMap<>();
        payload.put("uid", uid);
        payload.put("email", email);
        payload.put("username", username);
        payload.put("createdAt", FieldValue.serverTimestamp());
        payload.put("source", "android_register_flow");

        db.collection("registration_tests")
                .document(uid)
                .set(payload)
                .addOnFailureListener(e -> Log.w(TAG, "Test registration record write failed", e));
    }

    // Хелпер для конвертации любого Drawable в Bitmap
    public static Bitmap getBitmapFromVectorDrawable(Context context, int drawableId) {
        Drawable drawable = ContextCompat.getDrawable(context, drawableId);
        if (drawable == null) return null;

        if (drawable instanceof BitmapDrawable) {
            return ((BitmapDrawable) drawable).getBitmap();
        }

        // Если это Vector или другой тип
        int width = drawable.getIntrinsicWidth() > 0 ? drawable.getIntrinsicWidth() : 500;
        int height = drawable.getIntrinsicHeight() > 0 ? drawable.getIntrinsicHeight() : 500;

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
        drawable.draw(canvas);

        return bitmap;
    }

    // --- ПРЕДОТВРАЩЕНИЕ УТЕЧЕК ПАМЯТИ ---
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 1. Останавливаем все таймеры
        if (mHandler != null) {
            if (mRunnableStep2 != null) mHandler.removeCallbacks(mRunnableStep2);
            if (mRunnableStep3 != null) mHandler.removeCallbacks(mRunnableStep3);
        }
        // 2. Закрываем диалог, чтобы не было WindowLeaked
        if (mSuccessDialog != null && mSuccessDialog.isShowing()) {
            mSuccessDialog.dismiss();
        }
    }

    private void animateViews() {
        binding.glassContainer.setAlpha(0f);
        binding.glassContainer.setTranslationY(100f);
        binding.logoImageView.setAlpha(0f);
        binding.logoImageView.setScaleX(0.8f);
        binding.logoImageView.setScaleY(0.8f);

        binding.logoImageView.animate()
                .alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(800).setStartDelay(200).start();

        binding.glassContainer.animate()
                .alpha(1f).translationY(0f)
                .setDuration(800).setStartDelay(400).start();
    }

    private boolean isNetworkConnected() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkCapabilities capabilities = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return capabilities != null && (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
    }

    private void checkUserByNumber(String number, OnEmailCheckCompleteListener listener) {
        CollectionReference usersRef = db.collection("users_family");
        Query query = usersRef.whereEqualTo("number", number);
        query.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                QuerySnapshot querySnapshot = task.getResult();
                listener.onComplete(querySnapshot != null && !querySnapshot.isEmpty());
            } else {
                listener.onComplete(false);
            }
        });
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            view.clearFocus();
        }
    }

    private interface OnEmailCheckCompleteListener { void onComplete(boolean exists); }
    private interface OnAvatarUploadCompleteListener { void onComplete(String downloadUrl); }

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
}