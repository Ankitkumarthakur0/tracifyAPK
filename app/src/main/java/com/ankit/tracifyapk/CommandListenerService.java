package com.ankit.tracifyapk;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class CommandListenerService extends Service {

    private static final String TAG = "TRACIFY_COMMAND";
    private static final String CHANNEL_ID = "tracify_listener_channel";
    private static final int NOTIFICATION_ID = 101;

    private DatabaseReference commandRef;
    private ValueEventListener commandListener;

    @Override
    public void onCreate() {
        super.onCreate();

        try {
            // Foreground Service Start
            startForeground(NOTIFICATION_ID, createNotification());

            // Update status in Firebase
            FirebaseHelper.updateStatus(this, "active");
            FirebaseHelper.updateLastSeen(this);

            // Get saved deviceId
            SharedPreferences prefs = getSharedPreferences("Tracify",MODE_PRIVATE);

            String deviceId = prefs.getString("deviceId","default_device");

            if (deviceId == null || deviceId.isEmpty()) {
                Log.e(TAG, "Device ID not found");
                stopSelf();
                return;
            }

            // Firebase Command Path
            commandRef = FirebaseDatabase.getInstance()
                    .getReference("devices")
                    .child(deviceId)
                    .child("command");

            // Start Listening
            startCommandListener();

            Log.d(TAG,"Command Listener Started");

        } catch (Exception e) {
            Log.e(TAG, "Service Start Error: " + e.getMessage());
            stopSelf();
        }
    }

    private void startCommandListener() {

        commandListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {

                try {
                    String command = snapshot.getValue(String.class);

                    if (command == null || command.equals("none")) {
                        return;
                    }
                    Log.d(TAG, "Received Command: " + command);

                    switch (command) {

                        // Lock Screen
                        case "lock_on":
                            startService(new Intent(getApplicationContext(),LockService.class));
                            FirebaseHelper.updateLockStatus(getApplicationContext(),true);
                            break;
                        case "lock_off":
                            stopService(new Intent(getApplicationContext(),LockService.class));
                            FirebaseHelper.updateLockStatus(getApplicationContext(),false);
                            break;

                        // Guest Mode
                        case "guest_on":
                            startService(new Intent(getApplicationContext(),GuestService.class));
                            FirebaseHelper.updateGuestMode(getApplicationContext(),true);
                            break;

                        case "guest_off":
                            stopService(new Intent(getApplicationContext(),GuestService.class));
                            FirebaseHelper.updateGuestMode(getApplicationContext(),false);
                            break;

                        // Fake Shutdown / Fake Airplane
                        case "fake_on":
                            startService(new Intent(getApplicationContext(),FakeShutdownService.class));
                            FirebaseHelper.updateStatus(getApplicationContext(),"fake_mode_active");
                            break;

                        case "fake_off":
                            stopService(new Intent(getApplicationContext(),FakeShutdownService.class));
                            FirebaseHelper.updateStatus(getApplicationContext(),"active");
                            break;
                    }

                    // Reset command after execution
                    FirebaseHelper.clearCommand(getApplicationContext());

                    // Update last active time
                    FirebaseHelper.updateLastSeen(getApplicationContext());

                } catch (Exception e) {
                    Log.e(TAG,"Command Execute Error:" + e.getMessage());
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Log.e(TAG,"Firebase Listener Error:" + error.getMessage());
            }
        };
        commandRef.addValueEventListener(commandListener);
    }

    private Notification createNotification() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =new NotificationChannel(CHANNEL_ID,"Tracify Background Protection",NotificationManager.IMPORTANCE_LOW);

            NotificationManager manager =getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Tracify Protection Active")
                .setContentText("Listening for remote commands...")
                .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                .setOngoing(true)
                .setAutoCancel(false)
                .build();
    }
    @Override
    public int onStartCommand(Intent intent,int flags,int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        try {
            // Remove Firebase listener
            if (commandRef != null && commandListener != null) {
                commandRef.removeEventListener(commandListener);
            }

            FirebaseHelper.updateStatus(this, "offline");

            Log.d(TAG,"Command Listener Stopped");

        } catch (Exception e) {
            Log.e(TAG, "Destroy Error: " + e.getMessage());
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}