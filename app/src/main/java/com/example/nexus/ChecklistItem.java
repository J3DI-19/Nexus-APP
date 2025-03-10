package com.example.nexus;

public class ChecklistItem {
    private String taskText;
    private boolean isChecked;

    public ChecklistItem(String taskText, boolean isChecked) {
        this.taskText = taskText;
        this.isChecked = isChecked;
    }

    public String getTaskText() {
        return taskText;
    }

    public boolean isChecked() {
        return isChecked;
    }

    public void setChecked(boolean checked) {
        isChecked = checked;
    }
}
