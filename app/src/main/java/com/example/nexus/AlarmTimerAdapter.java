package com.example.nexus;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class AlarmTimerAdapter extends RecyclerView.Adapter<AlarmTimerAdapter.ViewHolder> {
    private final Context context;
    private final List<AlarmTimerItem> alarmTimerList;
    private final DatabaseManager dbManager;

    public AlarmTimerAdapter(Context context, List<AlarmTimerItem> alarmTimerList, DatabaseManager dbManager) {
        this.context = context;
        this.alarmTimerList = alarmTimerList;
        this.dbManager = dbManager;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_alarm_timer, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AlarmTimerItem item = alarmTimerList.get(position);
        holder.nameTextView.setText(item.getDisplayName());
        holder.enableCheckBox.setChecked(item.isEnabled());

        holder.enableCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            item.setEnabled(isChecked);
            dbManager.updateState(item.getId(), isChecked, item.isAlarm());
        });

        holder.deleteButton.setOnClickListener(v -> {
            if (position < alarmTimerList.size()) {  // Prevent index errors
                dbManager.deleteItem(item.getId(), item.isAlarm());
                alarmTimerList.remove(position);
                notifyItemRemoved(position);
                notifyItemRangeChanged(position, alarmTimerList.size()); // Update positions
            }
        });
    }

    @Override
    public int getItemCount() {
        return alarmTimerList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView;
        CheckBox enableCheckBox;
        Button deleteButton;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            enableCheckBox = itemView.findViewById(R.id.enableCheckBox);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }
    }
}
