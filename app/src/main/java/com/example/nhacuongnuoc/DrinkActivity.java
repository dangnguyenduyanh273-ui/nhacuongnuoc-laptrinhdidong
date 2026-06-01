package com.example.nhacuongnuoc;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class DrinkActivity extends AppCompatActivity {

    Button btn150, btn200, btn250, btn330, btn500;
    Button btnAddWater, btnClose;
    EditText edtCustomMl;
    int selectedMl = 250;
    Button lastSelected;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_drink);

        btn150 = findViewById(R.id.btn150);
        btn200 = findViewById(R.id.btn200);
        btn250 = findViewById(R.id.btn250);
        btn330 = findViewById(R.id.btn330);
        btn500 = findViewById(R.id.btn500);
        btnAddWater = findViewById(R.id.btnAddWater);
        btnClose = findViewById(R.id.btnClose);
        edtCustomMl = findViewById(R.id.edtCustomMl);

        lastSelected = btn250; // Mặc định chọn 250

        // Xử lý chọn lượng nước
        View.OnClickListener amountClick =
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        // Reset nút cũ
                        if (lastSelected != null) {
                            lastSelected.setBackgroundResource(
                                    R.drawable.bg_amount_normal);
                            lastSelected.setTextColor(0xFF555555);
                        }

                        // Highlight nút mới
                        Button btn = (Button) v;
                        btn.setBackgroundResource(
                                R.drawable.bg_amount_selected);
                        btn.setTextColor(0xFFFFFFFF);
                        lastSelected = btn;

                        // Lấy số ml
                        String text = btn.getText().toString()
                                .replace("ml", "");
                        selectedMl = Integer.parseInt(text);
                        edtCustomMl.setText(String.valueOf(selectedMl));
                    }
                };

        btn150.setOnClickListener(amountClick);
        btn200.setOnClickListener(amountClick);
        btn250.setOnClickListener(amountClick);
        btn330.setOnClickListener(amountClick);
        btn500.setOnClickListener(amountClick);

        // Nút thêm nước
        btnAddWater.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String input = edtCustomMl.getText()
                        .toString().trim();
                int ml = input.isEmpty() ? selectedMl
                        : Integer.parseInt(input);

                if (ml <= 0 || ml > 2000) {
                    Toast.makeText(DrinkActivity.this,
                            "Nhập từ 1 đến 2000ml!",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                // Lưu vào SQLite
                DatabaseHelper db = DatabaseHelper
                        .getInstance(DrinkActivity.this);
                db.addWater(ml);

                Toast.makeText(DrinkActivity.this,
                        "Đã thêm " + ml + "ml 💧",
                        Toast.LENGTH_SHORT).show();

                finish(); // Quay lại MainActivity
            }
        });

        // Nút đóng
        btnClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}