package com.example.nexus;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class LogAdapter extends RecyclerView.Adapter<LogAdapter.ViewHolder> {

    private Context context;
    private List<LogActivity.LogItem> logItems;
    private OnItemClickListener listener;

    // Interface for click listener
    public interface OnItemClickListener {
        void onItemClick(int position);
    }

    // Setter for the click listener
    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public LogAdapter(Context context, List<LogActivity.LogItem> logItems) {
        this.context = context;
        this.logItems = logItems;
    }

    // ViewHolder class for RecyclerView
    public class ViewHolder extends RecyclerView.ViewHolder {
        TextView logType;
        TextView logTitle;
        TextView logTimestamp;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            logType = itemView.findViewById(R.id.log_type);
            logTitle = itemView.findViewById(R.id.log_title);
            logTimestamp = itemView.findViewById(R.id.log_timestamp);

            // Handle item click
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
    public LogAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.log_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogAdapter.ViewHolder holder, int position) {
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
