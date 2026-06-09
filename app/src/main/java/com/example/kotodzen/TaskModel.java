package com.example.kotodzen;

/**
 * Модель данных для задачи по уходу.
 */
public class TaskModel {
    private int id;
    private String title;
    private String description;
    private boolean isCompleted;
    private String createdAt;

    /**
     * Конструктор для новой задачи (ещё без ID из БД).
     */
    public TaskModel(String title, String description) {
        this.title = title;
        this.description = description != null ? description : "";
        this.isCompleted = false;
    }

    /**
     * Конструктор для загрузки из БД.
     */
    public TaskModel(int id, String title, String description, boolean isCompleted, String createdAt) {
        this.id = id;
        this.title = title;
        this.description = description != null ? description : "";
        this.isCompleted = isCompleted;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }
    public String getCreatedAt() { return createdAt; }
}
