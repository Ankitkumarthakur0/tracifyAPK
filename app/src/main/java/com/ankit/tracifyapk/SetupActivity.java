package com.ankit.tracifyapk;

import android.Manifest;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class SetupActivity extends AppCompatActivity {

    private static final String TAG = "TRACIFY_SETUP";

    private static final int LOCATION_CODE = 1001;

    private static final String PREF_NAME = "Tracify";
    private static final String KEY_SETUP_DONE = "setup_done";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        try {
            Button btnStart =findViewById(R.id.btnStartSetup);

            btnStart.setOnClickListener(v -> startSetup());

        } catch (Exception e) {
            Log.e(TAG,"SetupActivity Error:" + e.getMessage());
        }
    }

    //Start Full Setup Flow
    private void startSetup() {
        Log.d(TAG,"Setup Started");

        FirebaseHelper.updateStatus(this,"setup_started");
        requestLocationPermission();
    }

     //Location + Background Location Permission
    private void requestLocationPermission() {

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                boolean fineLocation =ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;

                boolean backgroundLocation =ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;

                if (!fineLocation || !backgroundLocation) {

                    ActivityCompat.requestPermissions(this,new String[]{
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_BACKGROUND_LOCATION},
                            LOCATION_CODE);
                    return;
                }
            } else {
                boolean fineLocation =ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;

                if (!fineLocation) {

                    ActivityCompat.requestPermissions(this,
                            new String[]{
                                    Manifest.permission.ACCESS_FINE_LOCATION},
                            LOCATION_CODE);
                    return;
                }
            }
            requestOverlayPermission();

        } catch (Exception e) {
            Log.e(TAG,"Location Permission Error:" + e.getMessage());
        }
    }

   //Overlay Permission
    private void requestOverlayPermission() {

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {

                Intent intent =new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:" + getPackageName()));

                startActivity(intent);

                Toast.makeText(this,"enable overlay permission",
                        Toast.LENGTH_LONG).show();
                FirebaseHelper.updateStatus(this,"overlay_permission_pending");
                return;
            }
            enableDeviceAdmin();

        } catch (Exception e) {
            Log.e(TAG,"Overlay Permission Error:" + e.getMessage());
        }
    }

    //Device Admin Enable
    private void enableDeviceAdmin() {

        try {
            ComponentName componentName =new ComponentName(this,AdminReceiver.class);

            DevicePolicyManager manager =(DevicePolicyManager)getSystemService(DEVICE_POLICY_SERVICE);

            if (manager == null) {
                Log.e(TAG,"DevicePolicyManager is null");
                return;
            }
            if (!manager.isAdminActive(componentName)) {

                Intent intent =new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);

                intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,componentName);

                intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,"Enable device protection and security controls");

                startActivity(intent);

                FirebaseHelper.updateStatus(this,"device_admin_pending");

                return;
            }

            completeSetup();

        } catch (Exception e) {
            Log.e(TAG,"Device Admin Error: " + e.getMessage());
        }
    }

    //Final Setup Complete
    private void completeSetup() {

        try {
            // Start Location Service
            startLocationService();

            // Save setup completed
            SharedPreferences prefs =getSharedPreferences(PREF_NAME,MODE_PRIVATE);

            prefs.edit()
                    .putBoolean(KEY_SETUP_DONE,true)
                    .apply();

            FirebaseHelper.updateStatus(this,"setup_completed");

            FirebaseHelper.updateLastSeen(this);

            Toast.makeText(this,"Setup Complete",Toast.LENGTH_LONG).show();

            Log.d(TAG,"Setup Completed Successfully");
            finish();

        } catch (Exception e) {
            Log.e(TAG,"Complete Setup Error:" + e.getMessage());
        }
    }

    //Start Location Tracking Service
    private void startLocationService() {

        try {
            Intent intent =new Intent(this,LocationService.class);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }

            Log.d(TAG,"LocationService Started");

        } catch (Exception e) {
            Log.e(TAG,"Location Service Error:" + e.getMessage());
        }
    }

    //Permission Result Handler
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_CODE) {

            boolean granted = true;

            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    granted = false;
                    break;
                }
            }

            if (granted) {

                Log.d(TAG,"Location Permission Granted");
                requestOverlayPermission();

            } else {

                Toast.makeText(this,"Location permissions are required",Toast.LENGTH_LONG).show();

                FirebaseHelper.updateStatus(this,"location_permission_denied");

                Log.e(TAG,"Location Permission Denied");
            }
        }
    }

    //Re-check after returning from settings
    @Override
    protected void onResume() {
        super.onResume();

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.canDrawOverlays(this)) {

                Log.d(TAG,"Overlay Permission Granted continue setup");
                enableDeviceAdmin();
            }
        } catch (Exception e) {
            Log.e(TAG, "onResume Error:" + e.getMessage());
        }
    }
}