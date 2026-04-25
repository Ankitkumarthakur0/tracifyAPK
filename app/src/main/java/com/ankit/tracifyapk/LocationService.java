package com.ankit.tracifyapk;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class LocationService extends Service {

    private static final String TAG = "TRACIFY_LOCATION";
    private static final String CHANNEL_ID = "location_tracking_channel";
    private static final int NOTIFICATION_ID = 1;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    @Override
    public void onCreate() {
        super.onCreate();

        try {
            // Foreground service start first
            startForeground(
                    NOTIFICATION_ID,createNotification());

            // Firebase status update
            FirebaseHelper.updateStatus(this,"location_tracking_active");

            FirebaseHelper.updateLastSeen(this);

            // Init fused location
            fusedLocationClient =LocationServices.getFusedLocationProviderClient(this);

            // 🔥 Start tracking
            requestLocationUpdates();

            Log.d(TAG,"LocationService Started");

        } catch (Exception e) {
            Log.e(TAG,"LocationService Error: " + e.getMessage());
            stopSelf();
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    //Request live location updates
    private void requestLocationUpdates() {

        // Runtime permission check
        if (ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            Log.e(TAG,"Location permission missing");

            FirebaseHelper.updateStatus(this,"location_permission_missing");

            stopSelf();
            return;
        }

        // Battery optimized request
        LocationRequest locationRequest =
                new LocationRequest.Builder(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        300000 // 5 min
                )
                        .setMinUpdateIntervalMillis(
                                60000 // 1 min
                        )
                        .build();

        // Location callback
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {

                try {
                    if (locationResult == null) return;

                    for (Location location :locationResult.getLocations()) {

                        if (location == null) continue;

                        double latitude =location.getLatitude();

                        double longitude =location.getLongitude();

                        Log.d(TAG,"Location:"+ latitude + ", " + longitude);

                        // Send to Firebase
                        FirebaseHelper.updateLocation(getApplicationContext(),latitude,longitude);

                        FirebaseHelper.updateLastSeen(getApplicationContext());
                    }

                } catch (Exception e) {
                    Log.e(TAG,"Location Callback Error: " + e.getMessage());
                }
            }
        };

        try {
            fusedLocationClient.requestLocationUpdates(locationRequest,locationCallback,Looper.getMainLooper());

        } catch (SecurityException e) {
            Log.e(TAG,"Location Permission Error: " + e.getMessage());

            FirebaseHelper.updateStatus(this,"location_security_exception");
        }
    }

    //Foreground notification
    private Notification createNotification() {

        NotificationManager manager =(NotificationManager)getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =new NotificationChannel(CHANNEL_ID,"Live Security Tracking",NotificationManager.IMPORTANCE_LOW);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        return new NotificationCompat.Builder(this,CHANNEL_ID)
                .setContentTitle("Tracify Protection Active")
                .setContentText("Tracking device location...")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setOngoing(true)
                .setAutoCancel(false)
                .build();
    }
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        try {
            // Remove location updates
            if (fusedLocationClient != null && locationCallback != null) {

                fusedLocationClient.removeLocationUpdates(locationCallback);
            }

            // Firebase status reset
            FirebaseHelper.updateStatus(this,"active");

            FirebaseHelper.updateLastSeen(this);

            Log.d(TAG,"LocationService Destroyed");

        } catch (Exception e) {
            Log.e(TAG,"LocationService Stop Error: " + e.getMessage());
        }
    }
}