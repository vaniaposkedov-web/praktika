package com.example.calendarfamely.events.ui.adapters;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.calendarfamely.Member;
import com.example.calendarfamely.R;
import java.util.List;
import de.hdodenhof.circleimageview.CircleImageView;

public class MemberSelectAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_MEMBER = 1;

    private Context context;
    private List<Object> displayList;

    public MemberSelectAdapter(Context context, List<Object> displayList) {
        this.context = context;
        this.displayList = displayList;
    }

    @Override
    public int getItemViewType(int position) {
        if (displayList.get(position) instanceof String) {
            return TYPE_HEADER;
        } else {
            return TYPE_MEMBER;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_member_select_new, parent, false);
            return new MemberViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder.getItemViewType() == TYPE_HEADER) {
            HeaderViewHolder headerHolder = (HeaderViewHolder) holder;
            headerHolder.bind((String) displayList.get(position));
        } else {
            MemberViewHolder memberHolder = (MemberViewHolder) holder;
            memberHolder.bind((Member) displayList.get(position));
        }
    }

    @Override
    public int getItemCount() {
        return displayList.size();
    }

    class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView tvHeader;

        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHeader = itemView.findViewById(R.id.tv_header);
        }

        void bind(String headerText) {
            tvHeader.setText(headerText);
        }
    }

    class MemberViewHolder extends RecyclerView.ViewHolder {
        CircleImageView ivAvatar;
        TextView tvName, tvRole;
        View selectionBackground, deselectionRing;
        ImageView ivCheckmark;

        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.iv_member_avatar);
            tvName = itemView.findViewById(R.id.tv_member_name);
            tvRole = itemView.findViewById(R.id.tv_member_role);
            selectionBackground = itemView.findViewById(R.id.selection_background);
            deselectionRing = itemView.findViewById(R.id.deselection_ring);
            ivCheckmark = itemView.findViewById(R.id.iv_checkmark);
        }

        void bind(final Member member) {
            tvName.setText(member.getName());

            Glide.with(itemView.getContext())
                    .load(member.getAvatarUrl())
                    .placeholder(R.drawable.ic_avatar_placeholder)
                    .error(R.drawable.ic_avatar_placeholder)
                    .into(ivAvatar);

            String role = member.getRole();
            GradientDrawable roleBackground = (GradientDrawable) tvRole.getBackground().mutate();

            if ("creator".equalsIgnoreCase(role)) {
                tvRole.setText("Создатель");
                roleBackground.setColor(ContextCompat.getColor(context, R.color.red_error_color));
                tvRole.setVisibility(View.VISIBLE);
            } else if ("admin".equalsIgnoreCase(role)) {
                tvRole.setText("Админ");
                roleBackground.setColor(ContextCompat.getColor(context, R.color.green_success_color));
                tvRole.setVisibility(View.VISIBLE);
            } else {
                // --- ИЗМЕНЕНИЕ ЗДЕСЬ ---
                // Теперь показываем бейдж и для обычных участников
                tvRole.setText("Участник");
                roleBackground.setColor(ContextCompat.getColor(context, R.color.tab_color_events));
                tvRole.setVisibility(View.VISIBLE);
                // --- КОНЕЦ ИЗМЕНЕНИЯ ---
            }

            updateSelectionState(member.isSelected());

            itemView.setOnClickListener(v -> {
                member.setSelected(!member.isSelected());
                updateSelectionState(member.isSelected());
            });
        }

        private void updateSelectionState(boolean isSelected) {
            selectionBackground.setVisibility(isSelected ? View.VISIBLE : View.GONE);
            ivCheckmark.setVisibility(isSelected ? View.VISIBLE : View.GONE);
            deselectionRing.setVisibility(isSelected ? View.GONE : View.VISIBLE);
        }
    }
}