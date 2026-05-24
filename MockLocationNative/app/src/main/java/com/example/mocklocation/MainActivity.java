package com.example.mocklocation;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final String[] REQUIRED_PERMISSIONS = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    private EditText etLongitude, etLatitude, etAltitude;
    private Button btnToggle;
    private TextView tvStatus;
    private View statusDot;
    private CardView statusCard;

    private boolean isMocking = false;
    private Handler mockHandler = new Handler(Looper.getMainLooper());
    private Runnable mockRunnable;

    // 预设位置
    private static final double[][] PRESET_LOCATIONS = {
            {116.4074, 39.9042, 50},    // 北京天安门
            {121.4737, 31.2304, 10},    // 上海外滩
            {113.2644, 23.1291, 20},    // 广州塔
            {114.0579, 22.5431, 30}     // 深圳
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        checkPermissions();
    }

    private void initViews() {
        etLongitude = findViewById(R.id.etLongitude);
        etLatitude = findViewById(R.id.etLatitude);
        etAltitude = findViewById(R.id.etAltitude);
        btnToggle = findViewById(R.id.btnToggle);
        tvStatus = findViewById(R.id.tvStatus);
        statusDot = findViewById(R.id.statusDot);

        btnToggle.setOnClickListener(v -> toggleMockLocation());

        // 预设位置按钮
        findViewById(R.id.btnBeijing).setOnClickListener(v -> setPresetLocation(0));
        findViewById(R.id.btnShanghai).setOnClickListener(v -> setPresetLocation(1));
        findViewById(R.id.btnGuangzhou).setOnClickListener(v -> setPresetLocation(2));
        findViewById(R.id.btnShenzhen).setOnClickListener(v -> setPresetLocation(3));
    }

    private void setPresetLocation(int index) {
        etLongitude.setText(String.valueOf(PRESET_LOCATIONS[index][0]));
        etLatitude.setText(String.valueOf(PRESET_LOCATIONS[index][1]));
        etAltitude.setText(String.valueOf(PRESET_LOCATIONS[index][2]));
    }

    private void checkPermissions() {
        boolean allGranted = true;
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                allGranted = false;
                break;
            }
        }

        if (!allGranted) {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (!allGranted) {
                showPermissionDialog();
            }
        }
    }

    private void showPermissionDialog() {
        new AlertDialog.Builder(this)
                .setTitle("需要位置权限")
                .setMessage("此应用需要位置权限才能模拟GPS位置。请在设置中开启权限。")
                .setPositiveButton("去设置", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void toggleMockLocation() {
        if (isMocking) {
            stopMockLocation();
        } else {
            startMockLocation();
        }
    }

    private void startMockLocation() {
        // 验证输入
        String lonStr = etLongitude.getText().toString().trim();
        String latStr = etLatitude.getText().toString().trim();
        String altStr = etAltitude.getText().toString().trim();

        if (lonStr.isEmpty() || latStr.isEmpty()) {
            Toast.makeText(this, "请输入经度和纬度", Toast.LENGTH_SHORT).show();
            return;
        }

        double longitude, latitude, altitude;
        try {
            longitude = Double.parseDouble(lonStr);
            latitude = Double.parseDouble(latStr);
            altitude = altStr.isEmpty() ? 0 : Double.parseDouble(altStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "请输入有效的数字", Toast.LENGTH_SHORT).show();
            return;
        }

        // 验证范围
        if (longitude < -180 || longitude > 180) {
            Toast.makeText(this, "经度必须在 -180 到 180 之间", Toast.LENGTH_SHORT).show();
            return;
        }
        if (latitude < -90 || latitude > 90) {
            Toast.makeText(this, "纬度必须在 -90 到 90 之间", Toast.LENGTH_SHORT).show();
            return;
        }

        // 检查开发者选项
        if (!isDeveloperOptionsEnabled()) {
            showDeveloperOptionsDialog();
            return;
        }

        // 启动服务
        Intent serviceIntent = new Intent(this, MockLocationService.class);
        serviceIntent.putExtra("longitude", longitude);
        serviceIntent.putExtra("latitude", latitude);
        serviceIntent.putExtra("altitude", altitude);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        isMocking = true;
        updateUI(true);
        Toast.makeText(this, "模拟位置已启动", Toast.LENGTH_SHORT).show();
    }

    private void stopMockLocation() {
        Intent serviceIntent = new Intent(this, MockLocationService.class);
        stopService(serviceIntent);

        isMocking = false;
        updateUI(false);
        Toast.makeText(this, "模拟位置已停止", Toast.LENGTH_SHORT).show();
    }

    private void updateUI(boolean mocking) {
        if (mocking) {
            btnToggle.setText("停止模拟位置");
            btnToggle.setBackgroundResource(R.drawable.button_stop_gradient);
            tvStatus.setText("模拟位置运行中");
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.green));
            statusDot.setBackgroundResource(R.drawable.status_dot_active);
        } else {
            btnToggle.setText("开启模拟位置");
            btnToggle.setBackgroundResource(R.drawable.button_gradient);
            tvStatus.setText("模拟位置已关闭");
            tvStatus.setTextColor(ContextCompat.getColor(this, android.R.color.darker_gray));
            statusDot.setBackgroundResource(R.drawable.status_dot_inactive);
        }
    }

    private boolean isDeveloperOptionsEnabled() {
        try {
            return Settings.Secure.getInt(getContentResolver(), 
                    Settings.Secure.DEVELOPMENT_SETTINGS_ENABLED) == 1;
        } catch (Settings.SettingNotFoundException e) {
            return false;
        }
    }

    private void showDeveloperOptionsDialog() {
        new AlertDialog.Builder(this)
                .setTitle("需要开启开发者选项")
                .setMessage("请先在系统设置中开启开发者选项，并将此应用设为模拟位置应用。")
                .setPositiveButton("去设置", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
                    startActivity(intent);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isMocking) {
            stopMockLocation();
        }
    }
}
