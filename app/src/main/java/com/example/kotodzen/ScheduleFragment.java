package com.example.kotodzen;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Экран задач по уходу.
 * CRUD операции через SQLite, прогресс-бар, свайп-удаление.
 */
public class ScheduleFragment extends Fragment {

    private RecyclerView rvTasks;
    private TextView tvEmptyTasks, tvScheduleProgress;
    private LinearProgressIndicator tasksProgress;
    private FloatingActionButton fabAddTask;
    private ScheduleAdapter adapter;
    private List<TaskModel> taskList;
    private DatabaseHelper dbHelper;
    private SharedPreferences sharedPreferences;

    // Для подсчёта прогресса
    private int totalTasksToday = 0;
    private int completedTasksToday = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_schedule, container, false);

        rvTasks = view.findViewById(R.id.rvTasks);
        tvEmptyTasks = view.findViewById(R.id.tvEmptyTasks);
        tvScheduleProgress = view.findViewById(R.id.tvScheduleProgress);
        tasksProgress = view.findViewById(R.id.tasksProgress);
        fabAddTask = view.findViewById(R.id.fabAddTask);

        dbHelper = DatabaseHelper.getInstance(getContext());
        sharedPreferences = requireActivity().getSharedPreferences("KotoDzenPrefs", Context.MODE_PRIVATE);

        rvTasks.setLayoutManager(new LinearLayoutManager(getContext()));

        taskList = new ArrayList<>();
        loadTasks();

        adapter = new ScheduleAdapter(taskList);
        adapter.setOnTaskActionListener((task, position) -> onTaskCompleted(task, position));
        rvTasks.setAdapter(adapter);

        // Свайп для удаления
        setupSwipeToDelete();

        fabAddTask.setOnClickListener(v -> showAddTaskDialog());

        updateEmptyState();
        updateProgress();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshTasks();
    }

    /**
     * Загрузить задачи из БД.
     */
    private void loadTasks() {
        taskList.clear();
        Cursor cursor = dbHelper.getActiveTasks();
        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    do {
                        int id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_ID));
                        String title = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_TITLE));
                        String desc = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_DESC));
                        boolean completed = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_COMPLETED)) == 1;
                        String created = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_CREATED));

                        taskList.add(new TaskModel(id, title, desc, completed, created));
                    } while (cursor.moveToNext());
                }
            } finally {
                cursor.close();
            }
        }
    }

    /**
     * Обновить список задач.
     */
    private void refreshTasks() {
        loadTasks();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        updateEmptyState();
        updateProgress();
    }

    /**
     * Показать/скрыть заглушку при пустом списке.
     */
    private void updateEmptyState() {
        if (taskList.isEmpty()) {
            tvEmptyTasks.setVisibility(View.VISIBLE);
            rvTasks.setVisibility(View.GONE);
        } else {
            tvEmptyTasks.setVisibility(View.GONE);
            rvTasks.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Обновить прогресс-бар.
     */
    private void updateProgress() {
        int active = taskList.size();
        int completed = dbHelper.getCompletedTaskCount();
        int total = active + completed;

        if (total == 0) {
            tasksProgress.setProgress(0);
            tvScheduleProgress.setText("");
        } else {
            int progress = (int) ((completed * 100f) / total);
            tasksProgress.setProgress(progress);
            tvScheduleProgress.setText(String.format(getString(R.string.schedule_progress),
                    completed, total));
        }
    }

    /**
     * Диалог добавления новой задачи.
     */
    private void showAddTaskDialog() {
        View dialogView = LayoutInflater.from(getContext())
                .inflate(R.layout.dialog_add_task, null);

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setView(dialogView)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextInputEditText etName = dialogView.findViewById(R.id.etTaskName);
        TextInputEditText etDesc = dialogView.findViewById(R.id.etTaskDesc);
        TextInputLayout tilName = dialogView.findViewById(R.id.tilTaskName);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnDialogCancel);
        MaterialButton btnAdd = dialogView.findViewById(R.id.btnDialogAdd);

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnAdd.setOnClickListener(v -> {
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            String desc = etDesc.getText() != null ? etDesc.getText().toString().trim() : "";

            if (name.isEmpty()) {
                tilName.setError("Введите название задачи");
                return;
            }

            long taskId = dbHelper.addTask(name, desc);
            if (taskId != -1) {
                dialog.dismiss();
                refreshTasks();

                Snackbar.make(requireView(), "Задача добавлена ✅", Snackbar.LENGTH_SHORT)
                        .setBackgroundTint(getResources().getColor(R.color.success))
                        .setTextColor(getResources().getColor(R.color.white))
                        .show();
            }
        });

        dialog.show();
    }

    /**
     * Обработка завершения задачи.
     */
    private void onTaskCompleted(TaskModel task, int position) {
        // Записать в историю
        String date = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(new Date());
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String userName = sharedPreferences.getString("userName", "Пользователь");
        String completedAt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());

        dbHelper.addLog(date, time, userName, "✅ " + task.getTitle());
        dbHelper.completeTask(task.getId(), completedAt);

        // Удалить из списка активных с задержкой для анимации
        rvTasks.postDelayed(() -> {
            adapter.removeItem(position);
            updateEmptyState();
            updateProgress();
        }, 400);

        Snackbar.make(requireView(), getString(R.string.task_completed_msg), Snackbar.LENGTH_SHORT)
                .setBackgroundTint(getResources().getColor(R.color.success))
                .setTextColor(getResources().getColor(R.color.white))
                .show();
    }

    /**
     * Настройка свайпа для удаления.
     */
    private void setupSwipeToDelete() {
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
                TaskModel task = adapter.getItem(position);

                if (task != null) {
                    // Удаляем из БД и списка
                    dbHelper.deleteTask(task.getId());
                    adapter.removeItem(position);
                    updateEmptyState();
                    updateProgress();

                    Snackbar.make(requireView(), getString(R.string.task_deleted_msg),
                                    Snackbar.LENGTH_LONG)
                            .setBackgroundTint(getResources().getColor(R.color.warning))
                            .setTextColor(getResources().getColor(R.color.white))
                            .show();
                }
            }
        };
        new ItemTouchHelper(callback).attachToRecyclerView(rvTasks);
    }
}
