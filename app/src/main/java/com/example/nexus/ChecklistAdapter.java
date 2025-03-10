package com.example.nexus;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.BaseAdapter;
import java.util.ArrayList;

public class ChecklistAdapter extends BaseAdapter {
    private Context context;
    private ArrayList<ChecklistItem> taskList;

    public ChecklistAdapter(Context context, ArrayList<ChecklistItem> taskList) {
        this.context = context;
        this.taskList = taskList;
    }

    @Override
    public int getCount() {
        return taskList.size();
    }

    @Override
    public Object getItem(int position) {
        return taskList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_checklist, parent, false);
        }

        ChecklistItem task = taskList.get(position);

        CheckBox checkBox = convertView.findViewById(R.id.taskCheckBox);
        TextView taskText = convertView.findViewById(R.id.taskText);
        Button deleteButton = convertView.findViewById(R.id.deleteButton);

        taskText.setText(task.getTaskText());
        checkBox.setChecked(task.isChecked());

        checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> task.setChecked(isChecked));

        deleteButton.setOnClickListener(v -> {
            taskList.remove(position);
            notifyDataSetChanged();
        });

        return convertView;
    }
}
