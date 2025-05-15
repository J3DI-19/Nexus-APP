package com.example.nexus;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

public class TimerDialog {

    public interface TimerCallback {
        void onTimerSet(int hours, int minutes, int seconds);
    }

    public static void show(Context context, TimerCallback callback) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_timer_input, null);

        EditText inputHours = dialogView.findViewById(R.id.inputHours);
        EditText inputMinutes = dialogView.findViewById(R.id.inputMinutes);
        EditText inputSeconds = dialogView.findViewById(R.id.inputSeconds);
        Button confirmButton = dialogView.findViewById(R.id.confirmButton);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .create();

        confirmButton.setOnClickListener(v -> {
            int hours = parseInt(inputHours.getText().toString());
            int minutes = parseInt(inputMinutes.getText().toString());
            int seconds = parseInt(inputSeconds.getText().toString());
            callback.onTimerSet(hours, minutes, seconds);
            dialog.dismiss();
        });

        dialog.show();
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
