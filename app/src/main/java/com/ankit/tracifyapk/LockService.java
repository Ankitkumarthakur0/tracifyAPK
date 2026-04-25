package com.ankit.tracifyapk;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.security.SecureRandom;

public class LockService extends Service {

    private static final String TAG = "TRACIFY_LOCK";
    private static final String CHANNEL_ID = "lock_service_channel";
    private static final int NOTIFICATION_ID = 4;

    private WindowManager windowManager;
    private View lockView;
    private boolean isOverlayAdded = false;

    private String dynamicUnlockCode;

    @Override
    public void onCreate() {
        super.onCreate();

        try {
            // Foreground service start
            startForeground(NOTIFICATION_ID,createNotification());

            // Firebase status update
            FirebaseHelper.updateLockStatus(this,true);

            FirebaseHelper.updateStatus(this,"device_locked");

            FirebaseHelper.updateLastSeen(this);

            // Generate strong recovery key
            dynamicUnlockCode =generateSecureKey(12);

            Log.d(TAG,"Recovery Key:" + dynamicUnlockCode);


            // Send this key to dashboard / backend securely
            // Overlay permission check

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {

                Log.e(TAG,"Overlay permission missing");
                stopSelf();
                return;
            }
            // WindowManager init
            windowManager =(WindowManager) getSystemService(WINDOW_SERVICE);

            if (windowManager == null) {
                Log.e(TAG,"WindowManager is null");
                stopSelf();
                return;
            }

            // Inflate layout
            lockView = LayoutInflater.from(this).inflate(R.layout.layout_fake_lock,null);

            if (lockView == null) {
                Log.e(TAG,"Lock layout inflate failed");
                stopSelf();
                return;
            }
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
                                    | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);

            // Add overlay
            windowManager.addView(lockView,params);
            isOverlayAdded = true;

            // Disable touch outside
            lockView.setOnTouchListener((v, event) -> true);

            // Disable BACK button
            lockView.setFocusableInTouchMode(true);
            lockView.requestFocus();

            lockView.setOnKeyListener((v, keyCode, event) -> true);

            // UI binding
            EditText etCode =lockView.findViewById(R.id.etUnlockCode);

            Button btnUnlock =lockView.findViewById(R.id.btnUnlock);

            // Unlock logic
            btnUnlock.setOnClickListener(v -> {

                try {
                    String enteredCode =etCode.getText().toString().trim();

                    if (enteredCode.equals(dynamicUnlockCode)) {
                        Toast.makeText(this,"Unlocked Successfully",Toast.LENGTH_SHORT).show();

                        FirebaseHelper.updateLockStatus(this,false);
                        FirebaseHelper.updateStatus(this,"device_unlocked");
                        FirebaseHelper.updateLastSeen(this);
                        stopSelf();

                    } else {
                        Toast.makeText(this,"Wrong Recovery Key",Toast.LENGTH_SHORT).show();
                        FirebaseHelper.updateStatus(this,"wrong_unlock_attempt");
                    }

                } catch (Exception e) {
                    Log.e(TAG,"Unlock Error:" + e.getMessage());
                }
            });

            Log.d(TAG,"LockService Started");

        } catch (Exception e) {
            Log.e(TAG,"LockService Error:" + e.getMessage());
            stopSelf();
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

   //Foreground notification
    private Notification createNotification() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =new NotificationChannel(CHANNEL_ID,"Lock Screen Protection",NotificationManager.IMPORTANCE_LOW);

            NotificationManager manager =getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        return new NotificationCompat.Builder(this,CHANNEL_ID
        )
                .setContentTitle("Tracify Security Active")
                .setContentText("Device is locked")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .setAutoCancel(false)
                .build();
    }

    //Secure Recovery Key Generator
    private String generateSecureKey(int length) {

        String chars ="ABCDEFGHIJKLMNOPQRSTUVWXYZ" + "abcdefghijklmnopqrstuvwxyz" + "0123456789" + "@#$*!&%";

        StringBuilder builder = new StringBuilder();

        SecureRandom random = new SecureRandom();

        for (int i = 0; i < length; i++) {
            builder.append(chars.charAt(random.nextInt(chars.length())));
        }
        return builder.toString();
    }
    @Override
    public void onDestroy() {
        super.onDestroy();

        try {
            // Safe overlay removal
            if (isOverlayAdded && lockView != null && windowManager != null) {

                windowManager.removeView(lockView);
                lockView = null;
                isOverlayAdded = false;
            }

            FirebaseHelper.updateLastSeen(this);

            Log.d(TAG,"LockService Destroyed");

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