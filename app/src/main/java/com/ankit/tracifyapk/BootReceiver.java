package com.ankit.tracifyapk;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "TRACIFY_BOOT";

    @Override
    public void onReceive(Context context, Intent intent) {

        try {
            // Safety check
            if (intent==null) {
                Log.e(TAG,"Boot intent is null");
                return;
            }
            String action = intent.getAction();

            if (action == null) {
                Log.e(TAG,"Boot action is null");
                return;
            }
            // Detect device reboot
            if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                    || Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                    || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {

                Log.d(TAG,"Device boot detected restarting protection services");

                //Firebase
                FirebaseHelper.updateStatus(context, "device_restarted");
                FirebaseHelper.updateLastSeen(context);

                // Start Command Listener Service

                Intent commandIntent =new Intent(context, CommandListenerService.class);

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(commandIntent);
                } else {
                    context.startService(commandIntent);
                }
                Log.d(TAG,"CommandListenerService started");

                // start Location Service

                Intent locationIntent =new Intent(context, LocationService.class);

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(locationIntent);
                } else {
                    context.startService(locationIntent);
                }
                Log.d(TAG, "LocationService started");
            }
        } catch (Exception e) {
            Log.e(TAG, "BootReceiver Error: " + e.getMessage());
        }
    }
}