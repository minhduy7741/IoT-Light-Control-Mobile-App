package com.example.iot3;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends AppCompatActivity {

    private final String esp8266Ip = "http://192.168.218.100";  // IP của ESP8266
    private Handler handler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Kiểm tra trạng thái đăng nhập
        SharedPreferences sharedPreferences = getSharedPreferences("AuthPrefs", MODE_PRIVATE);
        boolean isLoggedIn = sharedPreferences.getBoolean("isLoggedIn", false);

        if (!isLoggedIn) {
            // Chuyển về LoginActivity nếu chưa đăng nhập
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
            return;
        }

        // Hiển thị giao diện chính
        setContentView(R.layout.activity_main);

        Button btnOn = findViewById(R.id.btnOn);
        Button btnOff = findViewById(R.id.btnOff);
        Button btnScheduleOn = findViewById(R.id.btnScheduleOn);
        Button btnScheduleOff = findViewById(R.id.btnScheduleOff);
        Button btnLogout = findViewById(R.id.btnLogout);
        EditText etDelayTime = findViewById(R.id.etDelayTime); // Nhập thời gian hẹn giờ

        // Xử lý sự kiện "Bật"
        btnOn.setOnClickListener(v -> new Thread(() -> {
            boolean result = sendRequest(esp8266Ip + "/on");
            runOnUiThread(() -> showToast(result, "Bật đèn thành công!", "Bật đèn thất bại!"));
        }).start());

        // Xử lý sự kiện "Tắt"
        btnOff.setOnClickListener(v -> new Thread(() -> {
            boolean result = sendRequest(esp8266Ip + "/off");
            runOnUiThread(() -> showToast(result, "Tắt đèn thành công!", "Tắt đèn thất bại!"));
        }).start());

        // Xử lý sự kiện "Hẹn giờ bật đèn"
        btnScheduleOn.setOnClickListener(v -> handleSchedule(etDelayTime, "/turnOn", "Đèn bật"));

        // Xử lý sự kiện "Hẹn giờ tắt đèn"
        btnScheduleOff.setOnClickListener(v -> handleSchedule(etDelayTime, "/turnOff", "Đèn tắt"));

        // Xử lý sự kiện "Đăng xuất"
        btnLogout.setOnClickListener(v -> {
            // Xóa trạng thái đăng nhập khỏi SharedPreferences
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.clear(); // Xóa dữ liệu đã lưu
            editor.apply(); // Lưu thay đổi

            // Chuyển về LoginActivity
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        });
    }

    // Gửi yêu cầu HTTP
    private boolean sendRequest(String urlStr) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection urlConnection = (HttpURLConnection) url.openConnection();
            urlConnection.setRequestMethod("GET");
            urlConnection.setConnectTimeout(5000); // 5 giây timeout kết nối
            urlConnection.setReadTimeout(5000);    // 5 giây timeout đọc
            urlConnection.connect();

            int responseCode = urlConnection.getResponseCode();
            return responseCode == HttpURLConnection.HTTP_OK; // True nếu mã phản hồi là 200
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // Xử lý logic hẹn giờ
    private void handleSchedule(EditText etDelayTime, String endpoint, String actionName) {
        String delayStr = etDelayTime.getText().toString().trim();
        if (delayStr.isEmpty()) {
            Toast.makeText(MainActivity.this, "Nhập thời gian hẹn giờ", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            int delayTimeInSeconds = Integer.parseInt(delayStr);
            if (delayTimeInSeconds <= 0) {
                Toast.makeText(MainActivity.this, "Thời gian phải lớn hơn 0", Toast.LENGTH_SHORT).show();
                return;
            }

            String url = esp8266Ip + endpoint + "?delay=" + delayTimeInSeconds;

            handler.postDelayed(() -> new Thread(() -> {
                boolean result = sendRequest(url);
                runOnUiThread(() -> showToast(result, actionName + " sau " + delayStr + " giây!", actionName + " thất bại!"));
            }).start(), delayTimeInSeconds * 1000); // Delay tính bằng milliseconds
        } catch (NumberFormatException e) {
            Toast.makeText(MainActivity.this, "Nhập số nguyên hợp lệ", Toast.LENGTH_SHORT).show();
        }
    }

    // Hiển thị thông báo Toast tùy thuộc kết quả
    private void showToast(boolean success, String successMessage, String failureMessage) {
        Toast.makeText(this, success ? successMessage : failureMessage, Toast.LENGTH_SHORT).show();
    }
}
