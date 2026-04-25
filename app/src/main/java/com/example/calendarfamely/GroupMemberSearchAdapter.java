package com.example.calendarfamely;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import com.example.calendarfamely.databinding.ItemUserSearchResultBinding;
import java.util.List;

public class GroupMemberSearchAdapter extends RecyclerView.Adapter<GroupMemberSearchAdapter.UserViewHolder> {

    public interface OnInviteUserListener {
        void onInviteUser(SearchedUser user);
    }

    private final List<SearchedUser> userList;
    private final List<String> pendingInviteIds;
    private final OnInviteUserListener listener;

    public GroupMemberSearchAdapter(List<SearchedUser> userList, List<String> pendingInviteIds, OnInviteUserListener listener) {
        this.userList = userList;
        this.pendingInviteIds = pendingInviteIds;
        this.listener = listener;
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
        holder.bind(user, listener, pendingInviteIds);
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        private final ItemUserSearchResultBinding binding;

        public UserViewHolder(@NonNull ItemUserSearchResultBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(final SearchedUser user, final OnInviteUserListener listener, final List<String> pendingInviteIds) {
            binding.tvUsername.setText(user.getDisplayName());
            binding.tvUserPhone.setText(user.getDisplayPhone());

            // --- ЛОГИКА ОТОБРАЖЕНИЯ СТАТУСОВ ---

            // 1. УЖЕ В ГРУППЕ
            if (user.isAlreadyMember()) {
                setupBadge(true, "Участник", "#4CAF50"); // Зеленый
                setButtonState(false, "В группе", 0, null);
            }
            // 2. УЖЕ ОТПРАВЛЕНО
            else if (user.getUserId() != null && pendingInviteIds.contains(user.getUserId())) {
                setupBadge(true, "В приложении", "#4A90E2");
                setButtonState(false, "Отправлено", 0, null);
            }
            // 3. ЗАРЕГИСТРИРОВАН (МОЖНО ПРИГЛАСИТЬ)
            else if (user.isRegistered()) {
                setupBadge(true, "В приложении", "#4A90E2"); // Синий
                setButtonState(true, "Пригласить", R.drawable.ic_plus, v -> {
                    listener.onInviteUser(user);
                    setButtonState(false, "Отправка...", 0, null);
                });
            }
            // 4. НЕ ЗАРЕГИСТРИРОВАН (МОЖНО ПОДЕЛИТЬСЯ)
            else {
                setupBadge(true, "Нет в приложении", "#808080"); // Серый
                setButtonState(true, "Поделиться", R.drawable.ic_share, v -> {
                    shareApp(itemView.getContext());
                });
            }

            loadAvatar(user.getPhotoUrl());
        }

        private void setupBadge(boolean visible, String text, String colorHex) {
            binding.tvStatusBadge.setVisibility(visible ? View.VISIBLE : View.GONE);
            binding.tvStatusBadge.setText(text);
            try {
                // Если ты используешь chip_background_registered, то tint нужно применять к фону
                // Либо просто менять цвет текста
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
                String shareMessage = "Привет! Давай планировать дела вместе в CalendarFamily. Скачивай приложение:\n\n";
                shareMessage = shareMessage + "https://play.google.com/store/apps/details?id=" + context.getPackageName();
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);
                context.startActivity(Intent.createChooser(shareIntent, "Поделиться через"));
            } catch(Exception e) {
                // Ignore
            }
        }

        private void loadAvatar(String photoUrl) {
            Glide.with(itemView.getContext())
                    .load(photoUrl)
                    .placeholder(R.drawable.ic_avatar_placeholder)
                    .error(R.drawable.ic_avatar_placeholder)
                    .apply(RequestOptions.circleCropTransform())
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .into(binding.ivUserAvatar);
        }
    }
}