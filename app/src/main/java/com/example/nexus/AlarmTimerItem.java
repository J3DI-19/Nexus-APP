package com.example.nexus;

public class AlarmTimerItem {
    private int id;
    private String displayName;
    private String repeatDays;
    private boolean enabled;
    private boolean isAlarm;

    // Constructor with repeatDays (for Alarms)
    public AlarmTimerItem(int id, String displayName, String repeatDays, boolean enabled, boolean isAlarm) {
        this.id = id;
        this.displayName = displayName;
        this.repeatDays = repeatDays;
        this.enabled = enabled;
        this.isAlarm = isAlarm;
    }

    // Constructor without repeatDays (for Timers)
    public AlarmTimerItem(int id, String displayName, boolean enabled, boolean isAlarm) {
        this(id, displayName, "", enabled, isAlarm);  // Assign an empty string as default repeatDays
    }

    public int getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getRepeatDays() { return repeatDays; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isAlarm() { return isAlarm; }
}
