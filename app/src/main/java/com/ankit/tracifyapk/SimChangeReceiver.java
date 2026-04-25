package com.ankit.tracifyapk;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.Log;

public class SimChangeReceiver extends BroadcastReceiver {

    private static final String TAG = "TRACIFY_SIM";

    private static final String PREF_NAME = "Tracify";
    private static final String KEY_LAST_SIM = "last_sim_info";

    @Override
    public void onReceive(Context context, Intent intent) {

        try {
            if (intent == null) {
                Log.e(TAG,"Intent is null");
                return;
            }

            String action = intent.getAction();

            if (action == null) {
                Log.e(TAG,"Action is null");
                return;
            }

            if (!action.equals("android.intent.action.SIM_STATE_CHANGED")) {
                return;
            }

            Log.d(TAG,"SIM state change detected");

            TelephonyManager telephonyManager =(TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);

            if (telephonyManager == null) {
                Log.e(TAG,"TelephonyManager is null");
                return;
            }

            String operatorName =telephonyManager.getSimOperatorName();

            String countryCode =telephonyManager.getSimCountryIso();

            if (TextUtils.isEmpty(operatorName)) {
                operatorName = "Unknown Operator";
            }

            if (TextUtils.isEmpty(countryCode)) {
                countryCode = "Unknown Country";
            }

            String currentSimInfo =operatorName + " | " + countryCode;

            SharedPreferences prefs =context.getSharedPreferences(PREF_NAME,Context.MODE_PRIVATE);

            String oldSimInfo =prefs.getString(KEY_LAST_SIM,null);

            /*
             First time install:
             save SIM silently
            */

            if (oldSimInfo == null) {

                prefs.edit().putString(KEY_LAST_SIM,currentSimInfo).apply();

                Log.d(TAG,"Initial SIM info saved:" + currentSimInfo);

                FirebaseHelper.updateStatus(context,"sim_registered_first_time");
                FirebaseHelper.updateLastSeen(context);
                return;
            }

            //SIM Changed detected

            if (!oldSimInfo.equals(currentSimInfo)) {

                Log.d(TAG,"SIM Change Detected!");

                Log.d(TAG,"Old SIM:" + oldSimInfo);

                Log.d(TAG,"New SIM:" + currentSimInfo);

                // Firebase alert
                FirebaseHelper.sendSimAlert(context,"SIM Changed"+ currentSimInfo);

                FirebaseHelper.updateStatus(context,"sim_changed_detected");

                FirebaseHelper.updateLastSeen(context);

                // Save new SIM info
                prefs.edit().putString(KEY_LAST_SIM,currentSimInfo).apply();
            }

        } catch (Exception e) {
            Log.e(TAG,"SIM Receiver Error: " + e.getMessage());
        }
    }
}