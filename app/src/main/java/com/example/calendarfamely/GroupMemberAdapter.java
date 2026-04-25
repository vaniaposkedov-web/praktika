package com.example.calendarfamely;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.List;
import java.util.Map;

public class GroupMemberAdapter extends RecyclerView.Adapter<GroupMemberAdapter.MemberViewHolder> {

    public interface OnMemberInteractionListener {
        void onGrantAdminClicked(String userId, String userName);
        void onKickMemberClicked(String userId, String userName);
    }

    private final List<Map<String, Object>> members;
    private final Context context;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final OnMemberInteractionListener listener;
    private final boolean isCurrentUserAdmin;

    public GroupMemberAdapter(List<Map<String, Object>> members, Context context, boolean isCurrentUserAdmin, OnMemberInteractionListener listener) {
        this.members = members;
        this.context = context;
        this.isCurrentUserAdmin = isCurrentUserAdmin;
        this.listener = listener;
    }

    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group_member, parent, false);
        return new MemberViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position) {
        Map<String, Object> member = members.get(position);
        String userId = (String) member.get("userId");
        String role = (String) member.get("role");

        if (userId != null && !userId.isEmpty()) {
            db.collection("users_family").document(userId).get().addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot != null && documentSnapshot.exists()) {
                    String username = documentSnapshot.getString("username");
                    String photoUrl = documentSnapshot.getString("photoUrl");
                    String phone = documentSnapshot.getString("number");

                    holder.bind(username, photoUrl, phone, role,
                            v -> listener.onGrantAdminClicked(userId, username),
                            v -> listener.onKickMemberClicked(userId, username)
                    );
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return members != null ? members.size() : 0;
    }

    class MemberViewHolder extends RecyclerView.ViewHolder {
        ImageView ivMemberAvatar, ivExpandArrow;
        TextView tvMemberName, tvMemberPhone;
        LinearLayout expandedView;
        MaterialButton btnGrantRights;
        ImageButton btnKickMember;

        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);
            ivMemberAvatar = itemView.findViewById(R.id.iv_member_avatar);
            tvMemberName = itemView.findViewById(R.id.tv_member_name);
            ivExpandArrow = itemView.findViewById(R.id.iv_expand_member_arrow);
            expandedView = itemView.findViewById(R.id.expanded_member_view);
            tvMemberPhone = itemView.findViewById(R.id.tv_member_phone);
            btnGrantRights = itemView.findViewById(R.id.btn_grant_rights);
            btnKickMember = itemView.findViewById(R.id.btn_kick_member);
        }

        void bind(String username, String photoUrl, String phone, String role,
                  View.OnClickListener grantRightsListener, View.OnClickListener kickMemberListener) {
            tvMemberName.setText(username);
            tvMemberPhone.setText(phone != null ? phone : "Номер не указан");

            loadAvatar(photoUrl);

            if (isCurrentUserAdmin && !"admin".equals(role)) {
                btnGrantRights.setVisibility(View.VISIBLE);
                btnGrantRights.setOnClickListener(grantRightsListener);
                btnKickMember.setVisibility(View.VISIBLE);
                btnKickMember.setOnClickListener(kickMemberListener);
            } else {
                btnGrantRights.setVisibility(View.GONE);
                btnKickMember.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> toggleExpansion());
        }

        private void toggleExpansion() {
            boolean isExpanded = expandedView.getVisibility() == View.VISIBLE;
            expandedView.setVisibility(isExpanded ? View.GONE : View.VISIBLE);
            ivExpandArrow.animate().rotation(isExpanded ? 0f : 180f).setDuration(300).start();
        }

        // ... остальной код

        private void loadAvatar(String photoUrl) {
            RequestOptions options = new RequestOptions()
                    .circleCrop()
                    // ЗАМЕНИТЕ СТАРУЮ ЗАГЛУШКУ ЗДЕСЬ
                    .placeholder(R.drawable.utka_avatar) // Было: R.drawable.ic_avatar_placeholder
                    .error(R.drawable.utka_avatar);      // Было: R.drawable.ic_avatar_placeholder

            Glide.with(context)
                    .load(photoUrl)
                    .apply(options)
                    .into(ivMemberAvatar);
        }
    }
}