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

    public AlarmTimerAdapter(Context context, List<AlarmTimerItem> items, DatabaseHelper helper) {
        this.context = context;
        this.items = items;
        this.helper = helper;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView;
        CheckBox enableCheckBox;
        Button deleteButton;

        public ViewHolder(View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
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

        // Show time + type as a single label
        holder.nameTextView.setText(item.getTime() + " [" + item.getType() + "]");

        // Show checked if item is enabled
        holder.enableCheckBox.setChecked(item.isEnabled());

        // Handle delete
        holder.deleteButton.setOnClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setTitle("Delete")
                    .setMessage("Delete this alarm/timer?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        helper.deleteAlarmOrTimer(item.getId());
                        items.remove(position);
                        notifyItemRemoved(position);
                    })
                    .setNegativeButton("No", null)
                    .show();
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    // ✅ Inner model class
    public static class AlarmTimerItem {
        private final long id;
        private final String time;
        private final String type;       // "Alarm" or "Timer"
        private final String repeatDays;
        private final boolean isEnabled;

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
    }
}
