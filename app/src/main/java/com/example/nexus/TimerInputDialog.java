package com.example.nexus;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

public class TimerInputDialog {
    public interface TimerSetListener {
        void onTimerSet(int hours, int minutes, int seconds);
    }

    public static void showTimerDialog(Context context, TimerSetListener listener) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.timer_input_dialog, null);
        builder.setView(dialogView);

        EditText inputHours = dialogView.findViewById(R.id.inputHours);
        EditText inputMinutes = dialogView.findViewById(R.id.inputMinutes);
        EditText inputSeconds = dialogView.findViewById(R.id.inputSeconds);
        Button confirmButton = dialogView.findViewById(R.id.confirmButton);

        AlertDialog dialog = builder.create();
        confirmButton.setOnClickListener(v -> {
            String hoursStr = inputHours.getText().toString().trim();
            String minutesStr = inputMinutes.getText().toString().trim();
            String secondsStr = inputSeconds.getText().toString().trim();

            int hours = hoursStr.isEmpty() ? 0 : Integer.parseInt(hoursStr);
            int minutes = minutesStr.isEmpty() ? 0 : Integer.parseInt(minutesStr);
            int seconds = secondsStr.isEmpty() ? 0 : Integer.parseInt(secondsStr);

            if (hours == 0 && minutes == 0 && seconds == 0) {
                Toast.makeText(context, "Please enter a valid time!", Toast.LENGTH_SHORT).show();
                return;
            }

            listener.onTimerSet(hours, minutes, seconds);
            dialog.dismiss();
        });

        dialog.show();
    }
}
