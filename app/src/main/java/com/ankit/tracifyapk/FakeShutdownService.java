package com.ankit.tracifyapk;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.os.*;
import android.provider.Settings;
import android.util.Log;
import android.view.*;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FakeShutdownService extends Service {

    private static final String TAG = "TRACIFY_FAKE_SHUTDOWN";
    private static final String CHANNEL_ID = "shutdown_channel";
    private static final int NOTIFICATION_ID = 3;

    private WindowManager windowManager;
    private View fakeView;

    private Handler handler;
    private TextView tvTime;
    private TextView tvBattery;

    private BroadcastReceiver batteryReceiver;
    private boolean isOverlayAdded = false;

    @Override
    public void onCreate() {
        super.onCreate();

        try {
            handler = new Handler(Looper.getMainLooper());

            // Foreground Service Start
            startForeground(NOTIFICATION_ID,createNotification());

            // Firebase status update
            FirebaseHelper.updateStatus(this,"fake_shutdown_active");

            FirebaseHelper.updateLastSeen(this);

            // Overlay permission check
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {

                Log.e(TAG, "Overlay permission missing");
                stopSelf();
                return;
            }

            // Window Manager
            windowManager =(WindowManager) getSystemService(WINDOW_SERVICE);

            if (windowManager == null) {
                Log.e(TAG,"WindowManager is null");
                stopSelf();
                return;
            }

            // Inflate UI
            fakeView = LayoutInflater.from(this)
                    .inflate(R.layout.layout_fake_shutdown,null);

            if (fakeView ==null) {
                Log.e(TAG, "Fake View inflate failed");
                stopSelf();
                return;
            }

            // Bind views
            tvTime =fakeView.findViewById(R.id.tvFakeTime);

            tvBattery =fakeView.findViewById(R.id.tvBatteryFake);

            // Overlay type
            int layoutFlag;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                layoutFlag =WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
            } else {
                layoutFlag =WindowManager.LayoutParams.TYPE_PHONE;
            }

            // Strong overlay params
            WindowManager.LayoutParams params =new WindowManager.LayoutParams(
                            WindowManager.LayoutParams.MATCH_PARENT,
                            WindowManager.LayoutParams.MATCH_PARENT,
                            layoutFlag,

                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                                    | WindowManager.LayoutParams.FLAG_FULLSCREEN
                                    | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                                    | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                            PixelFormat.TRANSLUCENT);

            // Add overlay
            windowManager.addView(fakeView,params);
            isOverlayAdded = true;

            // Block touch
            fakeView.setOnTouchListener((v, event) -> true);

            // Disable BACK + interaction
            fakeView.setFocusableInTouchMode(true);
            fakeView.requestFocus();

            fakeView.setOnKeyListener((v, keyCode, event) -> true);

            // Start live updates
            startClock();
            startBatteryUpdates();

            Log.d(TAG, "FakeShutdownService Started");

        } catch (Exception e) {
            Log.e(TAG,"Service Start Error: " + e.getMessage());
            stopSelf();
        }
    }

    @Override
    public int onStartCommand(Intent intent,int flags,int startId){
        return START_STICKY;
    }

    private Notification createNotification() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =new NotificationChannel(CHANNEL_ID, "Fake Shutdown Protection",NotificationManager.IMPORTANCE_LOW);

            NotificationManager manager =getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        return new NotificationCompat.Builder(this,CHANNEL_ID)
                .setContentTitle("Shutdown Protection Active")
                .setContentText("Device restricted mode enabled")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .setAutoCancel(false)
                .build();
    }
    private void startClock() {

        handler.post(new Runnable() {
            @Override
            public void run() {

                try {
                    String time =new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date());
                    if (tvTime != null) {
                        tvTime.setText(time);
                    }
                    handler.postDelayed(this,1000);
                } catch (Exception e) {
                    Log.e(TAG,"Clock Error: " + e.getMessage());
                }
            }
        });
    }
    private void startBatteryUpdates() {

        batteryReceiver =new BroadcastReceiver() {
            @Override
            public void onReceive(Context context,Intent intent){
                try {
                    int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
                    if (tvBattery != null && level >= 0) {
                        tvBattery.setText("🔋" + level + "%");
                    }
                } catch (Exception e) {
                    Log.e(TAG,"Battery Error: " + e.getMessage());
                }
            }
        };
        registerReceiver(batteryReceiver,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        try {
            // Firebase reset
            FirebaseHelper.updateStatus(this,"active");

            FirebaseHelper.updateLastSeen(this);

            // Remove overlay
            if (isOverlayAdded && fakeView != null && windowManager != null) {

                windowManager.removeView(fakeView);
                fakeView = null;
                isOverlayAdded = false;
            }

            // Unregister battery receiver
            if (batteryReceiver != null) {
                unregisterReceiver(batteryReceiver);
                batteryReceiver = null;
            }

            // Remove handler callbacks
            if (handler != null) {
                handler.removeCallbacksAndMessages(null);
            }
            Log.d(TAG,"FakeShutdownService Destroyed");

        } catch (Exception e) {
            Log.e(TAG,"Cleanup Error:" + e.getMessage());
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}