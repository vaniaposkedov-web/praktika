package com.example.calendarfamely.wishmap;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarfamely.R;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WishHistoryActivity extends AppCompatActivity {

    private RecyclerView rvHistory;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private ImageView btnBack;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wish_history);

        rvHistory = findViewById(R.id.rv_wish_history);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tv_empty);
        btnBack = findViewById(R.id.btn_back);

        btnBack.setOnClickListener(v -> finish());

        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        loadHistory();
    }

    private void loadHistory() {
        String userId = FirebaseAuth.getInstance().getUid();
        if (userId == null) return;

        progressBar.setVisibility(View.VISIBLE);

        FirebaseFirestore.getInstance()
                .collection("wish_family")
                .document(userId)
                .collection("archived_goals")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    progressBar.setVisibility(View.GONE);
                    List<ArchivedGoal> goals = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        String title = doc.getString("mainGoalText");
                        Boolean completed = doc.getBoolean("mainGoalCompleted");
                        Timestamp createdAt = doc.getTimestamp("createdAt");

                        // Безопасное получение даты создания
                        String dateStr = "";
                        if (createdAt != null) {
                            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
                            dateStr = sdf.format(createdAt.toDate());
                        }

                        goals.add(new ArchivedGoal(title, completed != null && completed, dateStr));
                    }

                    if (goals.isEmpty()) {
                        tvEmpty.setVisibility(View.VISIBLE);
                    } else {
                        tvEmpty.setVisibility(View.GONE);
                        rvHistory.setAdapter(new HistoryAdapter(goals));
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Ошибка загрузки истории", Toast.LENGTH_SHORT).show();
                });
    }

    // --- Модель данных ---
    private static class ArchivedGoal {
        String title;
        boolean isCompleted;
        String date;

        ArchivedGoal(String title, boolean isCompleted, String date) {
            this.title = title;
            this.isCompleted = isCompleted;
            this.date = date;
        }
    }

    // --- Адаптер ---
    private class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
        private final List<ArchivedGoal> list;

        HistoryAdapter(List<ArchivedGoal> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_wish_history, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ArchivedGoal item = list.get(position);
            holder.tvTitle.setText(item.title);
            holder.tvDate.setText("От " + item.date);

            if (item.isCompleted) {
                holder.tvStatus.setText("Достигнута");
                holder.tvStatus.setTextColor(ContextCompat.getColor(WishHistoryActivity.this, R.color.tab_color_daily));
                holder.ivIcon.setImageResource(R.drawable.ic_star); // Ваша иконка звезды
                holder.ivIcon.setColorFilter(ContextCompat.getColor(WishHistoryActivity.this, R.color.tab_color_daily));
            } else {
                holder.tvStatus.setText("Не завершена");
                holder.tvStatus.setTextColor(0xFF999999); // Серый
                holder.ivIcon.setImageResource(R.drawable.ic_history); // Ваша иконка часов/истории
                holder.ivIcon.setColorFilter(0xFF999999);
            }
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvDate, tvStatus;
            ImageView ivIcon;

            ViewHolder(View v) {
                super(v);
                tvTitle = v.findViewById(R.id.tv_history_title);
                tvDate = v.findViewById(R.id.tv_history_date);
                tvStatus = v.findViewById(R.id.tv_history_status);
                ivIcon = v.findViewById(R.id.iv_history_icon);
            }
        }
    }
}