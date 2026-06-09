package com.example.kotodzen;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Помощник для работы с базой данных SQLite.
 * Singleton-паттерн для безопасного многопоточного доступа.
 * Хранит пользователей, задачи и историю событий.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "DatabaseHelper";
    private static final String DATABASE_NAME = "kotodzen.db";
    private static final int DATABASE_VERSION = 2;

    // Singleton instance
    private static DatabaseHelper instance;

    // ─── Таблица пользователей ────────────────────────────
    public static final String TABLE_USERS = "users";
    public static final String COL_USER_ID = "id";
    public static final String COL_USER_NAME = "name";
    public static final String COL_USER_EMAIL = "email";
    public static final String COL_USER_PASSWORD = "password_hash";
    public static final String COL_USER_CREATED = "created_at";

    // ─── Таблица истории ──────────────────────────────────
    public static final String TABLE_HISTORY = "history";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_DATE = "date";
    public static final String COLUMN_TIME = "time";
    public static final String COLUMN_USER = "user_name";
    public static final String COLUMN_ACTION_NAME = "action_name";

    // ─── Таблица задач ────────────────────────────────────
    public static final String TABLE_TASKS = "tasks";
    public static final String COL_TASK_ID = "id";
    public static final String COL_TASK_TITLE = "title";
    public static final String COL_TASK_DESC = "description";
    public static final String COL_TASK_COMPLETED = "completed";
    public static final String COL_TASK_CREATED = "created_at";
    public static final String COL_TASK_COMPLETED_AT = "completed_at";

    private static final String CREATE_USERS_TABLE =
            "CREATE TABLE " + TABLE_USERS + " (" +
                    COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_USER_NAME + " TEXT NOT NULL, " +
                    COL_USER_EMAIL + " TEXT NOT NULL UNIQUE, " +
                    COL_USER_PASSWORD + " TEXT NOT NULL, " +
                    COL_USER_CREATED + " TEXT DEFAULT CURRENT_TIMESTAMP" +
                    ");";

    private static final String CREATE_HISTORY_TABLE =
            "CREATE TABLE " + TABLE_HISTORY + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_DATE + " TEXT, " +
                    COLUMN_TIME + " TEXT, " +
                    COLUMN_USER + " TEXT, " +
                    COLUMN_ACTION_NAME + " TEXT" +
                    ");";

    private static final String CREATE_TASKS_TABLE =
            "CREATE TABLE " + TABLE_TASKS + " (" +
                    COL_TASK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_TASK_TITLE + " TEXT NOT NULL, " +
                    COL_TASK_DESC + " TEXT DEFAULT '', " +
                    COL_TASK_COMPLETED + " INTEGER DEFAULT 0, " +
                    COL_TASK_CREATED + " TEXT DEFAULT CURRENT_TIMESTAMP, " +
                    COL_TASK_COMPLETED_AT + " TEXT" +
                    ");";

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /**
     * Singleton для безопасного доступа к БД.
     */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        try {
            db.execSQL(CREATE_USERS_TABLE);
            db.execSQL(CREATE_HISTORY_TABLE);
            db.execSQL(CREATE_TASKS_TABLE);
        } catch (Exception e) {
            Log.e(TAG, "Error creating database", e);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        try {
            if (oldVersion < 2) {
                db.execSQL("DROP TABLE IF EXISTS " + TABLE_HISTORY);
                db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
                db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
                onCreate(db);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error upgrading database", e);
        }
    }

    // ═══════════════════════════════════════════════════════
    // ─── ПОЛЬЗОВАТЕЛИ ─────────────────────────────────────
    // ═══════════════════════════════════════════════════════

    /**
     * Хеширование пароля через SHA-256.
     */
    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            Log.e(TAG, "SHA-256 not available", e);
            return password;
        }
    }

    /**
     * Регистрация нового пользователя.
     * @return true если регистрация успешна, false если email уже занят.
     */
    public boolean registerUser(String name, String email, String password) {
        if (isEmailRegistered(email)) {
            return false;
        }
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(COL_USER_NAME, name);
            values.put(COL_USER_EMAIL, email.toLowerCase().trim());
            values.put(COL_USER_PASSWORD, hashPassword(password));
            long result = db.insert(TABLE_USERS, null, values);
            return result != -1;
        } catch (Exception e) {
            Log.e(TAG, "Error registering user", e);
            return false;
        }
    }

    /**
     * Авторизация пользователя.
     * @return имя пользователя при успешном входе, null при неудаче.
     */
    public String loginUser(String email, String password) {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            String passwordHash = hashPassword(password);
            Cursor cursor = db.rawQuery(
                    "SELECT " + COL_USER_NAME + " FROM " + TABLE_USERS +
                            " WHERE " + COL_USER_EMAIL + " = ? AND " + COL_USER_PASSWORD + " = ?",
                    new String[]{email.toLowerCase().trim(), passwordHash});

            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);
                cursor.close();
                return name;
            }
            if (cursor != null) cursor.close();
            return null;
        } catch (Exception e) {
            Log.e(TAG, "Error logging in user", e);
            return null;
        }
    }

    /**
     * Проверка: зарегистрирован ли email.
     */
    public boolean isEmailRegistered(String email) {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            Cursor cursor = db.rawQuery(
                    "SELECT 1 FROM " + TABLE_USERS + " WHERE " + COL_USER_EMAIL + " = ?",
                    new String[]{email.toLowerCase().trim()});
            boolean exists = (cursor != null && cursor.moveToFirst());
            if (cursor != null) cursor.close();
            return exists;
        } catch (Exception e) {
            Log.e(TAG, "Error checking email", e);
            return false;
        }
    }

    // ═══════════════════════════════════════════════════════
    // ─── ИСТОРИЯ ──────────────────────────────────────────
    // ═══════════════════════════════════════════════════════

    /**
     * Добавить запись в журнал истории.
     */
    public void addLog(String date, String time, String userName, String action) {
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(COLUMN_DATE, date);
            values.put(COLUMN_TIME, time);
            values.put(COLUMN_USER, userName);
            values.put(COLUMN_ACTION_NAME, action);
            db.insert(TABLE_HISTORY, null, values);
        } catch (Exception e) {
            Log.e(TAG, "Error adding log", e);
        }
    }

    /**
     * Получить всю историю (от новых к старым).
     */
    public Cursor getAllHistory() {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            return db.rawQuery(
                    "SELECT * FROM " + TABLE_HISTORY + " ORDER BY " + COLUMN_ID + " DESC",
                    null);
        } catch (Exception e) {
            Log.e(TAG, "Error fetching history", e);
            return null;
        }
    }

    /**
     * Удалить запись из истории.
     */
    public void deleteHistory(int id) {
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            db.delete(TABLE_HISTORY, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        } catch (Exception e) {
            Log.e(TAG, "Error deleting history", e);
        }
    }

    /**
     * Подсчёт записей в истории по типу действия.
     */
    public int countHistoryByAction(String actionLike) {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            Cursor cursor = db.rawQuery(
                    "SELECT COUNT(*) FROM " + TABLE_HISTORY +
                            " WHERE " + COLUMN_ACTION_NAME + " LIKE ?",
                    new String[]{"%" + actionLike + "%"});
            if (cursor != null && cursor.moveToFirst()) {
                int count = cursor.getInt(0);
                cursor.close();
                return count;
            }
            if (cursor != null) cursor.close();
        } catch (Exception e) {
            Log.e(TAG, "Error counting history", e);
        }
        return 0;
    }

    /**
     * Получить общее количество записей в истории.
     */
    public int getHistoryCount() {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_HISTORY, null);
            if (cursor != null && cursor.moveToFirst()) {
                int count = cursor.getInt(0);
                cursor.close();
                return count;
            }
            if (cursor != null) cursor.close();
        } catch (Exception e) {
            Log.e(TAG, "Error counting history", e);
        }
        return 0;
    }

    // ═══════════════════════════════════════════════════════
    // ─── ЗАДАЧИ ───────────────────────────────────────────
    // ═══════════════════════════════════════════════════════

    /**
     * Добавить новую задачу.
     * @return ID новой задачи или -1 при ошибке.
     */
    public long addTask(String title, String description) {
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(COL_TASK_TITLE, title);
            values.put(COL_TASK_DESC, description != null ? description : "");
            values.put(COL_TASK_COMPLETED, 0);
            return db.insert(TABLE_TASKS, null, values);
        } catch (Exception e) {
            Log.e(TAG, "Error adding task", e);
            return -1;
        }
    }

    /**
     * Получить все незавершённые задачи.
     */
    public Cursor getActiveTasks() {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            return db.rawQuery(
                    "SELECT * FROM " + TABLE_TASKS +
                            " WHERE " + COL_TASK_COMPLETED + " = 0" +
                            " ORDER BY " + COL_TASK_ID + " DESC",
                    null);
        } catch (Exception e) {
            Log.e(TAG, "Error fetching active tasks", e);
            return null;
        }
    }

    /**
     * Отметить задачу как выполненную.
     */
    public void completeTask(int taskId, String completedAt) {
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(COL_TASK_COMPLETED, 1);
            values.put(COL_TASK_COMPLETED_AT, completedAt);
            db.update(TABLE_TASKS, values, COL_TASK_ID + " = ?",
                    new String[]{String.valueOf(taskId)});
        } catch (Exception e) {
            Log.e(TAG, "Error completing task", e);
        }
    }

    /**
     * Удалить задачу.
     */
    public void deleteTask(int taskId) {
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            db.delete(TABLE_TASKS, COL_TASK_ID + " = ?",
                    new String[]{String.valueOf(taskId)});
        } catch (Exception e) {
            Log.e(TAG, "Error deleting task", e);
        }
    }

    /**
     * Подсчёт активных задач.
     */
    public int getActiveTaskCount() {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            Cursor cursor = db.rawQuery(
                    "SELECT COUNT(*) FROM " + TABLE_TASKS + " WHERE " + COL_TASK_COMPLETED + " = 0",
                    null);
            if (cursor != null && cursor.moveToFirst()) {
                int count = cursor.getInt(0);
                cursor.close();
                return count;
            }
            if (cursor != null) cursor.close();
        } catch (Exception e) {
            Log.e(TAG, "Error counting tasks", e);
        }
        return 0;
    }

    /**
     * Подсчёт выполненных задач.
     */
    public int getCompletedTaskCount() {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            Cursor cursor = db.rawQuery(
                    "SELECT COUNT(*) FROM " + TABLE_TASKS + " WHERE " + COL_TASK_COMPLETED + " = 1",
                    null);
            if (cursor != null && cursor.moveToFirst()) {
                int count = cursor.getInt(0);
                cursor.close();
                return count;
            }
            if (cursor != null) cursor.close();
        } catch (Exception e) {
            Log.e(TAG, "Error counting completed tasks", e);
        }
        return 0;
    }
}
