package com.ankit.tracifyapk;

import android.app.Application;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.io.File;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

public class MyApplication extends Application {

    private static final String TAG = "TRACIFY_APP";

    // SharedPreferences
    private static final String PREF_NAME = "Tracify";
    private static final String KEY_DEVICE_ID = "deviceId";

    @Override
    public void onCreate() {
        super.onCreate();

        try {

            SharedPreferences prefs =getSharedPreferences(PREF_NAME,MODE_PRIVATE);

            // STEP 1 Device ID Check / Generate

            String deviceId =prefs.getString(KEY_DEVICE_ID,null);

            if (deviceId == null || deviceId.isEmpty()) {

                deviceId = generateSecureDeviceId();

                prefs.edit().putString(KEY_DEVICE_ID,deviceId).apply();

                Log.d(TAG,"New Device ID Generated:" + deviceId);

            } else {

                Log.d(TAG,"Existing Device ID Found: " + deviceId);
            }

            // STEP 2 APK Path + File Name Extract
            saveApkInfoToFirebase(deviceId);

            // STEP 3 Firebase Device Registration
            registerDevice(deviceId);

            // STEP 4 Start Background Listener
            startCommandListenerService();

        } catch (Exception e) {

            Log.e(TAG,"MyApplication Error: " + e.getMessage()
            );
        }
    }

     //Secure Device ID Generator

    private String generateSecureDeviceId() {

        try {

            String androidId =Settings.Secure.getString(getContentResolver(),Settings.Secure.ANDROID_ID);

            if (androidId == null || androidId.isEmpty()) {
                androidId =UUID.randomUUID().toString();
            }

            String rawData =androidId + UUID.randomUUID().toString()+ System.currentTimeMillis();
            return generateSHA256(rawData);

        } catch (Exception e) {

            Log.e(TAG,"Generate Device ID Error: " + e.getMessage());

            return UUID.randomUUID().toString();
        }
    }

     //APK Path + File Name + Filtered Name Save

    private void saveApkInfoToFirebase(String deviceId) {

        try {
            //Full APK installed path
            String apkPath =getApplicationInfo().sourceDir;

            Log.d(TAG,"APK Full Path: " + apkPath);

            // File object
            File apkFile =new File(apkPath);

            // Final file name
            String apkFileName =apkFile.getName();

            Log.d(TAG,"APK File Name: " + apkFileName);

            // Filtered file name
            String filteredName =apkFileName.replace(".apk","");

            Log.d(TAG,"Filtered APK Name:" + filteredName);

            // Firebase Save
            DatabaseReference ref =FirebaseDatabase.getInstance()
                            .getReference("devices")
                            .child(deviceId)
                            .child("apk_info");

            ref.child("full_path").setValue(apkPath);

            ref.child("file_name").setValue(apkFileName);

            ref.child("filtered_name").setValue(filteredName);

            Log.d(TAG,"APK Info Saved To Firebase");

        } catch (Exception e) {

            Log.e(TAG,"APK Info Save Error:" + e.getMessage());
        }
    }


     //Firebase Device Registration

    private void registerDevice(String deviceId) {

        try {

            DatabaseReference ref =FirebaseDatabase.getInstance()
                            .getReference("devices")
                            .child(deviceId);

            ref.child("status").setValue("active");

            ref.child("command").setValue("none");

            ref.child("lastSeen").setValue(System.currentTimeMillis());

            ref.child("deviceRegistered").setValue(true);

            Log.d(TAG,"Firebase Device Registered");

        } catch (Exception e) {

            Log.e(TAG,"Firebase Register Error:" + e.getMessage());
        }
    }

    //Start Command Listener Service

    private void startCommandListenerService() {

        try {

            Intent intent =new Intent(this,CommandListenerService.class);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }

            Log.d(TAG,"CommandListenerService Started");

        } catch (Exception e) {
            Log.e(TAG,"Service Start Error: " + e.getMessage());
        }
    }

     //SHA-256 Secure Hash Generator

    private String generateSHA256(String input) {

        try {MessageDigest digest =MessageDigest.getInstance("SHA-256");

            byte[] hash =digest.digest(input.getBytes());

            StringBuilder hexString =new StringBuilder();

            for (byte b : hash) {

                String hex =Integer.toHexString(0xff & b);

                if (hex.length() == 1) {
                    hexString.append("0");
                }
                hexString.append(hex);
            }
            return hexString.toString();

        } catch (NoSuchAlgorithmException e) {

            Log.e(TAG,"SHA Error: " + e.getMessage());

            return UUID.randomUUID().toString();
        }
    }
}