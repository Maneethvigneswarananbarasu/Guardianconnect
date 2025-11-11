// SeniorStatus.java

package com.example.guardianconnect;

public class SeniorStatus {
    private String seniorId;
    private long lastCheckInTime;

    // Required empty constructor for Firebase
    public SeniorStatus() {}

    // Full constructor
    public SeniorStatus(String seniorId, long lastCheckInTime) {
        this.seniorId = seniorId;
        this.lastCheckInTime = lastCheckInTime;
    }

    // Getters
    public String getSeniorId() { return seniorId; }
    public long getLastCheckInTime() { return lastCheckInTime; }

    // Setters (Needed for Firebase deserialization, though not always used directly)
    public void setSeniorId(String seniorId) { this.seniorId = seniorId; }
    public void setLastCheckInTime(long lastCheckInTime) { this.lastCheckInTime = lastCheckInTime; }

    // Logic to determine if check-in is overdue (24 hours)
    public boolean isOverdue() {
        final long ONE_DAY_MS = 24 * 60 * 60 * 1000;
        return (System.currentTimeMillis() - lastCheckInTime) > ONE_DAY_MS;
    }
}