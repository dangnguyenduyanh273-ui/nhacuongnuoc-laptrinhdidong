package com.example.nhacuongnuoc;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SetupActivity extends AppCompatActivity {

    TextView txtGoal, txtGender, txtGenderIcon;
    TextView txtWeight, txtActivity, txtActivityIcon;
    TextView txtWeather, txtWeatherIcon, txtCustomGoal;
    Button btnWeightMinus, btnWeightPlus, btnStart;
    LinearLayout layoutGender, layoutActivity, layoutWeather;
    LinearLayout layoutCustomInput;
    EditText edtCustomGoal;

    // Dữ liệu
    int genderIndex = 0; // 0=Nam, 1=Nữ
    int weight = 60;
    int activityIndex = 1; // 0=Ít, 1=Tương đối, 2=Tích cực
    int weatherIndex = 0;  // 0=Ôn hòa, 1=Nóng, 2=Lạnh
    boolean isCustomGoal = false;

    String[] genders = {"Nam giới", "Nữ giới"};
    String[] genderIcons = {"🧔", "👩"};
    String[] activities = {"Ít hoạt động", "Hoạt động tương đối",
            "Hoạt động tích cực"};
    String[] activityIcons = {"🛋️", "👟", "🏃"};
    String[] weathers = {"Ôn hòa", "Nóng", "Lạnh"};
    String[] weatherIcons = {"⛅", "☀️", "❄️"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Kiểm tra đã setup chưa → nếu rồi thì vào Main luôn
        SharedPreferences prefs = getSharedPreferences(
                "WaterPrefs", MODE_PRIVATE);
        if (prefs.getBoolean("setupDone", false)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_setup);

        // Ánh xạ view
        txtGoal = findViewById(R.id.txtGoal);
        txtGender = findViewById(R.id.txtGender);
        txtGenderIcon = findViewById(R.id.txtGenderIcon);
        txtWeight = findViewById(R.id.txtWeight);
        txtActivity = findViewById(R.id.txtActivity);
        txtActivityIcon = findViewById(R.id.txtActivityIcon);
        txtWeather = findViewById(R.id.txtWeather);
        txtWeatherIcon = findViewById(R.id.txtWeatherIcon);
        txtCustomGoal = findViewById(R.id.txtCustomGoal);
        btnWeightMinus = findViewById(R.id.btnWeightMinus);
        btnWeightPlus = findViewById(R.id.btnWeightPlus);
        btnStart = findViewById(R.id.btnStart);
        layoutGender = findViewById(R.id.layoutGender);
        layoutActivity = findViewById(R.id.layoutActivity);
        layoutWeather = findViewById(R.id.layoutWeather);
        layoutCustomInput = findViewById(R.id.layoutCustomInput);
        edtCustomGoal = findViewById(R.id.edtCustomGoal);

        // Cập nhật giao diện ban đầu
        updateGoal();

        // ===== GIỚI TÍNH (nhấn để đổi) =====
        layoutGender.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                genderIndex = (genderIndex + 1) % 2;
                txtGender.setText(genders[genderIndex]);
                txtGenderIcon.setText(genderIcons[genderIndex]);
                updateGoal();
            }
        });

        // ===== CÂN NẶNG =====
        btnWeightMinus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (weight > 30) {
                    weight -= 5;
                    txtWeight.setText(weight + "kg");
                    updateGoal();
                }
            }
        });

        btnWeightPlus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (weight < 200) {
                    weight += 5;
                    txtWeight.setText(weight + "kg");
                    updateGoal();
                }
            }
        });

        // ===== HOẠT ĐỘNG (nhấn để đổi) =====
        layoutActivity.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                activityIndex = (activityIndex + 1) % 3;
                txtActivity.setText(activities[activityIndex]);
                txtActivityIcon.setText(activityIcons[activityIndex]);
                updateGoal();
            }
        });

        // ===== THỜI TIẾT (nhấn để đổi) =====
        layoutWeather.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                weatherIndex = (weatherIndex + 1) % 3;
                txtWeather.setText(weathers[weatherIndex]);
                txtWeatherIcon.setText(weatherIcons[weatherIndex]);
                updateGoal();
            }
        });

        // ===== MỤC TIÊU TÙY CHỈNH =====
        txtCustomGoal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isCustomGoal = !isCustomGoal;
                if (isCustomGoal) {
                    layoutCustomInput.setVisibility(View.VISIBLE);
                    txtCustomGoal.setText("TỰ ĐỘNG TÍNH");
                } else {
                    layoutCustomInput.setVisibility(View.GONE);
                    txtCustomGoal.setText("MỤC TIÊU TÙY CHỈNH");
                    updateGoal();
                }
            }
        });

        // ===== NÚT BẮT ĐẦU =====
        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int goal;
                if (isCustomGoal) {
                    String input = edtCustomGoal.getText()
                            .toString().trim();
                    goal = input.isEmpty() ? 2000
                            : Integer.parseInt(input);
                } else {
                    goal = calculateGoal();
                }

                // Lưu vào SharedPreferences
                SharedPreferences prefs = getSharedPreferences(
                        "WaterPrefs", MODE_PRIVATE);
                SharedPreferences.Editor editor = prefs.edit();
                editor.putBoolean("setupDone", true);
                editor.putInt("goal", goal);
                editor.putString("gender", genders[genderIndex]);
                editor.putInt("weight", weight);
                editor.putString("activity",
                        activities[activityIndex]);
                editor.putString("weather",
                        weathers[weatherIndex]);
                editor.apply();

                // Chuyển sang MainActivity
                startActivity(new Intent(
                        SetupActivity.this,
                        MainActivity.class));
                finish();
            }
        });
    }

    // ===== TÍNH MỤC TIÊU TỰ ĐỘNG =====
    private int calculateGoal() {
        double base = weight * 30.0;

        // Giới tính
        if (genderIndex == 1) base *= 0.9; // Nữ

        // Hoạt động
        if (activityIndex == 0) base *= 0.85;      // Ít
        else if (activityIndex == 2) base *= 1.2;   // Tích cực

        // Thời tiết
        if (weatherIndex == 1) base *= 1.15;  // Nóng
        else if (weatherIndex == 2) base *= 0.9; // Lạnh

        // Làm tròn đến 100
        return (int) (Math.round(base / 100.0) * 100);
    }

    // ===== CẬP NHẬT SỐ ML HIỂN THỊ =====
    private void updateGoal() {
        if (!isCustomGoal) {
            int goal = calculateGoal();
            txtGoal.setText(goal + "ml");
        }
    }
}