package com.example.calendarfamely;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.firestore.DocumentReference;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class NotificationsBottomSheetFragment extends BottomSheetDialogFragment implements NotificationsAdapter.InvitationListener {

    public interface OnInvitationAcceptedListener {
        void onGroupInvitationAccepted();
    }

    private RecyclerView rvNotifications;
    private NotificationsAdapter adapter;

    private List<Notification> notificationList = new ArrayList<>();

    // Временные списки
    private List<Notification> incomingList = new ArrayList<>();
    private List<Notification> declinedResponseList = new ArrayList<>();
    private List<Notification> kickList = new ArrayList<>();
    private List<Notification> ticketList = new ArrayList<>(); // <-- СПИСОК ТИКЕТОВ

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private ListenerRegistration incomingListener;
    private ListenerRegistration declinedResponseListener;
    private ListenerRegistration kickListener;
    private ListenerRegistration ticketListener; // <-- СЛУШАТЕЛЬ ТИКЕТОВ

    private OnInvitationAcceptedListener mListener;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (getParentFragment() instanceof OnInvitationAcceptedListener) {
            mListener = (OnInvitationAcceptedListener) getParentFragment();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notifications_bottom_sheet, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        rvNotifications = view.findViewById(R.id.rv_notifications);
        adapter = new NotificationsAdapter(notificationList, this);
        rvNotifications.setAdapter(adapter);

        listenForInvitations();
    }

    private void listenForInvitations() {
        if (mAuth.getCurrentUser() == null) return;
        String currentUserId = mAuth.getCurrentUser().getUid();

        // 1. ВХОДЯЩИЕ (Приглашения)
        Query incomingQuery = db.collection("invitations")
                .whereEqualTo("inviteeId", currentUserId)
                .whereEqualTo("status", "pending");

        incomingListener = incomingQuery.addSnapshotListener((snapshots, e) -> {
            if (e != null) return;
            incomingList.clear();
            if (snapshots != null) {
                for (QueryDocumentSnapshot doc : snapshots) {
                    String type = doc.getString("type");
                    String timeStr = getRelativeTime(doc.getTimestamp("timestamp"));

                    if ("group".equals(type)) {
                        String message = doc.getString("inviterName") + " приглашает в группу '" + doc.getString("groupName") + "'";
                        Notification inv = new Notification(
                                doc.getId(), "Приглашение в группу", message, timeStr,
                                doc.getString("groupId"), doc.getString("groupName"), doc.getString("inviterId")
                        );
                        incomingList.add(inv);
                    } else {
                        String message = doc.getString("inviterName") + " приглашает вас в семью.";
                        Notification inv = new Notification(
                                doc.getId(), "Приглашение в семью", message, timeStr,
                                doc.getString("familyId"), doc.getString("inviterId")
                        );
                        incomingList.add(inv);
                    }
                }
            }
            updateAdapterList();
        });

        // 2. ОТКЛОНЕННЫЕ
        Query declinedQuery = db.collection("invitations")
                .whereEqualTo("inviterId", currentUserId)
                .whereEqualTo("status", "declined");

        declinedResponseListener = declinedQuery.addSnapshotListener((snapshots, e) -> {
            if (e != null) return;
            List<QueryDocumentSnapshot> docs = new ArrayList<>();
            if (snapshots != null) {
                for (QueryDocumentSnapshot doc : snapshots) docs.add(doc);
            }
            processDeclinedInvitations(docs);
        });

        // 3. ИСКЛЮЧЕНИЯ (Kick)
        Query kickQuery = db.collection("invitations")
                .whereEqualTo("recipientId", currentUserId)
                .whereEqualTo("type", "kick_notification");

        kickListener = kickQuery.addSnapshotListener((snapshots, e) -> {
            if (e != null) return;
            kickList.clear();
            if (snapshots != null) {
                for (QueryDocumentSnapshot doc : snapshots) {
                    String timeStr = getRelativeTime(doc.getTimestamp("timestamp"));
                    String message = doc.getString("message");
                    if (message == null) message = "Вас исключили из группы";

                    Notification notif = new Notification(doc.getId(), "Уведомление", message, timeStr);
                    notif.setNotificationType("kick");
                    kickList.add(notif);
                }
            }
            updateAdapterList();
        });

        // ▼▼▼ 4. ТИКЕТЫ (Слушаем только свои тикеты со статусом НЕ 'new') ▼▼▼
        Query ticketQuery = db.collection("tickets")
                .whereEqualTo("uid", currentUserId)
                .whereIn("status", Arrays.asList("in_progress", "done"));

// ... внутри ticketListener ...
        ticketListener = ticketQuery.addSnapshotListener((snapshots, e) -> {
            if (e != null) return;
            ticketList.clear();
            if (snapshots != null) {
                for (QueryDocumentSnapshot doc : snapshots) {
                    String status = doc.getString("status");
                    String timeStr = getRelativeTime(doc.getTimestamp("timestamp"));
                    String originalMessage = doc.getString("message");

                    // Обрезаем длинное сообщение для превью
                    if (originalMessage != null && originalMessage.length() > 60) {
                        originalMessage = originalMessage.substring(0, 60) + "...";
                    }

                    String title;
                    String body;
                    String type;

                    // ▼▼▼ ЛОГИКА ТЕКСТА И ТИПОВ ▼▼▼
                    if ("done".equals(status)) {
                        // ЗЕЛЕНОЕ УВЕДОМЛЕНИЕ
                        title = "Тикет выполнен";
                        body = "Разработчик выполнил ваш запрос: \"" + originalMessage + "\".";
                        type = "ticket_done";
                    } else {
                        // ЖЕЛТОЕ УВЕДОМЛЕНИЕ
                        title = "Тикет в работе";
                        body = "Статус изменен на 'В работе': \"" + originalMessage + "\".";
                        type = "ticket_in_progress";
                    }
                    // ▲▲▲

                    Notification notif = new Notification(doc.getId(), title, body, timeStr);
                    notif.setNotificationType(type);
                    ticketList.add(notif);
                }
            }
            updateAdapterList();
        });
        // ▲▲▲
    }

    private void processDeclinedInvitations(List<QueryDocumentSnapshot> docs) {
        declinedResponseList.clear();
        if (docs.isEmpty()) {
            updateAdapterList();
            return;
        }
        // (Логика обработки осталась прежней, сокращена для краткости)
        final int[] loadedCount = {0};
        final int totalCount = docs.size();
        for (QueryDocumentSnapshot doc : docs) {
            String inviteeId = doc.getString("inviteeId");
            String type = doc.getString("type");
            String groupName = doc.getString("groupName");
            String timeStr = getRelativeTime(doc.getTimestamp("timestamp"));

            if (inviteeId != null) {
                db.collection("users_family").document(inviteeId).get()
                        .addOnSuccessListener(userDoc -> {
                            String userName = userDoc.getString("username");
                            if (userName == null) userName = "Пользователь";
                            String title = "Приглашение отклонено";
                            String message;
                            if ("group".equals(type)) {
                                String gName = (groupName != null) ? groupName : "группу";
                                message = userName + " отклонил приглашение в " + gName;
                            } else {
                                message = userName + " отклонил приглашение в семью";
                            }
                            Notification notif = new Notification(doc.getId(), title, message, timeStr);
                            notif.setNotificationType("declined_response");
                            declinedResponseList.add(notif);
                            loadedCount[0]++;
                            if (loadedCount[0] == totalCount) updateAdapterList();
                        })
                        .addOnFailureListener(err -> {
                            loadedCount[0]++;
                            if (loadedCount[0] == totalCount) updateAdapterList();
                        });
            } else {
                loadedCount[0]++;
                if (loadedCount[0] == totalCount) updateAdapterList();
            }
        }
    }

    private void updateAdapterList() {
        notificationList.clear();
        // Порядок отображения (можно менять):
        notificationList.addAll(ticketList); // Сначала важные тикеты
        notificationList.addAll(incomingList);
        notificationList.addAll(declinedResponseList);
        notificationList.addAll(kickList);
        adapter.notifyDataSetChanged();
    }

    private String getRelativeTime(com.google.firebase.Timestamp timestamp) {
        if (timestamp == null) return "только что";
        Date date = timestamp.toDate();
        long diffInMillis = System.currentTimeMillis() - date.getTime();
        if (diffInMillis < 0) diffInMillis = 0;
        long diffMinutes = TimeUnit.MILLISECONDS.toMinutes(diffInMillis);
        long diffHours = TimeUnit.MILLISECONDS.toHours(diffInMillis);
        long diffDays = TimeUnit.MILLISECONDS.toDays(diffInMillis);

        if (diffMinutes < 1) return "только что";
        else if (diffMinutes < 60) return diffMinutes + "м";
        else if (diffHours < 24) return diffHours + "ч";
        else return diffDays + "д";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (incomingListener != null) incomingListener.remove();
        if (declinedResponseListener != null) declinedResponseListener.remove();
        if (kickListener != null) kickListener.remove();
        if (ticketListener != null) ticketListener.remove(); // <-- ОЧИСТКА
    }

    // --- BUTTONS ---

    @Override
    public void onAccept(Notification invitation) {
        if (mAuth.getCurrentUser() == null) return;
        if ("group".equals(invitation.getType())) acceptGroupInvitation(invitation);
        else acceptFamilyInvitation(invitation);
    }

    @Override
    public void onDecline(Notification invitation) {
        db.collection("invitations").document(invitation.getId()).update("status", "declined")
                .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Отклонено", Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onDismiss(Notification notification) {
        // Удаляем уведомление (инвайты, кики)
        db.collection("invitations").document(notification.getId()).delete();
    }

    // ▼▼▼ ОБРАБОТКА СКРЫТИЯ ТИКЕТА ▼▼▼
    @Override
    public void onDismissTicket(Notification notification) {
        // Логика: мы не удаляем тикет совсем (он нужен для истории),
        // но можем пометить его как "прочитанный" или просто удалить локально из списка,
        // но лучше удалить документ, если он больше не нужен пользователю,
        // ЛИБО (правильнее) добавить поле "isReadByUser: true".
        // Но для простоты сейчас просто удалим, если админ уже ответил.
        // Однако удалять тикет из базы "tickets" нельзя, так как админ потеряет историю.

        // РЕШЕНИЕ: У нас нет флага isRead в базе, поэтому мы просто удаляем его из локального списка,
        // но чтобы он не появился снова при перезагрузке, нужно менять статус в БД.
        // Давай добавим поле "archived_by_user" в БД.

        db.collection("tickets").document(notification.getId())
                .update("status", "archived") // Меняем статус на архивный, чтобы он пропал из выборки (whereIn "in_progress", "done")
                .addOnSuccessListener(a -> {
                    // Он сам исчезнет благодаря слушателю
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Ошибка скрытия", Toast.LENGTH_SHORT).show();
                });
    }
    // ▲▲▲

    private void acceptGroupInvitation(Notification invitation) {
        String currentUserId = mAuth.getCurrentUser().getUid();
        WriteBatch batch = db.batch();
        DocumentReference groupRef = db.collection("groups").document(invitation.getGroupId());
        Map<String, Object> newMember = new HashMap<>();
        newMember.put("userId", currentUserId);
        newMember.put("role", "member");
        newMember.put("joinedAt", com.google.firebase.Timestamp.now());
        batch.update(groupRef, "members", FieldValue.arrayUnion(newMember));
        batch.update(db.collection("users_family").document(currentUserId), "groupIds", FieldValue.arrayUnion(invitation.getGroupId()));
        batch.update(db.collection("invitations").document(invitation.getId()), "status", "accepted");

        batch.commit().addOnSuccessListener(aVoid -> {
            Toast.makeText(getContext(), "Готово!", Toast.LENGTH_SHORT).show();
            if (mListener != null) mListener.onGroupInvitationAccepted();
            dismiss();
        });
    }

    private void acceptFamilyInvitation(Notification invitation) {
        String currentUserId = mAuth.getCurrentUser().getUid();
        WriteBatch batch = db.batch();
        Map<String, Object> newMember = new HashMap<>();
        newMember.put("userId", currentUserId);
        batch.update(db.collection("family_family").document(invitation.getFamilyId()), "members", FieldValue.arrayUnion(newMember));
        batch.update(db.collection("users_family").document(currentUserId), "familyId", invitation.getFamilyId());
        batch.update(db.collection("invitations").document(invitation.getId()), "status", "accepted");

        batch.commit().addOnSuccessListener(aVoid -> {
            Toast.makeText(getContext(), "Готово!", Toast.LENGTH_SHORT).show();
            dismiss();
        });
    }
}