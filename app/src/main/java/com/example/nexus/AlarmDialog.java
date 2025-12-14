package com.example.nexus;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class AlarmDialog {

    public static void show(Context context, AlarmDialogListener listener) {

        View dialogView =
                LayoutInflater.from(context)
                        .inflate(R.layout.dialog_alarm_input, null);

        EditText alarmNameInput =
                dialogView.findViewById(R.id.alarmNameInput);

        Button timePickerButton =
                dialogView.findViewById(R.id.timePickerButton);

        Button confirmButton =
                dialogView.findViewById(R.id.confirmButton);

        CheckBox mon = dialogView.findViewById(R.id.checkboxMonday);
        CheckBox tue = dialogView.findViewById(R.id.checkboxTuesday);
        CheckBox wed = dialogView.findViewById(R.id.checkboxWednesday);
        CheckBox thu = dialogView.findViewById(R.id.checkboxThursday);
        CheckBox fri = dialogView.findViewById(R.id.checkboxFriday);
        CheckBox sat = dialogView.findViewById(R.id.checkboxSaturday);
        CheckBox sun = dialogView.findViewById(R.id.checkboxSunday);

        final String[] timeSelected = {""};
        final int[] hourSelected = {12};
        final int[] minuteSelected = {0};

        // --- Time Picker ---
        timePickerButton.setOnClickListener(v -> {
            TimePickerDialog picker =
                    new TimePickerDialog(
                            context,
                            (view, hour, minute) -> {
                                hourSelected[0] = hour;
                                minuteSelected[0] = minute;
                                timeSelected[0] =
                                        String.format("%02d:%02d", hour, minute);
                                timePickerButton.setText(timeSelected[0]);
                            },
                            hourSelected[0],
                            minuteSelected[0],
                            true
                    );
            picker.show();
        });

        AlertDialog dialog =
                new AlertDialog.Builder(context)
                        .setView(dialogView)
                        .setCancelable(true)
                        .create();

        // --- Confirm ---
        confirmButton.setOnClickListener(v -> {

            if (timeSelected[0].isEmpty()) {
                Toast.makeText(
                        context,
                        "Please select a time",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            String name =
                    alarmNameInput.getText() != null
                            ? alarmNameInput.getText().toString().trim()
                            : "";

            List<String> repeatDays = new ArrayList<>();
            if (mon.isChecked()) repeatDays.add("Monday");
            if (tue.isChecked()) repeatDays.add("Tuesday");
            if (wed.isChecked()) repeatDays.add("Wednesday");
            if (thu.isChecked()) repeatDays.add("Thursday");
            if (fri.isChecked()) repeatDays.add("Friday");
            if (sat.isChecked()) repeatDays.add("Saturday");
            if (sun.isChecked()) repeatDays.add("Sunday");

            listener.onAlarmSet(
                    name,
                    timeSelected[0],
                    String.join(", ", repeatDays)
            );

            dialog.dismiss();
        });

        dialog.show();
    }

    // 🔔 Updated listener
    public interface AlarmDialogListener {
        void onAlarmSet(String name, String time, String repeatDays);
    }
}
