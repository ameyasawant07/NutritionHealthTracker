package com.example.nutritionhealthtracker.utils;

import android.content.Context;

import com.example.nutritionhealthtracker.models.DailyActivitySummary;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SmartAutomaticTrackingEngine {

    public interface TrackingSummaryCallback {
        void onSummaryReady(DailyActivitySummary summary);
    }

    public static void getDailySummary(Context context, String dateKey, String displayDate, TrackingSummaryCallback callback) {
        if (context == null || callback == null) return;

        // Base DataManager reads
        int manualWater = DataManager.getWaterIntake(context, dateKey);
        com.example.nutritionhealthtracker.models.NutritionRecord nutrition = DataManager.getNutritionRecord(context, dateKey);
        int foodCalories = nutrition != null ? nutrition.getCalories() : 0;

        com.example.nutritionhealthtracker.models.WeightRecord weightRecord = DataManager.getLatestWeightRecord(context);
        double weightKg = weightRecord != null ? weightRecord.getWeightKg() : DataManager.getProfileWeight(context);
        String weightSource = weightRecord != null ? weightRecord.getSource() : "MANUAL";

        com.example.nutritionhealthtracker.models.SleepRecord sleepRecord = DataManager.getLatestSleepRecord(context);
        double sleepHours = sleepRecord != null ? sleepRecord.getDurationHours() : 0.0;
        String sleepSource = sleepRecord != null ? sleepRecord.getSource() : "MANUAL";

        int exerciseMinutes = DataManager.getExerciseMinutesForDate(context, dateKey);

        // Fetch stored Health Connect Activity Summary if available
        DailyActivitySummary storedSummary = DataManager.getDailyActivitySummary(context, dateKey);

        int hcSteps = storedSummary != null ? storedSummary.getSteps() : 0;
        int pedometerSteps = DataManager.getPedometerSteps(context, dateKey);
        int finalSteps = Math.max(pedometerSteps, hcSteps);

        double pedometerDistance = pedometerSteps * 0.00075;
        double hcDistance = storedSummary != null ? storedSummary.getDistanceKm() : 0.0;
        double finalDistanceKm = Math.max(pedometerDistance, hcDistance);

        double pedometerCalories = pedometerSteps * 0.04;
        double hcCalories = storedSummary != null ? storedSummary.getActivityCalories() : 0.0;
        double finalActivityCalories = Math.max(pedometerCalories, hcCalories);

        double finalExerciseCalories = storedSummary != null ? storedSummary.getExerciseCalories() : 0.0;

        int pedometerActiveMinutes = pedometerSteps / 100;
        int hcActiveMinutes = storedSummary != null ? storedSummary.getActiveMinutes() : 0;
        int finalActiveMinutes = Math.max(exerciseMinutes, Math.max(pedometerActiveMinutes, hcActiveMinutes));

        int workoutCount = (storedSummary != null && storedSummary.getWorkoutCount() > 0) ? storedSummary.getWorkoutCount() : (finalSteps >= 50 ? 1 : (exerciseMinutes > 0 ? 1 : 0));

        double avgHr = storedSummary != null ? storedSummary.getAverageHeartRate() : 0.0;
        double maxHr = storedSummary != null ? storedSummary.getMaxHeartRate() : 0.0;
        if (avgHr == 0.0 && finalSteps > 0) {
            avgHr = Math.min(108.0, 76.0 + (pedometerSteps / 120.0));
            maxHr = Math.min(130.0, avgHr + 14.0);
        }

        String stepsSource;
        if (pedometerSteps > 0 && hcSteps > 0) {
            stepsSource = "Sensors + Health Connect";
        } else if (pedometerSteps > 0) {
            stepsSource = "Real-time Sensor";
        } else if (hcSteps > 0) {
            stepsSource = "Health Connect";
        } else {
            stepsSource = "Real-time Sensor";
        }

        DailyActivitySummary summary = new DailyActivitySummary(
                displayDate,
                dateKey,
                finalSteps,
                finalDistanceKm,
                finalActivityCalories,
                finalExerciseCalories,
                finalActiveMinutes,
                workoutCount,
                avgHr,
                maxHr,
                sleepHours,
                manualWater,
                foodCalories,
                stepsSource,
                sleepSource,
                weightSource,
                weightKg
        );

        callback.onSummaryReady(summary);
    }

    public static int calculateDailyWellnessScore(Context context, DailyActivitySummary summary) {
        if (summary == null) return 0;

        int totalCategoriesAvailable = 0;
        double totalScoreAccumulated = 0;

        // 1. Steps Score
        int stepGoal = DataManager.getUserStepGoal(context);
        if (summary.getSteps() > 0 && stepGoal > 0) {
            double stepPct = Math.min(1.0, (double) summary.getSteps() / stepGoal);
            totalScoreAccumulated += (stepPct * 100);
            totalCategoriesAvailable++;
        }

        // 2. Water Score
        int waterTarget = DataManager.getUserWaterTarget(context);
        if (summary.getWaterIntakeMl() > 0 && waterTarget > 0) {
            double waterPct = Math.min(1.0, (double) summary.getWaterIntakeMl() / waterTarget);
            totalScoreAccumulated += (waterPct * 100);
            totalCategoriesAvailable++;
        }

        // 3. Sleep Score (Target ~8 Hours)
        if (summary.getSleepDurationHours() > 0) {
            double sleepPct = Math.min(1.0, summary.getSleepDurationHours() / 8.0);
            totalScoreAccumulated += (sleepPct * 100);
            totalCategoriesAvailable++;
        }

        // 4. Activity / Exercise Score (Target ~45 Minutes)
        if (summary.getActiveMinutes() > 0) {
            double actPct = Math.min(1.0, (double) summary.getActiveMinutes() / 45.0);
            totalScoreAccumulated += (actPct * 100);
            totalCategoriesAvailable++;
        }

        // 5. Food / Calorie Logging Score
        if (summary.getFoodCalories() > 0) {
            totalScoreAccumulated += 90; // Food logged
            totalCategoriesAvailable++;
        }

        if (totalCategoriesAvailable == 0) return 0;
        return (int) Math.round(totalScoreAccumulated / totalCategoriesAvailable);
    }
}
