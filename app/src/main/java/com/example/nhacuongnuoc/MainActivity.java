package com.example.nhacuongnuoc;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    TextView txtCurrentMl, txtPercent, txtPercentBig;
    TextView txtStreak;
    Button btnDrink, btnHistory, btnSettings;
    View viewBodyGray, viewBodyWater;
    ListView lvToday;

    DatabaseHelper dbHelper;
    int goal = 2000;
    int lastWaterHeight = 0;

    ArrayList<String> todayList;
    ArrayAdapter<String> todayAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtCurrentMl  = findViewById(R.id.txtCurrentMl);
        txtPercent    = findViewById(R.id.txtPercent);
        txtPercentBig = findViewById(R.id.txtPercentBig);
        txtStreak     = findViewById(R.id.txtStreak);
        btnDrink      = findViewById(R.id.btnDrink);
        btnHistory    = findViewById(R.id.btnHistory);
        btnSettings   = findViewById(R.id.btnSettings);
        viewBodyGray  = findViewById(R.id.viewBodyGray);
        viewBodyWater = findViewById(R.id.viewBodyWater);
        lvToday       = findViewById(R.id.lvToday);

        dbHelper = DatabaseHelper.getInstance(this);

        // Body xám
        GradientDrawable grayBg = new GradientDrawable();
        grayBg.setShape(GradientDrawable.RECTANGLE);
        grayBg.setColor(Color.parseColor("#CFD8DC"));
        grayBg.setCornerRadii(new float[]{
                70, 70, 70, 70, 20, 20, 20, 20});
        viewBodyGray.setBackground(grayBg);

        // ListView
        todayList = new ArrayList<>();
        todayAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, todayList);
        lvToday.setAdapter(todayAdapter);

        SharedPreferences prefs = getSharedPreferences(
                "WaterPrefs", MODE_PRIVATE);
        goal = prefs.getInt("goal", 2000);

        btnDrink.setOnClickListener(v ->
                startActivity(new Intent(this,
                        DrinkActivity.class)));
        btnHistory.setOnClickListener(v ->
                startActivity(new Intent(this,
                        HistoryActivity.class)));
        btnSettings.setOnClickListener(v ->
                startActivity(new Intent(this,
                        SettingsActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        SharedPreferences prefs = getSharedPreferences(
                "WaterPrefs", MODE_PRIVATE);
        goal = prefs.getInt("goal", 2000);
        updateUI();
        checkBadges();
    }

    private void updateUI() {
        int current = dbHelper.getTodayTotal();
        int percent = goal > 0 ? (current * 100 / goal) : 0;
        if (percent > 100) percent = 100;

        // Text
        txtCurrentMl.setText(current + "ml"
                + (percent >= 100 ? " 🎉" : ""));
        txtPercent.setText("Uống Nước • " + percent
                + "% mục tiêu");
        txtPercentBig.setText(percent + "%");

        // 🔥 Streak
        int streak = dbHelper.getStreak(goal);
        if (streak > 0) {
            txtStreak.setVisibility(View.VISIBLE);
            txtStreak.setText("🔥 " + streak + " ngày liên tục");
        } else {
            txtStreak.setVisibility(View.GONE);
        }

        // ✨ Animation nước dâng
        final int p = percent;
        viewBodyGray.post(() -> {
            int totalH = viewBodyGray.getHeight();
            if (totalH <= 0) return;

            int targetH = (totalH * p) / 100;

            // Animate từ chiều cao cũ → mới
            ValueAnimator anim = ValueAnimator.ofInt(
                    lastWaterHeight, targetH);
            anim.setDuration(800);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(animation -> {
                int val = (int) animation.getAnimatedValue();
                viewBodyWater.getLayoutParams().height = val;
                viewBodyWater.requestLayout();
            });
            anim.start();
            lastWaterHeight = targetH;

            // Background gradient cho nước
            GradientDrawable waterBg = new GradientDrawable(
                    GradientDrawable.Orientation.BOTTOM_TOP,
                    new int[]{
                            Color.parseColor("#0288D1"),
                            Color.parseColor("#29B6F6")});
            float[] radii = p >= 95
                    ? new float[]{70,70,70,70,20,20,20,20}
                    : new float[]{10,10,10,10,20,20,20,20};
            waterBg.setCornerRadii(radii);
            viewBodyWater.setBackground(waterBg);
        });

        // Lịch sử hôm nay
        todayList.clear();
        Cursor c = dbHelper.getTodayHistory();
        while (c.moveToNext()) {
            int ml = c.getInt(c.getColumnIndexOrThrow(
                    DatabaseHelper.COL_ML));
            String time = c.getString(c.getColumnIndexOrThrow(
                    DatabaseHelper.COL_TIME));
            todayList.add("🥤 " + ml + "ml          " + time);
        }
        c.close();
        todayAdapter.notifyDataSetChanged();
    }

    // 🏆 Kiểm tra huy hiệu
    private void checkBadges() {
        int current = dbHelper.getTodayTotal();
        int streak = dbHelper.getStreak(goal);
        int totalDays = dbHelper.getTotalDaysTracked();

        // Uống đủ lần đầu
        if (current >= goal && !dbHelper.hasBadge("first_goal")) {
            dbHelper.unlockBadge("first_goal",
                    "🎯 Lần đầu đạt mục tiêu!");
            showBadgeToast("🎯 Huy hiệu mới: Lần đầu đạt mục tiêu!");
        }

        // Uống 2L+
        if (current >= 2000 && !dbHelper.hasBadge("2l_club")) {
            dbHelper.unlockBadge("2l_club",
                    "💧 Câu lạc bộ 2 lít!");
            showBadgeToast("💧 Huy hiệu mới: Câu lạc bộ 2 lít!");
        }

        // Streak 7 ngày
        if (streak >= 7 && !dbHelper.hasBadge("streak_7")) {
            dbHelper.unlockBadge("streak_7",
                    "🔥 7 ngày liên tục!");
            showBadgeToast("🔥 Huy hiệu mới: 7 ngày liên tục!");
        }

        // Streak 30 ngày
        if (streak >= 30 && !dbHelper.hasBadge("streak_30")) {
            dbHelper.unlockBadge("streak_30",
                    "🏆 30 ngày liên tục!");
            showBadgeToast("🏆 Huy hiệu mới: 30 ngày liên tục!");
        }

        // 30 ngày sử dụng
        if (totalDays >= 30 && !dbHelper.hasBadge("veteran")) {
            dbHelper.unlockBadge("veteran",
                    "⭐ Người dùng kỳ cựu!");
            showBadgeToast("⭐ Huy hiệu mới: Người dùng kỳ cựu!");
        }
    }

    private void showBadgeToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}