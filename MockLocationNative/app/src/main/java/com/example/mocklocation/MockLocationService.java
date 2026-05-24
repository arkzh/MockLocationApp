package com.example.mocklocation;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class MockLocationService extends Service {
    private static final String TAG = "MockLocationService";
    private static final String CHANNEL_ID = "mock_location_channel";
    private static final int NOTIFICATION_ID = 1;
    private static final long UPDATE_INTERVAL = 2000; // 2秒更新一次

    private LocationManager locationManager;
    private Handler updateHandler;
    private Runnable updateRunnable;
    private boolean isRunning = false;

    private double longitude;
    private double latitude;
    private double altitude;

    @Override
    public void onCreate() {
        super.onCreate();
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        updateHandler = new Handler(Looper.getMainLooper());
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            return START_NOT_STICKY;
        }

        longitude = intent.getDoubleExtra("longitude", 0);
        latitude = intent.getDoubleExtra("latitude", 0);
        altitude = intent.getDoubleExtra("altitude", 0);

        startMockLocation();

        return START_STICKY;
    }

    private void startMockLocation() {
        try {
            // 检查是否允许模拟位置
            if (!isMockLocationEnabled()) {
                Log.e(TAG, "Mock location is not enabled in developer options");
                stopSelf();
                return;
            }

            // 添加测试提供者
            try {
                locationManager.addTestProvider(
                        LocationManager.GPS_PROVIDER,
                        false,  // requiresNetwork
                        false,  // requiresSatellite
                        false,  // requiresCell
                        false,  // hasMonetaryCost
                        true,   // supportsAltitude
                        true,   // supportsSpeed
                        true,   // supportsBearing
                        android.location.Criteria.POWER_LOW,
                        android.location.Criteria.ACCURACY_FINE
                );
            } catch (IllegalArgumentException e) {
                // 提供者可能已经存在
                Log.d(TAG, "Provider already exists: " + e.getMessage());
            }

            // 启用测试提供者
            locationManager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, true);

            // 设置初始位置
            setMockLocation();

            // 启动前台服务
            startForeground(NOTIFICATION_ID, createNotification());

            isRunning = true;

            // 定期更新位置
            updateRunnable = new Runnable() {
                @Override
                public void run() {
                    if (isRunning) {
                        setMockLocation();
                        updateHandler.postDelayed(this, UPDATE_INTERVAL);
                    }
                }
            };
            updateHandler.postDelayed(updateRunnable, UPDATE_INTERVAL);

            Log.d(TAG, "Mock location started: " + latitude + ", " + longitude);

        } catch (SecurityException e) {
            Log.e(TAG, "SecurityException: " + e.getMessage());
            stopSelf();
        } catch (Exception e) {
            Log.e(TAG, "Exception: " + e.getMessage());
            stopSelf();
        }
    }

    private void setMockLocation() {
        try {
            Location mockLocation = new Location(LocationManager.GPS_PROVIDER);
            mockLocation.setLatitude(latitude);
            mockLocation.setLongitude(longitude);
            mockLocation.setAltitude(altitude);
            mockLocation.setAccuracy(5.0f);
            mockLocation.setTime(System.currentTimeMillis());

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                mockLocation.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
            }

            mockLocation.setSpeed(0.0f);
            mockLocation.setBearing(0.0f);

            locationManager.setTestProviderLocation(LocationManager.GPS_PROVIDER, mockLocation);

            // 同时更新网络提供者
            try {
                locationManager.setTestProviderLocation(LocationManager.NETWORK_PROVIDER, mockLocation);
            } catch (Exception e) {
                // 网络提供者可能不存在
            }

        } catch (SecurityException e) {
            Log.e(TAG, "SecurityException in setMockLocation: " + e.getMessage());
        }
    }

    private boolean isMockLocationEnabled() {
        try {
            return Settings.Secure.getInt(getContentResolver(), 
                    Settings.Secure.ALLOW_MOCK_LOCATION) == 1;
        } catch (Settings.SettingNotFoundException e) {
            // Android 6.0+ 可能没有这个设置
            return true;
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "模拟位置服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("正在运行模拟位置服务");
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    private Notification createNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("模拟位置运行中")
                .setContentText(String.format("位置: %.4f, %.4f", latitude, longitude))
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;

        if (updateHandler != null && updateRunnable != null) {
            updateHandler.removeCallbacks(updateRunnable);
        }

        try {
            locationManager.removeTestProvider(LocationManager.GPS_PROVIDER);
        } catch (Exception e) {
            Log.e(TAG, "Error removing test provider: " + e.getMessage());
        }

        Log.d(TAG, "Mock location stopped");
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
