package com.example.nexus;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

public class TimerDialog {
    public interface TimerDialogListener {
        void onTimerSet(int hours, int minutes, int seconds);
    }

    public static void show(Context context, TimerDialogListener listener) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_timer_input, null);
        EditText inputHours = dialogView.findViewById(R.id.inputHours);
        EditText inputMinutes = dialogView.findViewById(R.id.inputMinutes);
        EditText inputSeconds = dialogView.findViewById(R.id.inputSeconds);
        Button confirmButton = dialogView.findViewById(R.id.confirmButton);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        confirmButton.setOnClickListener(v -> {
            try {
                int hours = Integer.parseInt(inputHours.getText().toString());
                int minutes = Integer.parseInt(inputMinutes.getText().toString());
                int seconds = Integer.parseInt(inputSeconds.getText().toString());
                listener.onTimerSet(hours, minutes, seconds);
                dialog.dismiss();
            } catch (NumberFormatException e) {
                Toast.makeText(context, "Invalid input. Please enter numbers.", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }
}
