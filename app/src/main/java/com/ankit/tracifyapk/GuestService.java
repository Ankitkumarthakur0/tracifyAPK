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

public class GuestService extends Service {

    private static final String TAG = "TRACIFY_GUEST";
    private static final String CHANNEL_ID = "guest_mode_channel";
    private static final int NOTIFICATION_ID = 2;

    private WindowManager windowManager;
    private View guestView;

    private Handler handler;
    private TextView tvTime;
    private TextView tvDate;
    private TextView tvBattery;

    private BroadcastReceiver batteryReceiver;
    private boolean isOverlayAdded = false;

    @Override
    public void onCreate() {
        super.onCreate();

        try {
            handler =new Handler(Looper.getMainLooper());

            // Foreground Service Start
            startForeground(NOTIFICATION_ID,createNotification());

            // Firebase status update
            FirebaseHelper.updateGuestMode(this,true);

            FirebaseHelper.updateStatus(this,"guest_mode_active");

            FirebaseHelper.updateLastSeen(this);

            // Overlay permission check
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {

                Log.e(TAG,"Overlay permission missing");stopSelf();
                return;
            }

            // WindowManager init
            windowManager =(WindowManager) getSystemService(WINDOW_SERVICE);

            if (windowManager == null) {
                Log.e(TAG,"WindowManager is null");
                stopSelf();
                return;
            }

            // Inflate Guest Layout
            guestView = LayoutInflater.from(this).inflate(R.layout.layout_guest_mode,null);

            if (guestView == null) {
                Log.e(TAG,"Guest layout inflate failed");
                stopSelf();
                return;
            }

            // Bind views
            tvTime =guestView.findViewById(R.id.tvTime);

            tvDate =guestView.findViewById(R.id.tvDate);

            tvBattery =guestView.findViewById(R.id.tvBattery);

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
                            layoutFlag,WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                                    | WindowManager.LayoutParams.FLAG_FULLSCREEN
                                    | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                                    | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);

            //Add overlay
            windowManager.addView(guestView,params);
            isOverlayAdded =true;

            // Freeze screen touch
            guestView.setOnTouchListener((v, event) -> true);

            // Disable back + navigation interaction
            guestView.setFocusableInTouchMode(true);
            guestView.requestFocus();

            guestView.setOnKeyListener((v, keyCode, event) -> true);

            // Start live updates
            startClock();
            startBatteryUpdates();

            Log.d(TAG,"GuestService Started");

        } catch (Exception e) {
            Log.e(TAG,"GuestService Error: " + e.getMessage());
            stopSelf();
        }
    }

    @Override
    public int onStartCommand(Intent intent,int flags,int startId) {
        return START_STICKY;
    }

    // Foreground Notification
    private Notification createNotification() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =new NotificationChannel(CHANNEL_ID,"Guest Mode Protection",NotificationManager.IMPORTANCE_LOW);

            NotificationManager manager =getSystemService(NotificationManager.class);

            if (manager!=null) {
                manager.createNotificationChannel(channel);
            }
        }

        return new NotificationCompat.Builder(this,CHANNEL_ID)
                .setContentTitle("Guest Mode Active")
                .setContentText("Device access restricted")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .setAutoCancel(false)
                .build();
    }

    //Live clock + date
    private void startClock() {

        handler.post(new Runnable() {
            @Override
            public void run() {
                try {
                    String time =new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date());
                    String date =new SimpleDateFormat("EEE, dd MMM yyyy",Locale.getDefault()).format(new Date());

                    if (tvTime != null) {
                        tvTime.setText(time);
                    }

                    if (tvDate != null) {
                        tvDate.setText(date);
                    }

                    handler.postDelayed(this,1000);

                } catch (Exception e) {
                    Log.e(TAG,"Clock Error:" + e.getMessage());
                }
            }
        });
    }

    //live battery update
    private void startBatteryUpdates() {

        batteryReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context,Intent intent) {
                try {
                    int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);

                    if (tvBattery != null && level >= 0) {
                        tvBattery.setText("Battery:" + level + "%");
                    }

                } catch (Exception e) {
                    Log.e(TAG,"Battery Error:" + e.getMessage());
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
            FirebaseHelper.updateGuestMode(this,false);

            FirebaseHelper.updateStatus(this,"active");

            FirebaseHelper.updateLastSeen(this);

            // Remove overlay safely
            if (isOverlayAdded && guestView != null && windowManager != null) {

                windowManager.removeView(guestView);
                guestView = null;
                isOverlayAdded = false;
            }

            // Remove battery receiver
            if (batteryReceiver != null) {
                unregisterReceiver(batteryReceiver);
                batteryReceiver = null;
            }

            // Remove handler callbacks
            if (handler != null) {
                handler.removeCallbacksAndMessages(null);
            }

            Log.d(TAG,"GuestService Destroyed");

        } catch (Exception e) {
            Log.e(TAG,"Cleanup Error: " + e.getMessage());
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}