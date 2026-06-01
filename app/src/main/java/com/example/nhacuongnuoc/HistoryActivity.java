package com.example.nhacuongnuoc;

import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class HistoryActivity extends AppCompatActivity {

    TextView txtTodayPercent, txtHistoryTotal, txtHistoryDate;
    LinearLayout layoutChart, layoutHistoryList, layoutStats,
            layoutBadges;
    DatabaseHelper dbHelper;
    int goal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        txtTodayPercent = findViewById(R.id.txtTodayPercent);
        txtHistoryTotal = findViewById(R.id.txtHistoryTotal);
        txtHistoryDate  = findViewById(R.id.txtHistoryDate);
        layoutChart     = findViewById(R.id.layoutChart);
        layoutHistoryList = findViewById(R.id.layoutHistoryList);
        layoutStats     = findViewById(R.id.layoutStats);
        layoutBadges    = findViewById(R.id.layoutBadges);

        dbHelper = DatabaseHelper.getInstance(this);

        SharedPreferences prefs = getSharedPreferences(
                "WaterPrefs", MODE_PRIVATE);
        goal = prefs.getInt("goal", 2000);

        findViewById(R.id.btnCloseHistory)
                .setOnClickListener(v -> finish());

        loadData();
    }

    private void loadData() {
        int todayTotal = dbHelper.getTodayTotal();
        int percent = goal > 0 ? (todayTotal * 100 / goal) : 0;
        txtTodayPercent.setText(Math.min(percent, 100) + "%");
        txtHistoryTotal.setText("Tổng: " + todayTotal + "ml");
        txtHistoryDate.setText("Hôm nay");

        buildChart();
        buildStats();
        buildHistoryList();
        buildBadges();
    }

    private void buildChart() {
        layoutChart.removeAllViews();
        int[] totals = dbHelper.getLast7DaysTotals();
        int maxVal = goal;
        for (int t : totals)
            if (t > maxVal) maxVal = t;

        for (int i = 0; i < 7; i++) {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_MONTH, -(6 - i));
            String[] vn = {"CN","T2","T3","T4","T5","T6","T7"};
            String dayName = vn[c.get(Calendar.DAY_OF_WEEK) - 1];

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.BOTTOM
                    | Gravity.CENTER_HORIZONTAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1));

            if (totals[i] > 0) {
                TextView tv = new TextView(this);
                tv.setText(String.format("%.1f",
                        totals[i] / 1000.0) + "L");
                tv.setTextSize(9);
                tv.setTextColor(Color.parseColor("#1565C0"));
                tv.setGravity(Gravity.CENTER);
                col.addView(tv);
            }

            View bar = new View(this);
            int h = maxVal > 0 ? Math.max(4,
                    (int)(100.0 * totals[i] / maxVal)) : 4;
            LinearLayout.LayoutParams bp =
                    new LinearLayout.LayoutParams(28, h);
            bp.setMargins(0, 4, 0, 4);
            bar.setLayoutParams(bp);

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(8);
            boolean reached = totals[i] >= goal;
            bg.setColor(Color.parseColor(
                    totals[i] > 0
                            ? (reached ? "#4CAF50" : "#29B6F6")
                            : "#E0E0E0"));
            bar.setBackground(bg);
            col.addView(bar);

            TextView td = new TextView(this);
            td.setText(dayName);
            td.setTextSize(11);
            td.setTextColor(Color.parseColor("#78909C"));
            td.setGravity(Gravity.CENTER);
            col.addView(td);

            layoutChart.addView(col);
        }
    }

    // 📊 Thống kê nâng cao
    private void buildStats() {
        layoutStats.removeAllViews();

        String[][] stats = {
                {"📊 Trung bình tuần",
                        dbHelper.getWeekAverage() + "ml"},
                {"📅 Trung bình tháng",
                        dbHelper.getMonthAverage() + "ml"},
                {"🏆 Ngày tốt nhất",
                        dbHelper.getBestDay()},
                {"📆 Số ngày đã theo dõi",
                        dbHelper.getTotalDaysTracked() + " ngày"},
                {"🔥 Streak hiện tại",
                        dbHelper.getStreak(goal) + " ngày"},
        };

        for (String[] s : stats) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 8, 0, 8);

            TextView label = new TextView(this);
            label.setText(s[0]);
            label.setTextSize(14);
            label.setTextColor(Color.parseColor("#555555"));
            label.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            TextView value = new TextView(this);
            value.setText(s[1]);
            value.setTextSize(14);
            value.setTextColor(Color.parseColor("#1565C0"));
            value.setTextAlignment(View.TEXT_ALIGNMENT_TEXT_END);

            row.addView(label);
            row.addView(value);
            layoutStats.addView(row);

            View div = new View(this);
            div.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1));
            div.setBackgroundColor(Color.parseColor("#F0F0F0"));
            layoutStats.addView(div);
        }
    }

    // 🏆 Huy hiệu
    private void buildBadges() {
        layoutBadges.removeAllViews();
        Cursor c = dbHelper.getAllBadges();
        if (c.getCount() == 0) {
            TextView tv = new TextView(this);
            tv.setText("Chưa có huy hiệu. Hãy uống nước đều đặn!");
            tv.setTextSize(14);
            tv.setTextColor(Color.parseColor("#999999"));
            layoutBadges.addView(tv);
        }
        while (c.moveToNext()) {
            String name = c.getString(c.getColumnIndexOrThrow(
                    DatabaseHelper.COL_BADGE_NAME));
            String date = c.getString(c.getColumnIndexOrThrow(
                    DatabaseHelper.COL_BADGE_DATE));

            TextView tv = new TextView(this);
            tv.setText(name + "  (" + date + ")");
            tv.setTextSize(15);
            tv.setTextColor(Color.parseColor("#333333"));
            tv.setPadding(0, 8, 0, 8);
            layoutBadges.addView(tv);
        }
        c.close();
    }

    private void buildHistoryList() {
        layoutHistoryList.removeAllViews();
        Cursor c = dbHelper.getTodayHistory();
        while (c.moveToNext()) {
            int ml = c.getInt(c.getColumnIndexOrThrow(
                    DatabaseHelper.COL_ML));
            String time = c.getString(c.getColumnIndexOrThrow(
                    DatabaseHelper.COL_TIME));

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 12, 0, 12);

            TextView info = new TextView(this);
            info.setText("🥤 " + ml + "ml");
            info.setTextSize(15);
            info.setTextColor(Color.parseColor("#1565C0"));
            info.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            TextView t = new TextView(this);
            t.setText(time);
            t.setTextSize(14);
            t.setTextColor(Color.parseColor("#78909C"));

            row.addView(info);
            row.addView(t);
            layoutHistoryList.addView(row);

            View div = new View(this);
            div.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1));
            div.setBackgroundColor(Color.parseColor("#F0F0F0"));
            layoutHistoryList.addView(div);
        }
        c.close();
    }
}