package com.example.nexus;

public class ChecklistItem {
    private int id;  // Unique ID for database storage
    private String taskText;
    private boolean isChecked;

    public ChecklistItem(String taskText, boolean isChecked) {
        this.taskText = taskText;
        this.isChecked = isChecked;
    }

    public ChecklistItem(int id, String taskText, boolean isChecked) {
        this.id = id;
        this.taskText = taskText;
        this.isChecked = isChecked;
    }

    public int getId() {
        return id;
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
