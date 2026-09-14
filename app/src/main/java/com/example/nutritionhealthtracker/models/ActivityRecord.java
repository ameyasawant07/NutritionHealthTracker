package com.example.nutritionhealthtracker.models;

import org.json.JSONException;
import org.json.JSONObject;

public class ActivityRecord {
    private String recordId;
    private String userId;
    private String date;             // e.g. "11 Sep 2026"
    private String dateKey;          // e.g. "2026-09-11"
    private String startTime;        // e.g. "07:00 AM"
    private String endTime;          // e.g. "07:30 AM"
    private int steps;
    private double distanceMeters;
    private double caloriesBurned;
    private int durationMinutes;
    private String activityType;     // Walking, Running, Cycling, Workout, etc.
    private double averageHeartRate;
    private double maxHeartRate;
    private double averageSpeed;
    private String source;           // "HEALTH_CONNECT" or "MANUAL"
    private String sourcePackage;
    private String healthConnectRecordId;
    private long syncedAt;
    private long updatedAt;

    public ActivityRecord() {
        this.source = "HEALTH_CONNECT";
        this.syncedAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }

    public ActivityRecord(String recordId, String userId, String date, String dateKey, String startTime,
                          String endTime, int steps, double distanceMeters, double caloriesBurned,
                          int durationMinutes, String activityType, double averageHeartRate,
                          double maxHeartRate, double averageSpeed, String source, String sourcePackage,
                          String healthConnectRecordId) {
        this.recordId = recordId;
        this.userId = userId;
        this.date = date;
        this.dateKey = dateKey;
        this.startTime = startTime;
        this.endTime = endTime;
        this.steps = steps;
        this.distanceMeters = distanceMeters;
        this.caloriesBurned = caloriesBurned;
        this.durationMinutes = durationMinutes;
        this.activityType = activityType;
        this.averageHeartRate = averageHeartRate;
        this.maxHeartRate = maxHeartRate;
        this.averageSpeed = averageSpeed;
        this.source = source != null ? source : "HEALTH_CONNECT";
        this.sourcePackage = sourcePackage;
        this.healthConnectRecordId = healthConnectRecordId;
        this.syncedAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }

    public String getRecordId() { return recordId; }
    public void setRecordId(String recordId) { this.recordId = recordId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getDateKey() { return dateKey; }
    public void setDateKey(String dateKey) { this.dateKey = dateKey; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public int getSteps() { return steps; }
    public void setSteps(int steps) { this.steps = steps; }

    public double getDistanceMeters() { return distanceMeters; }
    public void setDistanceMeters(double distanceMeters) { this.distanceMeters = distanceMeters; }

    public double getCaloriesBurned() { return caloriesBurned; }
    public void setCaloriesBurned(double caloriesBurned) { this.caloriesBurned = caloriesBurned; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public String getActivityType() { return activityType; }
    public void setActivityType(String activityType) { this.activityType = activityType; }

    public double getAverageHeartRate() { return averageHeartRate; }
    public void setAverageHeartRate(double averageHeartRate) { this.averageHeartRate = averageHeartRate; }

    public double getMaxHeartRate() { return maxHeartRate; }
    public void setMaxHeartRate(double maxHeartRate) { this.maxHeartRate = maxHeartRate; }

    public double getAverageSpeed() { return averageSpeed; }
    public void setAverageSpeed(double averageSpeed) { this.averageSpeed = averageSpeed; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getSourcePackage() { return sourcePackage; }
    public void setSourcePackage(String sourcePackage) { this.sourcePackage = sourcePackage; }

    public String getHealthConnectRecordId() { return healthConnectRecordId; }
    public void setHealthConnectRecordId(String healthConnectRecordId) { this.healthConnectRecordId = healthConnectRecordId; }

    public long getSyncedAt() { return syncedAt; }
    public void setSyncedAt(long syncedAt) { this.syncedAt = syncedAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("recordId", recordId);
            o.put("userId", userId);
            o.put("date", date);
            o.put("dateKey", dateKey);
            o.put("startTime", startTime);
            o.put("endTime", endTime);
            o.put("steps", steps);
            o.put("distanceMeters", distanceMeters);
            o.put("caloriesBurned", caloriesBurned);
            o.put("durationMinutes", durationMinutes);
            o.put("activityType", activityType);
            o.put("averageHeartRate", averageHeartRate);
            o.put("maxHeartRate", maxHeartRate);
            o.put("averageSpeed", averageSpeed);
            o.put("source", source);
            o.put("sourcePackage", sourcePackage);
            o.put("healthConnectRecordId", healthConnectRecordId);
            o.put("syncedAt", syncedAt);
            o.put("updatedAt", updatedAt);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return o;
    }

    public static ActivityRecord fromJson(JSONObject o) {
        if (o == null) return null;
        ActivityRecord r = new ActivityRecord();
        r.setRecordId(o.optString("recordId", ""));
        r.setUserId(o.optString("userId", ""));
        r.setDate(o.optString("date", ""));
        r.setDateKey(o.optString("dateKey", ""));
        r.setStartTime(o.optString("startTime", ""));
        r.setEndTime(o.optString("endTime", ""));
        r.setSteps(o.optInt("steps", 0));
        r.setDistanceMeters(o.optDouble("distanceMeters", 0.0));
        r.setCaloriesBurned(o.optDouble("caloriesBurned", 0.0));
        r.setDurationMinutes(o.optInt("durationMinutes", 0));
        r.setActivityType(o.optString("activityType", "Workout"));
        r.setAverageHeartRate(o.optDouble("averageHeartRate", 0.0));
        r.setMaxHeartRate(o.optDouble("maxHeartRate", 0.0));
        r.setAverageSpeed(o.optDouble("averageSpeed", 0.0));
        r.setSource(o.optString("source", "HEALTH_CONNECT"));
        r.setSourcePackage(o.optString("sourcePackage", ""));
        r.setHealthConnectRecordId(o.optString("healthConnectRecordId", ""));
        r.setSyncedAt(o.optLong("syncedAt", System.currentTimeMillis()));
        r.setUpdatedAt(o.optLong("updatedAt", System.currentTimeMillis()));
        return r;
    }
}
