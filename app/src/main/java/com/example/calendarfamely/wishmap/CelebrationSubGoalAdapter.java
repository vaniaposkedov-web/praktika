package com.example.calendarfamely.wishmap;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.calendarfamely.R;
import java.util.List;
import java.util.Map;

/**
 * Адаптер для отображения списка выполненных подцелей
 * на экране празднования завершения главной цели.
 */
public class CelebrationSubGoalAdapter extends RecyclerView.Adapter<CelebrationSubGoalAdapter.ViewHolder> {

    private final List<Map<String, Object>> subGoals;

    public CelebrationSubGoalAdapter(List<Map<String, Object>> subGoals) {
        this.subGoals = subGoals;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_celebration_subgoal, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map<String, Object> subGoal = subGoals.get(position);
        String text = (String) subGoal.get("text");
        holder.tvSubGoalText.setText(text);
        // Мы не проверяем 'completed', т.к. этот экран показывается
        // только когда ВСЕ цели выполнены.
    }

    @Override
    public int getItemCount() {
        return subGoals.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvSubGoalText;
        final TextView tvSubGoalStatus;

        ViewHolder(View itemView) {
            super(itemView);
            tvSubGoalText = itemView.findViewById(R.id.tv_subgoal_text);
            tvSubGoalStatus = itemView.findViewById(R.id.tv_subgoal_status);
        }
    }
}