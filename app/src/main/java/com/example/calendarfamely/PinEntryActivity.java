package com.example.calendarfamely;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.PasswordTransformationMethod;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

public class PinEntryActivity extends AppCompatActivity {

    private EditText[] pinInputs;
    private TextView tvTitle, tvSubtitle;
    private MaterialButton btnConfirm;
    private ProgressBar progressBar;

    private String mode;
    private String familyId;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_entry);

        db = FirebaseFirestore.getInstance();
        mode = getIntent().getStringExtra("MODE");
        familyId = getIntent().getStringExtra("FAMILY_ID");

        initViews();
        setupPinInputs();
        setupUIForMode();

        btnConfirm.setOnClickListener(v -> processPin());
    }

    private void initViews() {
        tvTitle = findViewById(R.id.tv_pin_title);
        tvSubtitle = findViewById(R.id.tv_pin_subtitle);
        btnConfirm = findViewById(R.id.btn_confirm_pin);
        progressBar = findViewById(R.id.progress_bar_pin);

        pinInputs = new EditText[]{
                findViewById(R.id.et_pin_1),
                findViewById(R.id.et_pin_2),
                findViewById(R.id.et_pin_3),
                findViewById(R.id.et_pin_4)
        };
    }

    private void setupUIForMode() {
        if ("create".equals(mode)) {
            tvTitle.setText("Создайте PIN-код");
            tvSubtitle.setText("Этот PIN-код будет использоваться для доступа к настройкам родительского контроля.");
        } else {
            tvTitle.setText("Введите PIN-код");
            tvSubtitle.setText("Подтвердите ваш PIN для доступа к настройкам.");
        }
        pinInputs[0].requestFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(pinInputs[0], InputMethodManager.SHOW_IMPLICIT);
        }
    }

    // --- НАЧАЛО ИЗМЕНЕНИЙ: Полностью переработанная логика ввода PIN ---
    private void setupPinInputs() {
        for (int i = 0; i < pinInputs.length; i++) {
            final int currentIndex = i;
            EditText currentEditText = pinInputs[currentIndex];

            // Слушатель для авто-перехода вперед
            currentEditText.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override
                public void afterTextChanged(Editable s) {
                    if (s.length() == 1 && currentIndex < pinInputs.length - 1) {
                        pinInputs[currentIndex + 1].requestFocus();
                    } else if (s.length() == 1 && currentIndex == pinInputs.length - 1) {
                        // Если это последнее поле, скрываем клавиатуру
                        hideKeyboard();
                    }
                }
            });

            // Слушатель для обработки нажатия "Backspace"
            currentEditText.setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_DEL && event.getAction() == KeyEvent.ACTION_DOWN) {
                    if (currentEditText.length() == 0 && currentIndex > 0) {
                        pinInputs[currentIndex - 1].requestFocus();
                        return true;
                    }
                }
                return false;
            });

            // Слушатель для управления маскированием при смене фокуса
            currentEditText.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) {
                    // Когда поле получает фокус, показываем его содержимое
                    unmaskPin((EditText) v);
                } else {
                    // Когда поле теряет фокус, маскируем его, если оно не пустое
                    if (((EditText) v).length() > 0) {
                        maskPin((EditText) v);
                    }
                }
            });
        }
    }

    private void maskPin(EditText editText) {
        editText.setTransformationMethod(new PinTransformationMethod());
    }

    private void unmaskPin(EditText editText) {
        editText.setTransformationMethod(null);
    }

    // Вспомогательный класс для замены символа на точку
    public static class PinTransformationMethod extends PasswordTransformationMethod {
        @Override
        public CharSequence getTransformation(CharSequence source, View view) {
            return new CharSequence() {
                @Override
                public int length() { return source.length(); }
                @Override
                public char charAt(int index) { return '●'; }
                @Override
                public CharSequence subSequence(int start, int end) {
                    return source.subSequence(start, end);
                }
            };
        }
    }
    // --- КОНЕЦ ИЗМЕНЕНИЙ ---

    private void processPin() {
        // Убедимся, что последнее поле тоже замаскировано перед проверкой
        if (pinInputs[3].length() > 0) {
            maskPin(pinInputs[3]);
        }

        StringBuilder pinBuilder = new StringBuilder();
        for (EditText editText : pinInputs) {
            pinBuilder.append(editText.getText().toString());
        }
        String pin = pinBuilder.toString();

        if (pin.length() != 4) {
            Toast.makeText(this, "Введите 4 цифры", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnConfirm.setEnabled(false);
        String pinHash = hashString(pin);

        if ("create".equals(mode)) {
            savePinToFirestore(pinHash);
        } else {
            verifyPinFromFirestore(pinHash);
        }
    }

    private void savePinToFirestore(String pinHash) {
        db.collection("family_family").document(familyId)
                .update("parentalPinHash", pinHash)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "PIN-код успешно установлен!", Toast.LENGTH_SHORT).show();
                    navigateToParentalControl();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    btnConfirm.setEnabled(true);
                    Toast.makeText(this, "Ошибка сохранения PIN-кода.", Toast.LENGTH_SHORT).show();
                });
    }

    private void verifyPinFromFirestore(String pinHash) {
        db.collection("family_family").document(familyId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists() && pinHash.equals(documentSnapshot.getString("parentalPinHash"))) {
                        Toast.makeText(this, "Доступ разрешен", Toast.LENGTH_SHORT).show();
                        navigateToParentalControl();
                    } else {
                        progressBar.setVisibility(View.GONE);
                        btnConfirm.setEnabled(true);
                        Toast.makeText(this, "Неверный PIN-код", Toast.LENGTH_SHORT).show();
                        clearPinFields();
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    btnConfirm.setEnabled(true);
                    Toast.makeText(this, "Ошибка проверки PIN-кода", Toast.LENGTH_SHORT).show();
                });
    }

// (в PinEntryActivity.java)

    private void navigateToParentalControl() {
        Intent intent = new Intent(this, ParentalControlActivity.class);

        // ▼▼▼ НОВЫЙ БЛОК: Передаем ID семьи ▼▼▼
        // ParentalControlActivity должен знать, какую семью загружать
        if (familyId != null && !familyId.isEmpty()) {
            intent.putExtra("FAMILY_ID", familyId);
        }
        // ▲▲▲ КОНЕЦ ▲▲▲

        startActivity(intent);
        finish();
    }
    private void clearPinFields() {
        for (EditText editText : pinInputs) {
            unmaskPin(editText);
            editText.setText("");
        }
        pinInputs[0].requestFocus();
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        }
    }

    private String hashString(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedhash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(2 * encodedhash.length);
            for (byte b : encodedhash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }
    }
}