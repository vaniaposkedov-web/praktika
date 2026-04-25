package com.example.calendarfamely;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import com.example.calendarfamely.databinding.ItemUserSearchResultBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserSearchAdapter extends RecyclerView.Adapter<UserSearchAdapter.UserViewHolder> {

    private final List<SearchedUser> userList;
    private final String inviterName;
    private final String familyId;
    // Список ID пользователей, которым уже отправлено приглашение (для блокировки кнопки)
    private final List<String> pendingInviteIds;

    public UserSearchAdapter(List<SearchedUser> userList, List<String> pendingInviteIds, String inviterName, String familyId) {
        this.userList = userList;
        this.pendingInviteIds = pendingInviteIds;
        this.inviterName = inviterName;
        this.familyId = familyId;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemUserSearchResultBinding binding = ItemUserSearchResultBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new UserViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        SearchedUser user = userList.get(position);
        holder.bind(user, inviterName, familyId, pendingInviteIds);
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    public void clearUsers() {
        userList.clear();
        notifyDataSetChanged();
    }

    // Вспомогательный метод для обновления списка целиком
// В файле UserSearchAdapter.java

    public void setUsers(List<SearchedUser> newUsers) {
        // Если передан тот же самый список, который уже внутри, ничего не делаем,
        // чтобы избежать случайной очистки данных.
        if (newUsers == this.userList) {
            notifyDataSetChanged();
            return;
        }

        // Очищаем текущий список адаптера
        this.userList.clear();

        // Если новые данные есть, добавляем их копию
        if (newUsers != null) {
            this.userList.addAll(newUsers);
        }

        // Уведомляем RecyclerView об изменениях
        notifyDataSetChanged();
    }
    static class UserViewHolder extends RecyclerView.ViewHolder {
        private final ItemUserSearchResultBinding binding;
        private final FirebaseFirestore db = FirebaseFirestore.getInstance();
        private final String inviterId;

        public UserViewHolder(@NonNull ItemUserSearchResultBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                inviterId = FirebaseAuth.getInstance().getCurrentUser().getUid();
            } else {
                inviterId = "";
            }
        }

        void bind(SearchedUser user, String inviterName, String familyId, List<String> pendingInviteIds) {
            binding.tvUsername.setText(user.getDisplayName());
            binding.tvUserPhone.setText(user.getDisplayPhone());

            // --- ЛОГИКА ОТОБРАЖЕНИЯ ---

            // 1. УЖЕ ОТПРАВЛЕНО (Пользователь в приложении, приглашение висит)
            if (user.getUserId() != null && pendingInviteIds.contains(user.getUserId())) {
                // ИЗМЕНЕНИЕ: Цвет текста "#FFFFFF" (Белый)
                setupBadge(true, "В приложении", "#FFFFFF");
                setButtonState(false, "Отправлено", 0, null);
            }
            // 2. ЗАРЕГИСТРИРОВАН -> ПРИГЛАСИТЬ (Пользователь в приложении)
            else if (user.isRegistered()) {
                // ИЗМЕНЕНИЕ: Цвет текста "#FFFFFF" (Белый)
                setupBadge(true, "В приложении", "#FFFFFF");
                setButtonState(true, "Пригласить", R.drawable.ic_plus, v -> {
                    setButtonState(false, "Отправка...", 0, null);
                    sendInvitation(user, inviterName, familyId, pendingInviteIds);
                });
            }
            // 3. НЕ ЗАРЕГИСТРИРОВАН -> ПОДЕЛИТЬСЯ (Нет в приложении)
            else {
                // ИЗМЕНЕНИЕ: Цвет текста "#FF0000" (Красный)
                setupBadge(true, "Нет в приложении", "#242D45");
                setButtonState(true, "Поделиться", R.drawable.ic_share, v -> {
                    shareApp(itemView.getContext());
                });
            }

            // Загрузка фото (без изменений)
            Glide.with(itemView.getContext())
                    .load(user.getPhotoUrl())
                    .placeholder(R.drawable.ic_avatar_placeholder)
                    .error(R.drawable.ic_avatar_placeholder)
                    .apply(RequestOptions.circleCropTransform())
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .into(binding.ivUserAvatar);
        }
        private void setupBadge(boolean visible, String text, String colorHex) {
            binding.tvStatusBadge.setVisibility(visible ? View.VISIBLE : View.GONE);
            binding.tvStatusBadge.setText(text);
            try {
                binding.tvStatusBadge.setTextColor(Color.parseColor(colorHex));
            } catch (Exception ignored) {}
        }

        private void setButtonState(boolean enabled, String text, int iconRes, View.OnClickListener clickListener) {
            binding.btnActionUser.setEnabled(enabled);
            binding.btnActionUser.setText(text);
            if (iconRes != 0) binding.btnActionUser.setIconResource(iconRes);
            else binding.btnActionUser.setIcon(null);

            binding.btnActionUser.setOnClickListener(clickListener);
            binding.btnActionUser.setAlpha(enabled ? 1.0f : 0.6f);
        }

        private void shareApp(Context context) {
            try {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_SUBJECT, "CalendarFamily");
                String shareMessage = "Привет! Давай планировать учебу и расписание вместе в Студенческом календаре. Скачивай:\n\n";
                shareMessage = shareMessage + "https://play.google.com/store/apps/details?id=" + context.getPackageName();
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);
                context.startActivity(Intent.createChooser(shareIntent, "Поделиться через"));
            } catch(Exception e) {
                Toast.makeText(context, "Не удалось открыть меню 'Поделиться'", Toast.LENGTH_SHORT).show();
            }
        }

        private void sendInvitation(SearchedUser invitee, String inviterName, String familyId, List<String> pendingInviteIds) {
            if (inviterId.isEmpty()) return;

            Map<String, Object> invitation = new HashMap<>();
            invitation.put("inviterId", inviterId);
            invitation.put("inviterName", inviterName);
            invitation.put("inviteeId", invitee.getUserId());
            invitation.put("familyId", familyId);
            invitation.put("status", "pending");
            invitation.put("type", "family"); // ВАЖНО: Тип family
            invitation.put("timestamp", FieldValue.serverTimestamp());

            db.collection("invitations").add(invitation)
                    .addOnSuccessListener(documentReference -> {
                        Toast.makeText(itemView.getContext(), "Приглашение отправлено", Toast.LENGTH_SHORT).show();
                        binding.btnActionUser.setText("Отправлено");
                        binding.btnActionUser.setIcon(null);
                        // Добавляем в локальный список, чтобы при прокрутке статус сохранялся
                        if (invitee.getUserId() != null) {
                            pendingInviteIds.add(invitee.getUserId());
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(itemView.getContext(), "Ошибка: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        setButtonState(true, "Пригласить", R.drawable.ic_plus, v -> sendInvitation(invitee, inviterName, familyId, pendingInviteIds));
                    });
        }
    }
}