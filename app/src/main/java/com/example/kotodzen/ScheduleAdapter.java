package com.example.kotodzen;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.List;

/**
 * Адаптер для списка задач с эффектом зачеркивания и callback-ами.
 */
public class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.ViewHolder> {

    private final List<TaskModel> taskList;
    private OnTaskActionListener listener;

    /**
     * Интерфейс для обработки действий над задачами.
     */
    public interface OnTaskActionListener {
        void onTaskCompleted(TaskModel task, int position);
    }

    public ScheduleAdapter(List<TaskModel> taskList) {
        this.taskList = taskList;
    }

    public void setOnTaskActionListener(OnTaskActionListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TaskModel task = taskList.get(position);

        holder.tvTitle.setText(task.getTitle());

        // Показываем описание если есть
        if (task.getDescription() != null && !task.getDescription().isEmpty()) {
            holder.tvTime.setText(task.getDescription());
            holder.tvTime.setVisibility(View.VISIBLE);
        } else {
            holder.tvTime.setVisibility(View.GONE);
        }

        // Сброс состояния перед настройкой (важно для RecyclerView)
        holder.cbTask.setOnCheckedChangeListener(null);
        holder.cbTask.setChecked(task.isCompleted());
        applyStyle(holder, task.isCompleted());

        holder.cbTask.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked && !task.isCompleted()) {
                task.setCompleted(true);
                applyStyle(holder, true);

                // Анимация при выполнении
                holder.cardTask.animate()
                        .alpha(0.5f)
                        .setDuration(300)
                        .withEndAction(() -> {
                            if (listener != null) {
                                int pos = holder.getAdapterPosition();
                                if (pos != RecyclerView.NO_POSITION) {
                                    listener.onTaskCompleted(task, pos);
                                }
                            }
                        })
                        .start();
            }
        });
    }

    private void applyStyle(ViewHolder holder, boolean isCompleted) {
        if (isCompleted) {
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.cardTask.setAlpha(0.5f);
        } else {
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            holder.cardTask.setAlpha(1.0f);
        }
    }

    @Override
    public int getItemCount() {
        return taskList.size();
    }

    /**
     * Удалить задачу из списка.
     */
    public void removeItem(int position) {
        if (position >= 0 && position < taskList.size()) {
            taskList.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, taskList.size());
        }
    }

    /**
     * Получить задачу по позиции.
     */
    public TaskModel getItem(int position) {
        if (position >= 0 && position < taskList.size()) {
            return taskList.get(position);
        }
        return null;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvTime;
        CheckBox cbTask;
        MaterialCardView cardTask;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTaskTitle);
            tvTime = itemView.findViewById(R.id.tvTaskTime);
            cbTask = itemView.findViewById(R.id.cbTask);
            cardTask = itemView.findViewById(R.id.cardTask);
        }
    }
}
