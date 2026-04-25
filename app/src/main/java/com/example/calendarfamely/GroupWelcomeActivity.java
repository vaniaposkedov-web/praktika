package com.example.calendarfamely;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.Timestamp; // <--- Убедитесь, что этот импорт есть

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class GroupWelcomeActivity extends AppCompatActivity {

    private TextInputEditText etGroupName;
    private MaterialButton btnCreateGroup;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_group_welcome);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Ошибка: пользователь не авторизован", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        etGroupName = findViewById(R.id.et_group_name);
        btnCreateGroup = findViewById(R.id.btn_create_group);
        progressBar = findViewById(R.id.progress_bar_group_welcome);

        // Изначально делаем кнопку неактивной
        btnCreateGroup.setEnabled(false);

        findViewById(R.id.iv_exit_group_welcome).setOnClickListener(v -> finish());
        btnCreateGroup.setOnClickListener(v -> createGroup(etGroupName.getText().toString().trim()));

        // Добавляем слушатель для поля ввода
        etGroupName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Активируем кнопку, только если в поле есть текст
                btnCreateGroup.setEnabled(s.toString().trim().length() > 0);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void createGroup(String groupName) {
        setLoading(true);
        WriteBatch batch = db.batch();

        String newGroupId = db.collection("groups").document().getId();

        Map<String, Object> groupData = new HashMap<>();
        groupData.put("groupName", groupName);
        groupData.put("creatorId", currentUser.getUid());
        // Добавляем поля из предложенной структуры
        groupData.put("description", ""); // Пустое описание по умолчанию
        groupData.put("photoUrl", ""); // Пустое фото по умолчанию
        groupData.put("color", -29671); // Цвет по умолчанию (приятный синий)
        groupData.put("createdAt", FieldValue.serverTimestamp());

        // Структура для участника
        Map<String, Object> creatorMember = new HashMap<>();
        creatorMember.put("userId", currentUser.getUid());
        creatorMember.put("role", "admin"); // Создатель - всегда админ

        // ================================================================
        // ========= ИЗМЕНЕНИЕ ЗДЕСЬ: заменяем серверное время на клиентское
        // ================================================================
        creatorMember.put("joinedAt", Timestamp.now());

        groupData.put("members", Collections.singletonList(creatorMember));

        batch.set(db.collection("groups").document(newGroupId), groupData);
        batch.update(db.collection("users_family").document(currentUser.getUid()),
                "groupIds", FieldValue.arrayUnion(newGroupId));

        batch.commit().addOnSuccessListener(aVoid -> {
            Toast.makeText(this, "Группа '" + groupName + "' успешно создана!", Toast.LENGTH_SHORT).show();

            // Запускаем новый экран деталей группы
            Intent intent = new Intent(GroupWelcomeActivity.this, GroupDetailsActivity.class);
            intent.putExtra("GROUP_ID", newGroupId);
            startActivity(intent);

            setResult(RESULT_OK);
            finish(); // Закрываем этот экран
        }).addOnFailureListener(e -> {
            setLoading(false);
            Toast.makeText(this, "Ошибка создания группы: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            btnCreateGroup.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            // Активируем кнопку обратно, только если в поле есть текст
            if (etGroupName != null) {
                btnCreateGroup.setEnabled(etGroupName.getText().toString().trim().length() > 0);
            }
        }
    }
}