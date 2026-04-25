package com.example.calendarfamely;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;

import java.util.List;
import java.util.Objects;

public class NotificationsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_FAMILY_INVITATION = 1;
    private static final int VIEW_TYPE_GROUP_INVITATION = 2;
    private static final int VIEW_TYPE_DECLINED_RESPONSE = 3;
    private static final int VIEW_TYPE_TICKET = 4; // <-- НОВЫЙ ТИП

    private final List<Notification> notificationList;
    private final InvitationListener listener;

    public interface InvitationListener {
        void onAccept(Notification invitation);
        void onDecline(Notification invitation);
        void onDismiss(Notification notification);
        void onDismissTicket(Notification notification); // <-- Новый метод для удаления тикета из списка
    }

    public NotificationsAdapter(List<Notification> notificationList, InvitationListener listener) {
        this.notificationList = notificationList;
        this.listener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        Notification n = notificationList.get(position);

        // Проверяем типы тикетов
        if ("ticket_in_progress".equals(n.getNotificationType()) || "ticket_done".equals(n.getNotificationType())) {
            return VIEW_TYPE_TICKET;
        }

        if ("declined_response".equals(n.getNotificationType()) || "kick".equals(n.getNotificationType())) {
            return VIEW_TYPE_DECLINED_RESPONSE;
        }

        if (Objects.equals(n.getType(), "group")) {
            return VIEW_TYPE_GROUP_INVITATION;
        }
        return VIEW_TYPE_FAMILY_INVITATION;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());

        if (viewType == VIEW_TYPE_TICKET) {
            // Используем наш новый макет
            View view = inflater.inflate(R.layout.list_item_ticket_notification, parent, false);
            return new TicketViewHolder(view);
        } else if (viewType == VIEW_TYPE_DECLINED_RESPONSE) {
            View view = inflater.inflate(R.layout.list_item_declined_response, parent, false);
            return new DeclinedViewHolder(view);
        } else if (viewType == VIEW_TYPE_GROUP_INVITATION) {
            View view = inflater.inflate(R.layout.list_item_group_invitation, parent, false);
            return new InvitationViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.list_item_invitation, parent, false);
            return new InvitationViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Notification notification = notificationList.get(position);

        if (holder instanceof TicketViewHolder) {
            ((TicketViewHolder) holder).bind(notification, listener);
        } else if (holder instanceof DeclinedViewHolder) {
            ((DeclinedViewHolder) holder).bind(notification, listener);
        } else if (holder instanceof InvitationViewHolder) {
            ((InvitationViewHolder) holder).bind(notification, listener);
        }
    }

    @Override
    public int getItemCount() {
        return notificationList.size();
    }

    // --- VIEW HOLDERS ---

    // ViewHolder для тикетов (НОВЫЙ)
    static class TicketViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvMessage, tvTime;
        MaterialButton btnDismiss;
        View accentView;
        CardView cardIconContainer;
        ImageView ivIcon;

        public TicketViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_notification_title);
            tvMessage = itemView.findViewById(R.id.tv_notification_message);
            tvTime = itemView.findViewById(R.id.tv_notification_time);
            btnDismiss = itemView.findViewById(R.id.btn_dismiss_ticket);
            accentView = itemView.findViewById(R.id.accent_view);
            cardIconContainer = itemView.findViewById(R.id.card_icon_container);
            ivIcon = itemView.findViewById(R.id.iv_icon);
        }

        public void bind(final Notification notification, final InvitationListener listener) {
            tvTitle.setText(notification.getTitle());
            tvMessage.setText(notification.getMessage());
            tvTime.setText(notification.getTime());

            // ▼▼▼ ЛОГИКА ЦВЕТОВ (Желтый / Зеленый) ▼▼▼
            if ("ticket_done".equals(notification.getNotificationType())) {
                // === ЗЕЛЕНЫЙ СТИЛЬ (Тикет выполнен) ===
                // Полоска сбоку
                accentView.setBackgroundColor(Color.parseColor("#4CAF50"));
                // Фон иконки (светло-зеленый)
                cardIconContainer.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
                // Иконка галочки
                ivIcon.setImageResource(R.drawable.ic_check_circle);
                // Цвет самой иконки
                ivIcon.setColorFilter(Color.parseColor("#4CAF50"));

            } else {
                // === ЖЕЛТЫЙ СТИЛЬ (Тикет в работе) ===
                // Полоска сбоку
                accentView.setBackgroundColor(Color.parseColor("#FFB300"));
                // Фон иконки (светло-желтый)
                cardIconContainer.setCardBackgroundColor(Color.parseColor("#FFF8E1"));
                // Иконка "Инфо" (или часов)
                ivIcon.setImageResource(R.drawable.ic_info);
                // Цвет самой иконки
                ivIcon.setColorFilter(Color.parseColor("#FFB300"));
            }
            // ▲▲▲

            btnDismiss.setOnClickListener(v -> listener.onDismissTicket(notification));
        }    }

    static class InvitationViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvMessage, tvTime;
        Button btnAccept, btnDecline;

        public InvitationViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_notification_title);
            tvMessage = itemView.findViewById(R.id.tv_notification_message);
            tvTime = itemView.findViewById(R.id.tv_notification_time);
            btnAccept = itemView.findViewById(R.id.btn_accept);
            btnDecline = itemView.findViewById(R.id.btn_decline);
        }

        public void bind(final Notification notification, final InvitationListener listener) {
            tvTitle.setText(notification.getTitle());
            tvMessage.setText(notification.getMessage());
            tvTime.setText(notification.getTime());
            btnAccept.setOnClickListener(v -> listener.onAccept(notification));
            btnDecline.setOnClickListener(v -> listener.onDecline(notification));
        }
    }

    static class DeclinedViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvMessage, tvTime;
        Button btnDismiss;

        public DeclinedViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_notification_title);
            tvMessage = itemView.findViewById(R.id.tv_notification_message);
            tvTime = itemView.findViewById(R.id.tv_notification_time);
            btnDismiss = itemView.findViewById(R.id.btn_dismiss);
        }

        public void bind(final Notification notification, final InvitationListener listener) {
            tvTitle.setText(notification.getTitle());
            tvMessage.setText(notification.getMessage());
            tvTime.setText(notification.getTime());
            btnDismiss.setOnClickListener(v -> listener.onDismiss(notification));
        }
    }
}