package com.example.calendarfamely;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.List;

public class AdminTicketManagerActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AdminTicketsAdapter adapter;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        setContentView(R.layout.activity_admin_ticket_manager);


        db = FirebaseFirestore.getInstance();
        recyclerView = findViewById(R.id.rv_admin_tickets);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        setupRecyclerView();
        loadTickets();
    }

    private void setupRecyclerView() {
        adapter = new AdminTicketsAdapter(this::showTicketActionDialog);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void loadTickets() {
        // Загружаем все тикеты, сортируем: Сначала новые, потом по дате
        db.collection("tickets")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;

                    List<Ticket> ticketList = new ArrayList<>();
                    if (snapshots != null) {
                        for (DocumentSnapshot doc : snapshots) {
                            Ticket ticket = doc.toObject(Ticket.class);
                            if (ticket != null) {
                                ticket.setId(doc.getId());
                                ticketList.add(ticket);
                            }
                        }
                    }
                    adapter.setTickets(ticketList);
                });
    }

    // --- ГЛАВНОЕ: Диалог работы с тикетом ---
    private void showTicketActionDialog(Ticket ticket) {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme); // Используйте вашу тему
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_admin_ticket_actions, null);
        bottomSheetDialog.setContentView(view);

        // Прозрачный фон для закругления
        if (bottomSheetDialog.getWindow() != null)
            bottomSheetDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        // Инициализация View диалога
        TextView tvUser = view.findViewById(R.id.tv_dialog_user);
        TextView tvMessage = view.findViewById(R.id.tv_dialog_message);
        MaterialButton btnStatusNew = view.findViewById(R.id.btn_status_new);
        MaterialButton btnStatusProgress = view.findViewById(R.id.btn_status_progress);
        MaterialButton btnStatusDone = view.findViewById(R.id.btn_status_done);
        View btnDelete = view.findViewById(R.id.btn_delete_ticket);

        tvUser.setText(ticket.getUsername() + " (" + ticket.getEmail() + ")");
        tvMessage.setText(ticket.getMessage());

        // Логика смены статуса
        View.OnClickListener statusListener = v -> {
            String newStatus = "new";
            if (v.getId() == R.id.btn_status_progress) newStatus = "in_progress";
            else if (v.getId() == R.id.btn_status_done) newStatus = "done";

            updateTicketStatus(ticket.getId(), newStatus);
            bottomSheetDialog.dismiss();
        };

        btnStatusNew.setOnClickListener(statusListener);
        btnStatusProgress.setOnClickListener(statusListener);
        btnStatusDone.setOnClickListener(statusListener);

        // Удаление
        btnDelete.setOnClickListener(v -> {
            deleteTicket(ticket.getId());
            bottomSheetDialog.dismiss();
        });

        bottomSheetDialog.show();
    }

    private void updateTicketStatus(String docId, String status) {
        db.collection("tickets").document(docId).update("status", status)
                .addOnSuccessListener(a -> Toast.makeText(this, "Статус обновлен", Toast.LENGTH_SHORT).show());
    }

    private void deleteTicket(String docId) {
        db.collection("tickets").document(docId).delete()
                .addOnSuccessListener(a -> Toast.makeText(this, "Тикет удален", Toast.LENGTH_SHORT).show());
    }
}