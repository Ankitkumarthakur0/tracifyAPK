package com.ankit.tracifyapk;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

public class AdminReceiver extends DeviceAdminReceiver {

    private static final String TAG = "TRACIFY_ADMIN";
    // Max wrong attempts before auto lock
    private static final int MAX_FAILURE_COUNT = 3;

    //Runtime memory only
    private static int failureCount = 0;
    @Override
    public void onPasswordFailed(Context context, Intent intent) {
        super.onPasswordFailed(context, intent);
        try {
            failureCount++;
            Log.d(TAG, "Wrong password attempt: " + failureCount);

            //Firebase
            FirebaseHelper.updateStatus(
                    context,
                    "wrong_password_attempt_" + failureCount);
            FirebaseHelper.updateLastSeen(context);

            DevicePolicyManager manager =(DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);

            ComponentName adminComponent =new ComponentName(context,AdminReceiver.class);

            // Safety check
            if (manager == null) {
                Log.e(TAG, "DevicePolicyManager is null");
                return;
            }

            if (!manager.isAdminActive(adminComponent)) {
                Log.e(TAG,"Device Admin not active");
                return;
            }

            //Lock after max attempts
            if (failureCount >= MAX_FAILURE_COUNT) {
                Log.d(TAG, "Max attempts reached → locking device");

                try {
                    // Lock instantly
                    manager.lockNow();
                    //Start LockService Overlay
                    Intent lockIntent =new Intent(context,LockService.class);

                    if (Build.VERSION.SDK_INT >=Build.VERSION_CODES.O) {
                        context.startForegroundService(lockIntent);
                    } else {
                        context.startService(lockIntent);
                    }

                    //Firebase
                    FirebaseHelper.updateLockStatus(context,true);
                    FirebaseHelper.updateStatus(context,"device_locked_due_to_wrong_password");

                } catch (Exception e) {
                    Log.e(TAG,"Lock error: " + e.getMessage());
                }

                // Reset counter
                failureCount = 0;
            }
        } catch (Exception e) {
            Log.e(TAG,"Password Failed Error: " + e.getMessage());
        }
    }
    @Override
    public void onPasswordSucceeded(Context context,Intent intent){
        super.onPasswordSucceeded(context, intent);
        try {
            //Reset counter
            failureCount = 0;

            Log.d(TAG,"Password correct → counter reset");

            // Firebase
            FirebaseHelper.updateStatus(context,"password_verified");
            FirebaseHelper.updateLastSeen(context);
        } catch (Exception e) {
            Log.e(TAG,"Password Success Error: " + e.getMessage());
        }
    }

    @Override
    public void onEnabled(Context context,Intent intent) {
        super.onEnabled(context, intent);
        Log.d(TAG,"Device Admin Enabled");

        FirebaseHelper.updateStatus(context,"device_admin_enabled");
    }
    @Override
    public void onDisabled(Context context,Intent intent) {
        super.onDisabled(context, intent);

        Log.d(TAG,"Device Admin Disabled");

        FirebaseHelper.updateStatus(context,"device_admin_disabled");
    }
}