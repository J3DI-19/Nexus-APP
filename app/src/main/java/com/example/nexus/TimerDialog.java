package com.example.nexus;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

public class TimerDialog {

    // -----------------------------------------
    // Callback (now includes name)
    // -----------------------------------------
    public interface TimerCallback {
        void onTimerSet(String name, int hours, int minutes, int seconds);
    }

    public static void show(Context context, TimerCallback callback) {

        View dialogView =
                LayoutInflater.from(context)
                        .inflate(R.layout.dialog_timer_input, null);

        EditText inputName    = dialogView.findViewById(R.id.inputTimerName);
        EditText inputHours   = dialogView.findViewById(R.id.inputHours);
        EditText inputMinutes = dialogView.findViewById(R.id.inputMinutes);
        EditText inputSeconds = dialogView.findViewById(R.id.inputSeconds);
        Button confirmButton  = dialogView.findViewById(R.id.confirmButton);

        AlertDialog dialog =
                new AlertDialog.Builder(context)
                        .setView(dialogView)
                        .setCancelable(true)
                        .create();

        confirmButton.setOnClickListener(v -> {

            String name =
                    inputName.getText().toString().trim();

            int hours   = parseInt(inputHours.getText().toString());
            int minutes = parseInt(inputMinutes.getText().toString());
            int seconds = parseInt(inputSeconds.getText().toString());

            // ❌ Zero timer guard
            if (hours == 0 && minutes == 0 && seconds == 0) {
                Toast.makeText(
                        context,
                        "Timer duration cannot be zero",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            // ❌ Invalid range guard
            if (minutes > 59 || seconds > 59) {
                Toast.makeText(
                        context,
                        "Minutes and seconds must be less than 60",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            // ✅ Default name fallback
            if (name.isEmpty()) {
                name = "Timer";
            }

            callback.onTimerSet(name, hours, minutes, seconds);
            dialog.dismiss();
        });

        dialog.show();
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return 0;
        }
    }
}
