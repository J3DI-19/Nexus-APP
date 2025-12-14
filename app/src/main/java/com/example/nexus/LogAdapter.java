package com.example.nexus;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class LogAdapter extends RecyclerView.Adapter<LogAdapter.ViewHolder> {

    private final List<LogActivity.LogItem> logItems;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(int position);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public LogAdapter(List<LogActivity.LogItem> logItems) {
        this.logItems = logItems;
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        TextView logType, logTitle, logTimestamp;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            logType = itemView.findViewById(R.id.log_type);
            logTitle = itemView.findViewById(R.id.log_title);
            logTimestamp = itemView.findViewById(R.id.log_timestamp);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onItemClick(position);
                    }
                }
            });
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater
                .from(parent.getContext())
                .inflate(R.layout.log_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LogActivity.LogItem item = logItems.get(position);
        holder.logType.setText(item.type);
        holder.logTitle.setText(item.title);
        holder.logTimestamp.setText(item.timestamp);
    }

    @Override
    public int getItemCount() {
        return logItems.size();
    }
}
