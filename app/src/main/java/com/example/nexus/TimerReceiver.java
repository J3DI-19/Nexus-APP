package com.example.nexus;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class TimerReceiver extends BroadcastReceiver {
    private static final String TAG = "TimerReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        long id = intent.getLongExtra("TIMER_ID", -1);
        Log.d(TAG, "Timer triggered! ID: " + id);

        // Launch full-screen splash activity for the timer
        Intent splashIntent = new Intent(context, TimerSplashActivity.class);
        splashIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        context.startActivity(splashIntent);
    }
}
