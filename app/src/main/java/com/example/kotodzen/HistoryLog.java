package com.example.kotodzen;

/**
 * Модель данных для записи в журнале истории.
 */
public class HistoryLog {
    private int id;
    private String date;
    private String time;
    private String userName;
    private String action;

    public HistoryLog(int id, String date, String time, String userName, String action) {
        this.id = id;
        this.date = date;
        this.time = time;
        this.userName = userName;
        this.action = action;
    }

    public int getId() { return id; }
    public String getDate() { return date; }
    public String getTime() { return time; }
    public String getUserName() { return userName; }
    public String getAction() { return action; }
}
