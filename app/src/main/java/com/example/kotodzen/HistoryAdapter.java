package com.example.kotodzen;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Адаптер для отображения списка истории в RecyclerView.
 */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    private final List<HistoryLog> historyList;

    public HistoryAdapter(List<HistoryLog> historyList) {
        this.historyList = historyList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HistoryLog log = historyList.get(position);

        if (log != null) {
            holder.tvAction.setText(log.getAction());
            holder.tvUser.setText(log.getDate() + " • " + log.getUserName());
            holder.tvTime.setText(log.getTime());
        }
    }

    @Override
    public int getItemCount() {
        return historyList != null ? historyList.size() : 0;
    }

    /**
     * Удалить элемент по позиции.
     */
    public void removeItem(int position) {
        if (position >= 0 && position < historyList.size()) {
            historyList.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, historyList.size());
        }
    }

    /**
     * Получить элемент по позиции.
     */
    public HistoryLog getItem(int position) {
        if (position >= 0 && position < historyList.size()) {
            return historyList.get(position);
        }
        return null;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvAction, tvUser, tvTime;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAction = itemView.findViewById(R.id.tvHistoryAction);
            tvUser = itemView.findViewById(R.id.tvHistoryUser);
            tvTime = itemView.findViewById(R.id.tvHistoryTime);
        }
    }
}
