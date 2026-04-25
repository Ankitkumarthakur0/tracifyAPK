package com.ankit.tracifyapk;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class FirebaseHelper {

    private static final String TAG = "TRACIFY_FIREBASE";
    private static final String PREF_NAME = "Tracify";
    private static final String KEY_DEVICE_ID = "deviceId";


     //Get Saved Device ID
    private static String getDeviceId(Context context) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME,Context.MODE_PRIVATE);

            String deviceId =prefs.getString(KEY_DEVICE_ID,null);

            if (deviceId == null || deviceId.isEmpty()) {
                Log.e(TAG,"Device ID not found");return "default_device";
            }
            return deviceId;
        } catch (Exception e) {
            Log.e(TAG,"Get Device ID Error: " + e.getMessage());
            return "default_device";
        }
    }

    //Get Firebase Device Reference
    private static DatabaseReference getDeviceRef(Context context) {
        String deviceId = getDeviceId(context);

        return FirebaseDatabase.getInstance()
                .getReference("devices")
                .child(deviceId);
    }

    //Update Device Status
    //Example: active/offline/ locked

    public static void updateStatus(Context context, String status) {
        try {getDeviceRef(context)
                    .child("status")
                    .setValue(status);

            Log.d(TAG,"Status Updated:" + status);
        } catch (Exception e) {
            Log.e(TAG, "Update Status Error: " + e.getMessage());
        }
    }

   // Update Last Seen Timestamp
    public static void updateLastSeen(Context context) {
        try {getDeviceRef(context)
                    .child("lastSeen")
                    .setValue(System.currentTimeMillis());
            Log.d(TAG,"Last Seen Updated");
        } catch (Exception e) {
            Log.e(TAG,"Last Seen Error:" + e.getMessage());
        }
    }

   // Update Battery Percentage
    public static void updateBattery(Context context, int batteryLevel) {
        try {getDeviceRef(context)
                    .child("battery")
                    .setValue(batteryLevel);
            Log.d(TAG,"Battery Updated:" + batteryLevel);
        } catch (Exception e) {
            Log.e(TAG,"Battery Update Error:" + e.getMessage());
        }
    }

    // Reset Command after execution

    public static void clearCommand(Context context) {
        try {getDeviceRef(context)
                    .child("command")
                    .setValue("none");
            Log.d(TAG,"Command Cleared");
        } catch (Exception e) {
            Log.e(TAG,"Clear Command Error:" + e.getMessage());
        }
    }

    //SIM Change Alert
    public static void sendSimAlert(Context context, String simInfo) {
        try {
            getDeviceRef(context)
                    .child("simAlert")
                    .setValue(simInfo);

            getDeviceRef(context)
                    .child("simAlertTime")
                    .setValue(System.currentTimeMillis());

            Log.d(TAG,"SIM Alert Sent");

        } catch (Exception e) {
            Log.e(TAG, "SIM Alert Error:" + e.getMessage());
        }
    }

    //Update Live Location
    public static void updateLocation(Context context,double latitude,double longitude) {
        try {
            DatabaseReference locationRef =getDeviceRef(context).child("location");

            locationRef.child("latitude").setValue(latitude);

            locationRef.child("longitude").setValue(longitude);

            locationRef.child("updatedAt").setValue(System.currentTimeMillis());

            Log.d(TAG,"Location Updated");

        } catch (Exception e) {
            Log.e(TAG,"Location Update Error:" + e.getMessage());
        }
    }

    //Guest Mode Status
    public static void updateGuestMode(Context context,boolean isEnabled) {
        try {getDeviceRef(context)
                    .child("guestMode")
                    .setValue(isEnabled);

            Log.d(TAG,"Guest Mode Updated:" + isEnabled);

        } catch (Exception e) {
            Log.e(TAG,"Guest Mode Error:" + e.getMessage());
        }
    }

    //Lock Screen Status
    public static void updateLockStatus(Context context,boolean isLocked) {
        try {getDeviceRef(context)
                    .child("lockScreen")
                    .setValue(isLocked);

            Log.d(TAG,"Lock Status Updated:" + isLocked);

        } catch (Exception e) {
            Log.e(TAG,"Lock Status Error:" + e.getMessage());
        }
    }
}