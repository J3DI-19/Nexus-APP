package com.example.nexus;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AlarmTimerAdapter
        extends RecyclerView.Adapter<AlarmTimerAdapter.ViewHolder> {

    private final Context context;
    private final List<AlarmTimerItem> items;
    private final DatabaseHelper helper;
    private final OnEnableToggleListener enableToggleListener;

    // -----------------------------------------
    // Callback interface (Activity authority)
    // -----------------------------------------
    public interface OnEnableToggleListener {
        void onEnableToggled(AlarmTimerItem item, boolean isEnabled);
        void onDeleteRequested(AlarmTimerItem item);
    }

    public AlarmTimerAdapter(
            Context context,
            List<AlarmTimerItem> items,
            DatabaseHelper helper,
            OnEnableToggleListener listener
    ) {
        this.context = context;
        this.items = items;
        this.helper = helper;
        this.enableToggleListener = listener;
    }

    // -----------------------------------------
    // ViewHolder
    // -----------------------------------------
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView primaryTextView;
        TextView secondaryTextView;
        Switch enableSwitch;

        public ViewHolder(View itemView) {
            super(itemView);
            primaryTextView = itemView.findViewById(R.id.primaryTextView);
            secondaryTextView = itemView.findViewById(R.id.secondaryTextView);
            enableSwitch = itemView.findViewById(R.id.enableSwitch);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view =
                LayoutInflater.from(context)
                        .inflate(R.layout.item_alarm_timer, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        AlarmTimerItem item = items.get(position);

        boolean isAlarm = item.getType().equals("Alarm");

        // -----------------------------------------
        // PRIMARY TEXT
        // -----------------------------------------
        if (isAlarm) {
            // Alarm → time on top
            holder.primaryTextView.setText(item.getTime());
        } else {
            // Timer → name on top
            holder.primaryTextView.setText(item.getName());
        }

        // -----------------------------------------
        // SECONDARY TEXT
        // -----------------------------------------
        if (isAlarm) {
            String repeatLabel;

            if (item.getRepeatDays() == null || item.getRepeatDays().trim().isEmpty()) {
                repeatLabel = "Ring once";
            } else {
                repeatLabel = formatRepeatDays(item.getRepeatDays());
            }

            String namePart =
                    (item.getName() == null || item.getName().isEmpty())
                            ? ""
                            : " | " + item.getName();

            holder.secondaryTextView.setText(repeatLabel + namePart);

        } else {
            // Timer → duration below
            holder.secondaryTextView.setText(item.getTime());
        }

        // -----------------------------------------
        // ENABLE SWITCH (safe rebind)
        // -----------------------------------------
        holder.enableSwitch.setOnCheckedChangeListener(null);
        holder.enableSwitch.setChecked(item.isEnabled());

        holder.enableSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {

            item.setEnabled(isChecked);

            if (enableToggleListener != null) {
                enableToggleListener.onEnableToggled(item, isChecked);
            }
        });

        // -----------------------------------------
        // LONG PRESS → DELETE
        // -----------------------------------------
        holder.itemView.setOnLongClickListener(v -> {

            new AlertDialog.Builder(context)
                    .setTitle("Delete")
                    .setMessage("Delete this " + item.getType().toLowerCase() + "?")
                    .setPositiveButton("Delete", (dialog, which) -> {

                        if (enableToggleListener != null) {
                            enableToggleListener.onDeleteRequested(item);
                        }

                        int pos = holder.getAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION) {
                            items.remove(pos);
                            notifyItemRemoved(pos);
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();

            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    // -----------------------------------------
    // HELPERS
    // -----------------------------------------
    private String formatRepeatDays(String days) {
        // "Monday, Tuesday, Wednesday" → "M T W"
        StringBuilder sb = new StringBuilder();
        for (String day : days.split(", ")) {
            sb.append(day.substring(0, 3)).append(" ");
        }
        return sb.toString().trim();
    }

    // -----------------------------------------
    // MODEL
    // -----------------------------------------
    public static class AlarmTimerItem {

        private final long id;
        private final String time;        // Alarm time OR timer duration
        private final String type;        // "Alarm" or "Timer"
        private final String repeatDays;
        private final String name;
        private boolean isEnabled;

        public AlarmTimerItem(
                long id,
                String time,
                String type,
                String repeatDays,
                String name,
                boolean isEnabled
        ) {
            this.id = id;
            this.time = time;
            this.type = type;
            this.repeatDays = repeatDays;
            this.name = name;
            this.isEnabled = isEnabled;
        }

        public long getId() {
            return id;
        }

        public String getTime() {
            return time;
        }

        public String getType() {
            return type;
        }

        public String getRepeatDays() {
            return repeatDays;
        }

        public String getName() {
            return name;
        }

        public boolean isEnabled() {
            return isEnabled;
        }

        public void setEnabled(boolean enabled) {
            this.isEnabled = enabled;
        }
    }
}
