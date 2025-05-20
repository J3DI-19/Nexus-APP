package com.example.nexus;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class AlarmTimerAdapter extends RecyclerView.Adapter<AlarmTimerAdapter.ViewHolder> {
    private final Context context;
    private final List<AlarmTimerItem> items;
    private final DatabaseHelper helper;
    private final OnEnableToggleListener enableToggleListener;

    // Interface for callback to activity
    public interface OnEnableToggleListener {
        void onEnableToggled(AlarmTimerItem item, boolean isEnabled);
        void onDeleteRequested(AlarmTimerItem item);
    }

    public AlarmTimerAdapter(Context context, List<AlarmTimerItem> items, DatabaseHelper helper, OnEnableToggleListener listener) {
        this.context = context;
        this.items = items;
        this.helper = helper;
        this.enableToggleListener = listener;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView;
        TextView repeatTextView;
        CheckBox enableCheckBox;
        Button deleteButton;

        public ViewHolder(View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            repeatTextView = itemView.findViewById(R.id.repeatTextView);
            enableCheckBox = itemView.findViewById(R.id.enableCheckBox);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_alarm_timer, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        AlarmTimerItem item = items.get(position);

        // Set time and type
        holder.nameTextView.setText(item.getTime() + " [" + item.getType() + "]");

        // Set repeat days or 'One-time'
        String repeatDays = item.getRepeatDays();
        if (repeatDays == null || repeatDays.trim().isEmpty()) {
            holder.repeatTextView.setText("One-time");
        } else {
            holder.repeatTextView.setText("Repeats: " + repeatDays);
        }

        // Remove any existing listener before changing checked state to avoid unwanted triggers
        holder.enableCheckBox.setOnCheckedChangeListener(null);
        holder.enableCheckBox.setChecked(item.isEnabled());

        // Set checkbox listener
        holder.enableCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Update DB enabled state
            helper.updateEnabledStatus(item.getId(), isChecked);

            // Notify the activity via callback
            if (enableToggleListener != null) {
                enableToggleListener.onEnableToggled(item, isChecked);
            }

            // Update local item state to keep UI consistent
            item.setEnabled(isChecked);
        });

        // Handle delete button
        holder.deleteButton.setOnClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setTitle("Delete")
                    .setMessage("Delete this alarm/timer?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        // Delete from DB
                        helper.deleteAlarmOrTimer(item.getId());

                        // Notify activity for any cleanup like canceling alarms
                        if (enableToggleListener != null) {
                            enableToggleListener.onDeleteRequested(item);
                        }

                        // Remove from list and notify adapter
                        int pos = holder.getAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION) {
                            items.remove(pos);
                            notifyItemRemoved(pos);
                        }
                    })
                    .setNegativeButton("No", null)
                    .show();
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    // Updated model class with setter for isEnabled
    public static class AlarmTimerItem {
        private final long id;
        private final String time;
        private final String type;       // "Alarm" or "Timer"
        private final String repeatDays;
        private boolean isEnabled;

        public AlarmTimerItem(long id, String time, String type, String repeatDays, boolean isEnabled) {
            this.id = id;
            this.time = time;
            this.type = type;
            this.repeatDays = repeatDays;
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

        public boolean isEnabled() {
            return isEnabled;
        }

        public void setEnabled(boolean enabled) {
            this.isEnabled = enabled;
        }
    }
}
