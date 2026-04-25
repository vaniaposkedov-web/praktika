package com.example.calendarfamely;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AdminTicketsAdapter extends RecyclerView.Adapter<AdminTicketsAdapter.TicketViewHolder> {

    private List<Ticket> tickets = new ArrayList<>();
    private final OnTicketClickListener listener;

    public interface OnTicketClickListener {
        void onTicketClick(Ticket ticket);
    }

    public AdminTicketsAdapter(OnTicketClickListener listener) {
        this.listener = listener;
    }

    public void setTickets(List<Ticket> tickets) {
        this.tickets = tickets;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TicketViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_ticket, parent, false);
        return new TicketViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TicketViewHolder holder, int position) {
        Ticket ticket = tickets.get(position);
        holder.bind(ticket, listener);
    }

    @Override
    public int getItemCount() {
        return tickets.size();
    }

    static class TicketViewHolder extends RecyclerView.ViewHolder {
        TextView tvUsername, tvDate, tvMessage, tvStatus;

        public TicketViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUsername = itemView.findViewById(R.id.tv_ticket_username);
            tvDate = itemView.findViewById(R.id.tv_ticket_date);
            tvMessage = itemView.findViewById(R.id.tv_ticket_message_preview);
            tvStatus = itemView.findViewById(R.id.tv_ticket_status);
        }

        public void bind(Ticket ticket, OnTicketClickListener listener) {
            tvUsername.setText(ticket.getUsername() != null ? ticket.getUsername() : "Аноним");
            tvMessage.setText(ticket.getMessage());

            if (ticket.getTimestamp() != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd MMM HH:mm", Locale.getDefault());
                tvDate.setText(sdf.format(ticket.getTimestamp().toDate()));
            }

            // Логика статусов
            String status = ticket.getStatus() != null ? ticket.getStatus() : "new";
            switch (status) {
                case "new":
                    tvStatus.setText("НОВЫЙ");
                    tvStatus.getBackground().setTint(Color.parseColor("#FF5252")); // Красный
                    break;
                case "in_progress":
                    tvStatus.setText("В РАБОТЕ");
                    tvStatus.getBackground().setTint(Color.parseColor("#FFB300")); // Желтый
                    break;
                case "done":
                    tvStatus.setText("РЕШЕНО");
                    tvStatus.getBackground().setTint(Color.parseColor("#4CAF50")); // Зеленый
                    break;
            }

            itemView.setOnClickListener(v -> listener.onTicketClick(ticket));
        }
    }
}