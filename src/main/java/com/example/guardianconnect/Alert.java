// Alert.java
package com.example.guardianconnect;

public class Alert {
    private String seniorId;
    private long timestamp;
    private String status; // "pending", "resolved"
    private String location; // "latitude,longitude"
    private String alertId;

    public Alert() {}

    public String getSeniorId() { return seniorId; }
    public void setSeniorId(String seniorId) { this.seniorId = seniorId; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getAlertId() { return alertId; }
    public void setAlertId(String alertId) { this.alertId = alertId; }
}