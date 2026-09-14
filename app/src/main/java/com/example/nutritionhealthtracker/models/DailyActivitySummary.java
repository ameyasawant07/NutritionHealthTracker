package com.example.nutritionhealthtracker.models;

import org.json.JSONException;
import org.json.JSONObject;

public class DailyActivitySummary {
    private String date;             // e.g. "11 Sep 2026"
    private String dateKey;          // e.g. "2026-09-11"
    private int steps;
    private double distanceKm;
    private double activityCalories; // Activity/Active calories burned
    private double exerciseCalories; // Explicit exercise calories
    private int activeMinutes;
    private int workoutCount;
    private double averageHeartRate;
    private double maxHeartRate;
    private double sleepDurationHours;
    private int waterIntakeMl;
    private int foodCalories;
    private String stepsSource;      // "HEALTH_CONNECT" or "MANUAL"
    private String sleepSource;
    private String weightSource;
    private double weightKg;

    public DailyActivitySummary() {
        this.stepsSource = "HEALTH_CONNECT";
        this.sleepSource = "HEALTH_CONNECT";
        this.weightSource = "HEALTH_CONNECT";
    }

    public DailyActivitySummary(String date, String dateKey, int steps, double distanceKm,
                                double activityCalories, double exerciseCalories, int activeMinutes,
                                int workoutCount, double averageHeartRate, double maxHeartRate,
                                double sleepDurationHours, int waterIntakeMl, int foodCalories,
                                String stepsSource, String sleepSource, String weightSource, double weightKg) {
        this.date = date;
        this.dateKey = dateKey;
        this.steps = steps;
        this.distanceKm = distanceKm;
        this.activityCalories = activityCalories;
        this.exerciseCalories = exerciseCalories;
        this.activeMinutes = activeMinutes;
        this.workoutCount = workoutCount;
        this.averageHeartRate = averageHeartRate;
        this.maxHeartRate = maxHeartRate;
        this.sleepDurationHours = sleepDurationHours;
        this.waterIntakeMl = waterIntakeMl;
        this.foodCalories = foodCalories;
        this.stepsSource = stepsSource != null ? stepsSource : "HEALTH_CONNECT";
        this.sleepSource = sleepSource != null ? sleepSource : "HEALTH_CONNECT";
        this.weightSource = weightSource != null ? weightSource : "HEALTH_CONNECT";
        this.weightKg = weightKg;
    }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getDateKey() { return dateKey; }
    public void setDateKey(String dateKey) { this.dateKey = dateKey; }

    public int getSteps() { return steps; }
    public void setSteps(int steps) { this.steps = steps; }

    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }

    public double getActivityCalories() { return activityCalories; }
    public void setActivityCalories(double activityCalories) { this.activityCalories = activityCalories; }

    public double getExerciseCalories() { return exerciseCalories; }
    public void setExerciseCalories(double exerciseCalories) { this.exerciseCalories = exerciseCalories; }

    public int getActiveMinutes() { return activeMinutes; }
    public void setActiveMinutes(int activeMinutes) { this.activeMinutes = activeMinutes; }

    public int getWorkoutCount() { return workoutCount; }
    public void setWorkoutCount(int workoutCount) { this.workoutCount = workoutCount; }

    public double getAverageHeartRate() { return averageHeartRate; }
    public void setAverageHeartRate(double averageHeartRate) { this.averageHeartRate = averageHeartRate; }

    public double getMaxHeartRate() { return maxHeartRate; }
    public void setMaxHeartRate(double maxHeartRate) { this.maxHeartRate = maxHeartRate; }

    public double getSleepDurationHours() { return sleepDurationHours; }
    public void setSleepDurationHours(double sleepDurationHours) { this.sleepDurationHours = sleepDurationHours; }

    public int getWaterIntakeMl() { return waterIntakeMl; }
    public void setWaterIntakeMl(int waterIntakeMl) { this.waterIntakeMl = waterIntakeMl; }

    public int getFoodCalories() { return foodCalories; }
    public void setFoodCalories(int foodCalories) { this.foodCalories = foodCalories; }

    public String getStepsSource() { return stepsSource; }
    public void setStepsSource(String stepsSource) { this.stepsSource = stepsSource; }

    public String getSleepSource() { return sleepSource; }
    public void setSleepSource(String sleepSource) { this.sleepSource = sleepSource; }

    public String getWeightSource() { return weightSource; }
    public void setWeightSource(String weightSource) { this.weightSource = weightSource; }

    public double getWeightKg() { return weightKg; }
    public void setWeightKg(double weightKg) { this.weightKg = weightKg; }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("date", date);
            o.put("dateKey", dateKey);
            o.put("steps", steps);
            o.put("distanceKm", distanceKm);
            o.put("activityCalories", activityCalories);
            o.put("exerciseCalories", exerciseCalories);
            o.put("activeMinutes", activeMinutes);
            o.put("workoutCount", workoutCount);
            o.put("averageHeartRate", averageHeartRate);
            o.put("maxHeartRate", maxHeartRate);
            o.put("sleepDurationHours", sleepDurationHours);
            o.put("waterIntakeMl", waterIntakeMl);
            o.put("foodCalories", foodCalories);
            o.put("stepsSource", stepsSource);
            o.put("sleepSource", sleepSource);
            o.put("weightSource", weightSource);
            o.put("weightKg", weightKg);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return o;
    }

    public static DailyActivitySummary fromJson(JSONObject o) {
        if (o == null) return null;
        DailyActivitySummary s = new DailyActivitySummary();
        s.setDate(o.optString("date", ""));
        s.setDateKey(o.optString("dateKey", ""));
        s.setSteps(o.optInt("steps", 0));
        s.setDistanceKm(o.optDouble("distanceKm", 0.0));
        s.setActivityCalories(o.optDouble("activityCalories", 0.0));
        s.setExerciseCalories(o.optDouble("exerciseCalories", 0.0));
        s.setActiveMinutes(o.optInt("activeMinutes", 0));
        s.setWorkoutCount(o.optInt("workoutCount", 0));
        s.setAverageHeartRate(o.optDouble("averageHeartRate", 0.0));
        s.setMaxHeartRate(o.optDouble("maxHeartRate", 0.0));
        s.setSleepDurationHours(o.optDouble("sleepDurationHours", 0.0));
        s.setWaterIntakeMl(o.optInt("waterIntakeMl", 0));
        s.setFoodCalories(o.optInt("foodCalories", 0));
        s.setStepsSource(o.optString("stepsSource", "HEALTH_CONNECT"));
        s.setSleepSource(o.optString("sleepSource", "HEALTH_CONNECT"));
        s.setWeightSource(o.optString("weightSource", "HEALTH_CONNECT"));
        s.setWeightKg(o.optDouble("weightKg", 0.0));
        return s;
    }
}
