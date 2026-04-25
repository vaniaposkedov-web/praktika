package com.example.calendarfamely;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ProfileGroupAdapter extends RecyclerView.Adapter<ProfileGroupAdapter.GroupViewHolder> {

    private final Context context;
    private final List<DocumentSnapshot> groups;
    private final OnGroupClickListener clickListener;

    public interface OnGroupClickListener {
        void onGroupClick(DocumentSnapshot group);
    }

    public ProfileGroupAdapter(Context context, List<DocumentSnapshot> groups, OnGroupClickListener clickListener) {
        this.context = context;
        this.groups = groups;
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public GroupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Мы предполагаем, что макет item_profile_group.xml существует,
        // так как он был упомянут в твоем fragment_profile.xml (tools:listitem)
        View view = LayoutInflater.from(context).inflate(R.layout.item_profile_group, parent, false);
        return new GroupViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position) {
        DocumentSnapshot groupSnapshot = groups.get(position);
        holder.bind(groupSnapshot, clickListener);
    }

    @Override
    public int getItemCount() {
        return groups.size();
    }

    // Метод для обновления списка групп
    public void setGroups(List<DocumentSnapshot> newGroups) {
        groups.clear();
        groups.addAll(newGroups);
        notifyDataSetChanged(); // Для простоты используем notifyDataSetChanged
    }

    // Метод для получения текущего списка групп
    public List<DocumentSnapshot> getGroups() {
        return new ArrayList<>(groups);
    }

    class GroupViewHolder extends RecyclerView.ViewHolder {
        TextView tvGroupName;
        TextView tvMemberCount;
        ImageView ivGroupAvatar;
        MaterialCardView card;

        public GroupViewHolder(@NonNull View itemView) {
            super(itemView);
            tvGroupName = itemView.findViewById(R.id.tv_group_name);
            tvMemberCount = itemView.findViewById(R.id.tv_member_count);
            ivGroupAvatar = itemView.findViewById(R.id.iv_group_avatar);
            card = itemView.findViewById(R.id.card_profile_group_item);
        }

        public void bind(DocumentSnapshot groupSnapshot, OnGroupClickListener listener) {
            String groupName = groupSnapshot.getString("groupName");
            tvGroupName.setText(groupName != null ? groupName : "Без имени");

            List<Map<String, Object>> members = (List<Map<String, Object>>) groupSnapshot.get("members");
            tvMemberCount.setText("Участников: " + (members != null ? members.size() : 0));

            String photoUrl = groupSnapshot.getString("photoUrl");
            Glide.with(context)
                    .load(photoUrl)
                    .placeholder(R.drawable.ic_group)
                    .error(R.drawable.ic_group)
                    .circleCrop()
                    .into(ivGroupAvatar);

            Number colorValue = groupSnapshot.getLong("color");
            if (colorValue != null) {
                card.setCardBackgroundColor(colorValue.intValue());
            } else {
                card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.tab_color_profile));
            }

            itemView.setOnClickListener(v -> listener.onGroupClick(groupSnapshot));
        }
    }
}