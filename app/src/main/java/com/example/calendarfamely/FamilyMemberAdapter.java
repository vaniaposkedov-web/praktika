package com.example.calendarfamely;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.lifecycle.LifecycleOwner; // <-- ▼▼▼ НОВЫЙ ИМПОРТ ▼▼▼
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.flexbox.FlexboxLayout;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class FamilyMemberAdapter extends RecyclerView.Adapter<FamilyMemberAdapter.MemberViewHolder> {

    private List<FamilyMember> members = new ArrayList<>();
    private final OnMemberClickListener listener;
    private final String currentUserId;
    private String familyCreatorId;

    // ▼▼▼ НОВЫЕ ПОЛЯ ▼▼▼
    private final SharedViewModel sharedViewModel;
    private final LifecycleOwner lifecycleOwner;
    private boolean isCurrentUserChild = false; // По умолчанию считаем взрослым
    // ▲▲▲ КОНЕЦ НОВЫХ ПОЛЕЙ ▲▲▲

    public interface OnMemberClickListener {
        void onRolesUpdated(FamilyMember member, List<String> newRoles);
        void onRemoveMemberClick(FamilyMember member);
        void onShowCredentialsClick(FamilyMember member);
        void onMemberExpanded(View view);
    }

    // ... (Внутренний класс FamilyMember ... ) ...
    public static class FamilyMember {
        String uid;
        String name;
        String photoUrl;
        String internalRole; // "creator", "adult", "child"
        List<String> displayRoles;
        boolean isExpanded;

        public FamilyMember(String uid, String name, String photoUrl, String internalRole, List<String> displayRoles) {
            this.uid = uid;
            this.name = name;
            this.photoUrl = photoUrl;
            this.internalRole = internalRole;
            this.displayRoles = (displayRoles != null) ? new ArrayList<>(displayRoles) : new ArrayList<>();
            this.isExpanded = false;
        }

        public String getUid() { return uid; }
        public String getName() { return name; }
        public String getPhotoUrl() { return photoUrl; }
        public String getInternalRole() { return internalRole; }
        public List<String> getDisplayRoles() { return displayRoles; }
        public boolean isExpanded() { return isExpanded; }
        public void setExpanded(boolean expanded) { this.isExpanded = expanded; }

        public void setDisplayRoles(List<String> newRoles) {
            this.displayRoles.clear();
            this.displayRoles.addAll(newRoles);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            FamilyMember that = (FamilyMember) o;
            return uid.equals(that.uid);
        }

        @Override
        public int hashCode() {
            return Objects.hash(uid);
        }

        public boolean contentEquals(FamilyMember other) {
            if (other == null) return false;
            return Objects.equals(this.name, other.name) &&
                    Objects.equals(this.photoUrl, other.photoUrl) &&
                    this.isExpanded == other.isExpanded && // Важно для сохранения состояния
                    Objects.equals(this.internalRole, other.internalRole) &&
                    this.displayRoles.equals(other.displayRoles);
        }
    }

    // ▼▼▼ ИЗМЕНЕНИЕ: Новый конструктор ▼▼▼
    public FamilyMemberAdapter(OnMemberClickListener listener, String currentUserId, String familyCreatorId,
                               SharedViewModel sharedViewModel, LifecycleOwner lifecycleOwner) {
        this.listener = listener;
        this.currentUserId = currentUserId;
        this.familyCreatorId = familyCreatorId;
        this.sharedViewModel = sharedViewModel;
        this.lifecycleOwner = lifecycleOwner;

        // Наблюдаем за статусом (ребенок/взрослый)
        // (Требует import androidx.lifecycle.Observer;)
        sharedViewModel.isChildAccount().observe(lifecycleOwner, isChild -> {
            if (isChild != null) {
                this.isCurrentUserChild = isChild;
                // (Примечание: в идеале здесь нужен notifyDataSetChanged(),
                // но Firestore listener и так его вызовет)
            }
        });
    }
    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲


    public void setFamilyCreatorId(String familyCreatorId) {
        this.familyCreatorId = familyCreatorId;
    }

    public void setMembers(List<FamilyMember> newMembers) {
        final FamilyMemberDiffCallback diffCallback = new FamilyMemberDiffCallback(this.members, newMembers);
        final DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(diffCallback);

        this.members.clear();
        this.members.addAll(newMembers);
        diffResult.dispatchUpdatesTo(this);
    }

    public List<FamilyMember> getMembers() {
        return new ArrayList<>(members);
    }

    public int findPositionByUid(String uid) {
        if (uid == null) return -1;
        for (int i = 0; i < members.size(); i++) {
            if (uid.equals(members.get(i).getUid())) {
                return i;
            }
        }
        return -1;
    }

    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_member, parent, false);
        return new MemberViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position) {
        FamilyMember member = members.get(position);
        holder.bind(member, listener, currentUserId, familyCreatorId, this, isCurrentUserChild); // ▼▼▼ Передаем isCurrentUserChild
    }

    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position, @NonNull List<Object> payloads) {
        FamilyMember member = members.get(position);

        if (payloads != null && !payloads.isEmpty()) {
            boolean processed = false;

            if (payloads.contains("EXPAND_TOGGLE")) {
                boolean isCreator = currentUserId.equals(familyCreatorId);

                holder.ivExpandRole.animate().rotation(member.isExpanded() ? 180f : 0f).setDuration(200).start();

                // ▼▼▼ ИЗМЕНЕНИЕ: Логика показа/скрытия ▼▼▼
                if (member.isExpanded()) {
                    if (isCreator) {
                        // Только Создатель видит управление ролями
                        holder.llRoleManagementContainer.setVisibility(View.VISIBLE);
                        holder.populateCurrentRoles(holder.cgTargetRoles, member, listener);
                        holder.populateAvailableRoles(holder.flexRoleSourceCards, member, listener);
                    } else {
                        // Ребенок (или другой взрослый) видит ПУСТОЕ место (но карточка расширена)
                        holder.llRoleManagementContainer.setVisibility(View.GONE);
                    }
                } else {
                    // Сворачиваем
                    holder.llRoleManagementContainer.setVisibility(View.GONE);
                }
                // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

                processed = true;
            }

            if (payloads.contains("ROLES_UPDATED")) {
                holder.populateCurrentRoles(holder.cgTargetRoles, member, listener);
                holder.populateAvailableRoles(holder.flexRoleSourceCards, member, listener);
                holder.populateRoleDisplayChips(holder.llRoleDisplayContainer, member);
                processed = true;
            }

            if (processed) {
                // Используем новый метод
                updateButtonsVisibility(holder, member, currentUserId, familyCreatorId);
                return;
            }

        }

        super.onBindViewHolder(holder, position, payloads);
    }


    @Override
    public int getItemCount() {
        return members.size();
    }

    // ▼▼▼ ИЗМЕНЕНИЕ: Упрощенная логика ▼▼▼
// ▼▼▼ ПОЛНОСТЬЮ НОВЫЙ МЕТОД УПРАВЛЕНИЯ КНОПКАМИ ▼▼▼
    private void updateButtonsVisibility(MemberViewHolder holder, FamilyMember member, String currentUserId, String familyCreatorId) {
        boolean isMyOwnCard = member.getUid().equals(currentUserId);
        boolean isCreator = currentUserId.equals(familyCreatorId);
        boolean isExpanded = member.isExpanded();

        // 1. Кнопка "Выдать задачу"
        if (isExpanded && !isMyOwnCard) {
            holder.btnAssignTask.setVisibility(View.VISIBLE);
            holder.btnAssignTask.setOnClickListener(v -> {
                Intent intent = new Intent(holder.context, AssignTaskActivity.class);
                intent.putExtra("MEMBER_UID", member.getUid());
                intent.putExtra("MEMBER_NAME", member.getName());
                holder.context.startActivity(intent);
            });
        } else {
            holder.btnAssignTask.setVisibility(View.GONE);
        }

        // 2. Кнопка "Показать данные" (ТОЛЬКО ДЛЯ СОЗДАТЕЛЯ и ТОЛЬКО ДЛЯ ДЕТЕЙ)
        // "child".equals(member.getInternalRole()) - проверяет, ребенок ли это
        if (isExpanded && isCreator && !isMyOwnCard && "child".equals(member.getInternalRole())) {
            holder.btnShowCredentials.setVisibility(View.VISIBLE);
            holder.btnShowCredentials.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onShowCredentialsClick(member);
                }
            });
        } else {
            holder.btnShowCredentials.setVisibility(View.GONE);
        }

        // 3. Кнопка "Удалить из семьи" (Только для создателя, только не для себя)
        if (isExpanded && isCreator && !isMyOwnCard) {
            holder.btnRemoveMember.setVisibility(View.VISIBLE);
            holder.btnRemoveMember.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onRemoveMemberClick(member);
                }
            });
        } else {
            holder.btnRemoveMember.setVisibility(View.GONE);
        }
    }    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲

    static class MemberViewHolder extends RecyclerView.ViewHolder {
        Context context;
        ImageView ivAvatar;
        TextView tvName;
        ImageView ivExpandRole;
        ConstraintLayout clTopContent;
        LinearLayout llRoleDisplayContainer;

        LinearLayout llRoleManagementContainer;
        MaterialCardView cvRoleTargetBackground;
        ChipGroup cgTargetRoles;
        FlexboxLayout flexRoleSourceCards;

        MaterialButton btnAssignTask;
        MaterialButton btnShowCredentials; // Новая кнопка
        MaterialButton btnRemoveMember;

        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);
            context = itemView.getContext();
            ivAvatar = itemView.findViewById(R.id.iv_member_avatar);
            tvName = itemView.findViewById(R.id.tv_member_name);
            ivExpandRole = itemView.findViewById(R.id.iv_expand_role);
            clTopContent = itemView.findViewById(R.id.cl_top_content);
            llRoleDisplayContainer = itemView.findViewById(R.id.ll_role_display_container);

            llRoleManagementContainer = itemView.findViewById(R.id.ll_role_management_container);
            cvRoleTargetBackground = itemView.findViewById(R.id.cv_role_target_background);
            cgTargetRoles = itemView.findViewById(R.id.cg_target_roles);
            flexRoleSourceCards = itemView.findViewById(R.id.flex_role_source_cards);

            btnAssignTask = itemView.findViewById(R.id.btn_assign_task);
            btnShowCredentials = itemView.findViewById(R.id.btn_show_credentials); // Инициализация
            btnRemoveMember = itemView.findViewById(R.id.btn_remove_member);       // Инициализация
        }
        // ▼▼▼ ИЗМЕНЕНИЕ: Сигнатура метода bind() ▼▼▼
        public void bind(FamilyMember member, OnMemberClickListener listener, String currentUserId, String familyCreatorId, FamilyMemberAdapter adapter, boolean isCurrentUserChild) {

            tvName.setText(member.getName());
            if (member.getPhotoUrl() != null && !member.getPhotoUrl().isEmpty()) {
                Glide.with(context)
                        .load(member.getPhotoUrl())
                        .placeholder(R.drawable.ic_avatar_placeholder)
                        .error(R.drawable.ic_avatar_placeholder)
                        .apply(RequestOptions.circleCropTransform())
                        .into(ivAvatar);
            } else {
                ivAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
            }

            boolean isCreator = currentUserId.equals(familyCreatorId);
            boolean isMyOwnCard = member.getUid().equals(currentUserId);

            populateRoleDisplayChips(llRoleDisplayContainer, member);

            boolean canExpand = !isMyOwnCard || isCreator;

            if (!canExpand) {
                ivExpandRole.setVisibility(View.GONE);
                clTopContent.setOnClickListener(null);
                ivExpandRole.setOnClickListener(null);
                llRoleManagementContainer.setVisibility(View.GONE);
            } else {
                ivExpandRole.setVisibility(View.VISIBLE);

                View.OnClickListener expandClickListener = v -> {
                    boolean willExpand = !member.isExpanded();
                    member.setExpanded(willExpand);
                    adapter.notifyItemChanged(getAdapterPosition(), "EXPAND_TOGGLE");

                    // ▼▼▼ НОВАЯ ЛОГИКА: Если раскрываем, просим проскроллить ▼▼▼
                    if (willExpand && listener != null) {
                        listener.onMemberExpanded(itemView);
                    }
                    // ▲▲▲
                };
                clTopContent.setOnClickListener(expandClickListener);
                ivExpandRole.setOnClickListener(expandClickListener);

                ivExpandRole.animate().rotation(member.isExpanded() ? 180f : 0f).setDuration(0).start();

                if (member.isExpanded()) {
                    if (isCreator) {
                        llRoleManagementContainer.setVisibility(View.VISIBLE);
                        populateCurrentRoles(cgTargetRoles, member, listener);
                        populateAvailableRoles(flexRoleSourceCards, member, listener);
                    } else {
                        llRoleManagementContainer.setVisibility(View.GONE);
                    }
                } else {
                    llRoleManagementContainer.setVisibility(View.GONE);
                }
            }

            adapter.updateButtonsVisibility(this, member, currentUserId, familyCreatorId);
        }// ... (Все остальные методы ViewHolder остаются без изменений) ...

        private void populateRoleDisplayChips(LinearLayout container, FamilyMember member) {
            container.removeAllViews();
            List<String> roles = member.getDisplayRoles();
            String defaultRole = "Пользователь";

            if (member.getInternalRole().equals("creator")) {
                defaultRole = "Создатель";
            } else if (member.getInternalRole().equals("child")) {
                defaultRole = "Ребенок";
            }

            if (roles.isEmpty()) {
                int defaultColor = RoleUtils.getParsedColorForRole(context, null);
                container.addView(createRoleChip(defaultRole, defaultColor, false, false));
            } else {
                for (String roleName : roles) {
                    int color = RoleUtils.getParsedColorForRole(context, roleName);
                    container.addView(createRoleChip(roleName, color, false, false));
                }
            }
        }
        private void populateCurrentRoles(ChipGroup targetChipGroup, FamilyMember member, OnMemberClickListener listener) {
            targetChipGroup.removeAllViews();
            String defaultRole = "Пользователь";

            if (member.getInternalRole().equals("creator")) {
                defaultRole = "Создатель";
            } else if (member.getInternalRole().equals("child")) {
                defaultRole = "Ребенок";
            }

            if (member.getDisplayRoles().isEmpty()) {
                int defaultColor = RoleUtils.getParsedColorForRole(context, null);
                Chip defaultChip = createRoleChip(defaultRole, defaultColor, false, true);
                targetChipGroup.addView(defaultChip);
            } else {
                for (String roleName : member.getDisplayRoles()) {
                    int color = RoleUtils.getParsedColorForRole(context, roleName);
                    Chip chip = createRoleChip(roleName, color, true, true);

                    chip.setOnCloseIconClickListener(v -> {
                        List<String> newRoles = new ArrayList<>(member.getDisplayRoles());
                        newRoles.remove(roleName);
                        listener.onRolesUpdated(member, newRoles);
                    });
                    targetChipGroup.addView(chip);
                }
            }
        }
        private void populateAvailableRoles(FlexboxLayout sourceContainer, FamilyMember member, OnMemberClickListener listener) {
            sourceContainer.removeAllViews();

            Map<String, Integer> allRoles;
            if ("child".equals(member.getInternalRole())) {
                allRoles = RoleUtils.getChildRoles();
            } else {
                allRoles = RoleUtils.getAdultRoles();
            }

            for (Map.Entry<String, Integer> entry : allRoles.entrySet()) {
                String roleName = entry.getKey();
                int color = ContextCompat.getColor(context, entry.getValue());

                Chip chip = createRoleChip(roleName, color, false, false);

                if (member.getDisplayRoles().contains(roleName)) {
                    chip.setEnabled(false);
                    chip.setAlpha(0.5f);
                } else if (member.getDisplayRoles().size() >= 2) {
                    chip.setEnabled(false);
                    chip.setAlpha(0.5f);
                } else {
                    chip.setEnabled(true);
                    chip.setAlpha(1.0f);
                    chip.setOnClickListener(v -> {
                        List<String> newRoles = new ArrayList<>(member.getDisplayRoles());
                        if (newRoles.size() < 2 && !newRoles.contains(roleName)) {
                            newRoles.add(roleName);
                            listener.onRolesUpdated(member, newRoles);
                        }
                    });
                }

                FlexboxLayout.LayoutParams params = new FlexboxLayout.LayoutParams(
                        FlexboxLayout.LayoutParams.WRAP_CONTENT,
                        FlexboxLayout.LayoutParams.WRAP_CONTENT
                );
                params.setMargins(0, 0, DpToPx(6), DpToPx(6));
                chip.setLayoutParams(params);
                sourceContainer.addView(chip);
            }
        }
        private Chip createRoleChip(String roleName, int color, boolean isDeletable, boolean isTargetChip) {
            Chip chip = new Chip(context);
            chip.setText(roleName);
            chip.setChipBackgroundColor(ColorStateList.valueOf(color));
            chip.setTextColor(ColorStateList.valueOf(Color.WHITE));

            try {
                Typeface comfortaaBold = ResourcesCompat.getFont(context, R.font.comfortaa_bold);
                if (comfortaaBold != null) chip.setTypeface(comfortaaBold);
            } catch (Exception e) { Log.e("FamilyMemberAdapter", "Failed to load font", e); }
            chip.setEnsureMinTouchTargetSize(false);

            if (isTargetChip) {
                chip.setChipMinHeightResource(R.dimen.min_chip_height_target);
                chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                chip.setChipCornerRadius(20f);
            } else {
                chip.setChipMinHeightResource(R.dimen.min_chip_height_small);
                chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                chip.setChipCornerRadius(12f);
            }

            chip.setCloseIconVisible(isDeletable);
            if (isDeletable) {
                chip.setCloseIconResource(R.drawable.ic_close);
                chip.setCloseIconTint(ColorStateList.valueOf(Color.WHITE));
                chip.setCloseIconSize(DpToPx(18));
                chip.setCloseIconStartPadding(DpToPx(2));
            }

            if (!isTargetChip) {
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                params.setMarginEnd(DpToPx(6));
                chip.setLayoutParams(params);
            }

            return chip;
        }

        private int DpToPx(int dp) {
            return (int) (dp * context.getResources().getDisplayMetrics().density);
        }
    }


    // ... (Внутренний класс FamilyMemberDiffCallback ... ) ...
    private static class FamilyMemberDiffCallback extends DiffUtil.Callback {

        private final List<FamilyMember> oldList;
        private final List<FamilyMember> newList;

        public FamilyMemberDiffCallback(List<FamilyMember> oldList, List<FamilyMember> newList) {
            this.oldList = oldList;
            this.newList = newList;
        }

        @Override
        public int getOldListSize() {
            return oldList.size();
        }

        @Override
        public int getNewListSize() {
            return newList.size();
        }

        @Override
        public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
            return oldList.get(oldItemPosition).getUid().equals(newList.get(newItemPosition).getUid());
        }

        @Override
        public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
            return oldList.get(oldItemPosition).contentEquals(newList.get(newItemPosition));
        }

        @Nullable
        @Override
        public Object getChangePayload(int oldItemPosition, int newItemPosition) {
            // ▼▼▼ ИЗМЕНЕНИЕ: Отправляем умные payloads ▼▼▼
            FamilyMember oldMember = oldList.get(oldItemPosition);
            FamilyMember newMember = newList.get(newItemPosition);
            List<String> payloads = new ArrayList<>();

            if (oldMember.isExpanded() != newMember.isExpanded()) {
                payloads.add("EXPAND_TOGGLE");
            }
            if (!oldMember.getDisplayRoles().equals(newMember.getDisplayRoles())) {
                payloads.add("ROLES_UPDATED");
            }
            // (Проверка имени/аватара здесь не нужна,
            // так как contentEquals() покроет это для bind())

            return payloads.isEmpty() ? null : payloads;
            // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
        }
    }
}