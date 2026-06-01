package com.example.nhacuongnuoc;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "WaterReminder.db";
    private static final int DB_VERSION = 2;

    public static final String TABLE_HISTORY = "LichSuUongNuoc";
    public static final String COL_ID = "id";
    public static final String COL_ML = "ml";
    public static final String COL_TIME = "thoiGian";
    public static final String COL_DATE = "ngay";

    // Bảng huy hiệu
    public static final String TABLE_BADGES = "HuyHieu";
    public static final String COL_BADGE_ID = "badge_id";
    public static final String COL_BADGE_NAME = "badge_name";
    public static final String COL_BADGE_DATE = "unlock_date";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(
            Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(
                    context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_HISTORY + "("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COL_ML + " INTEGER,"
                + COL_TIME + " TEXT,"
                + COL_DATE + " TEXT)");

        db.execSQL("CREATE TABLE " + TABLE_BADGES + "("
                + COL_BADGE_ID + " TEXT PRIMARY KEY,"
                + COL_BADGE_NAME + " TEXT,"
                + COL_BADGE_DATE + " TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        if (oldV < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS "
                    + TABLE_BADGES + "("
                    + COL_BADGE_ID + " TEXT PRIMARY KEY,"
                    + COL_BADGE_NAME + " TEXT,"
                    + COL_BADGE_DATE + " TEXT)");
        }
    }

    // ===== CƠ BẢN =====
    public long addWater(int ml) {
        SQLiteDatabase db = this.getWritableDatabase();
        SimpleDateFormat tf = new SimpleDateFormat(
                "HH:mm", Locale.getDefault());
        SimpleDateFormat df = new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault());
        Date now = new Date();
        ContentValues v = new ContentValues();
        v.put(COL_ML, ml);
        v.put(COL_TIME, tf.format(now));
        v.put(COL_DATE, df.format(now));
        return db.insert(TABLE_HISTORY, null, v);
    }

    public int getTodayTotal() {
        return getTotalByDate(todayStr());
    }

    public int getTotalByDate(String date) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT SUM(" + COL_ML + ") FROM "
                        + TABLE_HISTORY + " WHERE " + COL_DATE + "=?",
                new String[]{date});
        int total = 0;
        if (c.moveToFirst() && !c.isNull(0))
            total = c.getInt(0);
        c.close();
        return total;
    }

    public Cursor getTodayHistory() {
        return getHistoryByDate(todayStr());
    }

    public Cursor getHistoryByDate(String date) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_HISTORY
                        + " WHERE " + COL_DATE + "=?"
                        + " ORDER BY " + COL_ID + " DESC",
                new String[]{date});
    }

    public int[] getLast7DaysTotals() {
        int[] t = new int[7];
        SimpleDateFormat df = new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault());
        for (int i = 0; i < 7; i++) {
            Date d = new Date();
            d.setTime(d.getTime()
                    - (long)(6 - i) * 86400000);
            t[i] = getTotalByDate(df.format(d));
        }
        return t;
    }

    public void deleteTodayHistory() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_HISTORY,
                COL_DATE + "=?", new String[]{todayStr()});
    }

    public void deleteRecord(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_HISTORY,
                COL_ID + "=?",
                new String[]{String.valueOf(id)});
    }

    // ===== 🔥 STREAK =====
    public int getStreak(int goal) {
        SimpleDateFormat df = new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault());
        int streak = 0;

        for (int i = 0; i < 365; i++) {
            Date d = new Date();
            d.setTime(d.getTime() - (long) i * 86400000);
            int total = getTotalByDate(df.format(d));
            if (total >= goal) {
                streak++;
            } else {
                // Ngày hôm nay chưa đủ thì bỏ qua
                if (i == 0) continue;
                break;
            }
        }
        return streak;
    }

    // =====  THỐNG KÊ NÂNG CAO =====
    public int getWeekAverage() {
        int[] totals = getLast7DaysTotals();
        int sum = 0, count = 0;
        for (int t : totals) {
            if (t > 0) { sum += t; count++; }
        }
        return count > 0 ? sum / count : 0;
    }

    public int getMonthAverage() {
        SQLiteDatabase db = this.getReadableDatabase();
        SimpleDateFormat df = new SimpleDateFormat(
                "yyyy-MM", Locale.getDefault());
        String month = df.format(new Date());
        Cursor c = db.rawQuery(
                "SELECT AVG(daily_total) FROM ("
                        + "SELECT SUM(" + COL_ML + ") as daily_total "
                        + "FROM " + TABLE_HISTORY
                        + " WHERE " + COL_DATE + " LIKE ?"
                        + " GROUP BY " + COL_DATE + ")",
                new String[]{month + "%"});
        int avg = 0;
        if (c.moveToFirst() && !c.isNull(0))
            avg = c.getInt(0);
        c.close();
        return avg;
    }

    public String getBestDay() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT " + COL_DATE + ", SUM(" + COL_ML
                        + ") as total FROM " + TABLE_HISTORY
                        + " GROUP BY " + COL_DATE
                        + " ORDER BY total DESC LIMIT 1", null);
        String result = "Chưa có";
        if (c.moveToFirst()) {
            result = c.getString(0) + " ("
                    + c.getInt(1) + "ml)";
        }
        c.close();
        return result;
    }

    public int getTotalDaysTracked() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT COUNT(DISTINCT " + COL_DATE
                        + ") FROM " + TABLE_HISTORY, null);
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    // ===== 🏆 HUY HIỆU =====
    public boolean hasBadge(String badgeId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM " + TABLE_BADGES
                        + " WHERE " + COL_BADGE_ID + "=?",
                new String[]{badgeId});
        boolean has = c.getCount() > 0;
        c.close();
        return has;
    }

    public void unlockBadge(String badgeId, String name) {
        if (hasBadge(badgeId)) return;
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COL_BADGE_ID, badgeId);
        v.put(COL_BADGE_NAME, name);
        v.put(COL_BADGE_DATE, todayStr());
        db.insert(TABLE_BADGES, null, v);
    }

    public Cursor getAllBadges() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_BADGES, null);
    }

    // Helper
    private String todayStr() {
        return new SimpleDateFormat("yyyy-MM-dd",
                Locale.getDefault()).format(new Date());
    }
}