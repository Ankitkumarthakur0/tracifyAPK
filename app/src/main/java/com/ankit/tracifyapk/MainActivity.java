package com.ankit.tracifyapk;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "TRACIFY_MAIN";
    private static final String PREF_NAME = "Tracify";
    private static final String KEY_SETUP_DONE = "setup_done";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            SharedPreferences prefs =getSharedPreferences(PREF_NAME,MODE_PRIVATE);

            boolean isSetupDone =prefs.getBoolean(KEY_SETUP_DONE,false);

            /*
             1.Logic:
             2.First Install
             3.SetupActivity open
             4.After Setup Complete
             5.Direct normal flow
            */

            if (!isSetupDone) {

                Log.d(TAG,"First launch → Opening SetupActivity");

                Intent intent =new Intent(this,SetupActivity.class);

                startActivity(intent);
                finish();
                return;
            }

            Log.d(TAG,"Setup already completed");

            Intent intent =new Intent(this,SetupActivity.class);
            startActivity(intent);
            finish();

        } catch (Exception e) {
            Log.e(TAG,"MainActivity Error:" + e.getMessage());

            // Fallback safety
            startActivity(new Intent(this,SetupActivity.class));
            finish();
        }
    }
}