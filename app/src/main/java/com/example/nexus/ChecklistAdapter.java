package com.example.nexus;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import java.util.ArrayList;

public class ChecklistAdapter extends ArrayAdapter<ChecklistItem> {
    private final DatabaseHelper databaseHelper;

    public ChecklistAdapter(Context context, ArrayList<ChecklistItem> checklistItems, DatabaseHelper databaseHelper) {
        super(context, 0, checklistItems);
        this.databaseHelper = databaseHelper;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_checklist, parent, false);
        }

        ChecklistItem item = getItem(position);
        TextView taskText = convertView.findViewById(R.id.taskText);
        CheckBox checkBox = convertView.findViewById(R.id.itemCheckBox);
        Button deleteButton = convertView.findViewById(R.id.deleteButton); // ✅ Fixed Button issue

        taskText.setText(item.getTaskText());
        checkBox.setChecked(item.isChecked());

        checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            item.setChecked(isChecked);
            databaseHelper.updateChecklistItem(item);
        });

        deleteButton.setOnClickListener(v -> {
            databaseHelper.deleteChecklistItem(item);
            remove(item);
            notifyDataSetChanged();
        });

        return convertView;
    }
}
