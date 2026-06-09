package com.example.kotodzen;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/**
 * Экран журнала истории.
 * Показывает все выполненные действия, поддерживает свайп-удаление.
 */
public class HistoryFragment extends Fragment {

    private RecyclerView rvHistory;
    private TextView tvEmptyHistory;
    private DatabaseHelper dbHelper;
    private HistoryAdapter adapter;
    private List<HistoryLog> historyList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);

        rvHistory = view.findViewById(R.id.rvHistory);
        tvEmptyHistory = view.findViewById(R.id.tvEmptyHistory);

        if (rvHistory != null) {
            rvHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        }

        dbHelper = DatabaseHelper.getInstance(getContext());
        historyList = new ArrayList<>();

        loadHistoryData();
        updateEmptyState();

        adapter = new HistoryAdapter(historyList);
        if (rvHistory != null) {
            rvHistory.setAdapter(adapter);
        }

        // Свайп для удаления
        setupSwipeToDelete();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Обновляем данные при переходе на вкладку
        refreshHistory();
    }

    /**
     * Загрузить данные истории из БД.
     */
    private void loadHistoryData() {
        historyList.clear();
        if (dbHelper == null) return;

        Cursor cursor = dbHelper.getAllHistory();
        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    do {
                        int id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ID));
                        String date = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DATE));
                        String time = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_TIME));
                        String user = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_USER));
                        String action = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ACTION_NAME));

                        historyList.add(new HistoryLog(id, date, time, user, action));
                    } while (cursor.moveToNext());
                }
            } finally {
                cursor.close();
            }
        }
    }

    /**
     * Обновить весь список.
     */
    private void refreshHistory() {
        loadHistoryData();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        updateEmptyState();
    }

    /**
     * Показать/скрыть заглушку.
     */
    private void updateEmptyState() {
        if (tvEmptyHistory != null) {
            if (historyList.isEmpty()) {
                tvEmptyHistory.setVisibility(View.VISIBLE);
                if (rvHistory != null) rvHistory.setVisibility(View.GONE);
            } else {
                tvEmptyHistory.setVisibility(View.GONE);
                if (rvHistory != null) rvHistory.setVisibility(View.VISIBLE);
            }
        }
    }

    /**
     * Настройка свайпа для удаления записей.
     */
    private void setupSwipeToDelete() {
        if (rvHistory == null) return;

        ItemTouchHelper.SimpleCallback callback = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT) {

            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                                  @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                HistoryLog log = adapter.getItem(position);

                if (log != null) {
                    dbHelper.deleteHistory(log.getId());
                    adapter.removeItem(position);
                    updateEmptyState();

                    Snackbar.make(requireView(), getString(R.string.history_deleted_msg),
                                    Snackbar.LENGTH_SHORT)
                            .setBackgroundTint(getResources().getColor(R.color.warning))
                            .setTextColor(getResources().getColor(R.color.white))
                            .show();
                }
            }
        };
        new ItemTouchHelper(callback).attachToRecyclerView(rvHistory);
    }
}
