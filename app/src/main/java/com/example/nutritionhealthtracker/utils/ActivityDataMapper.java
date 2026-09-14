package com.example.nutritionhealthtracker.utils;

import com.example.nutritionhealthtracker.models.ActivityRecord;
import com.example.nutritionhealthtracker.models.ExerciseRecord;
import com.example.nutritionhealthtracker.models.SleepRecord;

import androidx.health.connect.client.records.ExerciseSessionRecord;
import androidx.health.connect.client.records.HeartRateRecord;
import androidx.health.connect.client.records.SleepSessionRecord;
import androidx.health.connect.client.records.WeightRecord;

import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ActivityDataMapper {

    private static final DateTimeFormatter DISPLAY_DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US);
    private static final DateTimeFormatter KEY_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);

    public static ExerciseRecord mapExerciseSession(ExerciseSessionRecord record, String userId) {
        if (record == null) return null;
        Instant startTime = record.getStartTime();
        Instant endTime = record.getEndTime();
        ZonedDateTime startZoned = ZonedDateTime.ofInstant(startTime, ZoneId.systemDefault());

        String dateStr = startZoned.format(DISPLAY_DATE_FORMAT);
        String dateKeyStr = startZoned.format(KEY_DATE_FORMAT);
        String timeStr = startZoned.format(TIME_FORMAT);

        long durationMinutes = Duration.between(startTime, endTime).toMinutes();
        if (durationMinutes <= 0) durationMinutes = 1;

        String exerciseType = mapExerciseTypeToString(record.getExerciseType());
        String recordId = record.getMetadata().getId();
        String sourcePkg = record.getMetadata().getDataOrigin().getPackageName();

        return new ExerciseRecord(
                dateStr,
                dateKeyStr,
                timeStr,
                exerciseType,
                (int) durationMinutes,
                0.0,
                "HEALTH_CONNECT",
                recordId
        );
    }

    public static com.example.nutritionhealthtracker.models.WeightRecord mapWeightRecord(WeightRecord record) {
        if (record == null || record.getWeight() == null) return null;
        Instant time = record.getTime();
        ZonedDateTime zoned = ZonedDateTime.ofInstant(time, ZoneId.systemDefault());

        String dateStr = zoned.format(DISPLAY_DATE_FORMAT);
        String dateKeyStr = zoned.format(KEY_DATE_FORMAT);
        String timeStr = zoned.format(TIME_FORMAT);

        double weightKg = record.getWeight().getKilograms();
        String recordId = record.getMetadata().getId();

        return new com.example.nutritionhealthtracker.models.WeightRecord(
                dateStr,
                dateKeyStr,
                timeStr,
                weightKg,
                "HEALTH_CONNECT",
                recordId
        );
    }

    public static SleepRecord mapSleepSession(SleepSessionRecord record) {
        if (record == null) return null;
        Instant startTime = record.getStartTime();
        Instant endTime = record.getEndTime();
        ZonedDateTime startZoned = ZonedDateTime.ofInstant(startTime, ZoneId.systemDefault());
        ZonedDateTime endZoned = ZonedDateTime.ofInstant(endTime, ZoneId.systemDefault());

        String dateStr = startZoned.format(DISPLAY_DATE_FORMAT);
        String dateKeyStr = startZoned.format(KEY_DATE_FORMAT);
        String sleepTimeStr = startZoned.format(TIME_FORMAT);
        String wakeTimeStr = endZoned.format(TIME_FORMAT);

        double durationHours = Duration.between(startTime, endTime).toMinutes() / 60.0;
        if (durationHours < 0) durationHours = 0.0;

        String recordId = record.getMetadata().getId();

        return new SleepRecord(
                dateStr,
                dateKeyStr,
                sleepTimeStr,
                wakeTimeStr,
                durationHours,
                "HEALTH_CONNECT",
                recordId
        );
    }

    public static ActivityRecord mapToActivityRecord(String userId, String dateKey, String dateStr,
                                                      int steps, double distanceMeters, double caloriesBurned,
                                                      int durationMinutes, String activityType,
                                                      List<HeartRateRecord> heartRateRecords,
                                                      String healthConnectRecordId, String sourcePkg) {
        double avgHr = 0.0;
        double maxHr = 0.0;
        if (heartRateRecords != null && !heartRateRecords.isEmpty()) {
            double sum = 0.0;
            int count = 0;
            for (HeartRateRecord hr : heartRateRecords) {
                if (!hr.getSamples().isEmpty()) {
                    for (HeartRateRecord.Sample sample : hr.getSamples()) {
                        long bpm = sample.getBeatsPerMinute();
                        sum += bpm;
                        count++;
                        if (bpm > maxHr) maxHr = bpm;
                    }
                }
            }
            if (count > 0) avgHr = sum / count;
        }

        String recordId = healthConnectRecordId != null ? healthConnectRecordId : "act_" + System.currentTimeMillis();
        String timeNow = ZonedDateTime.now().format(TIME_FORMAT);

        return new ActivityRecord(
                recordId,
                userId,
                dateStr,
                dateKey,
                timeNow,
                timeNow,
                steps,
                distanceMeters,
                caloriesBurned,
                durationMinutes,
                activityType != null ? activityType : "General Activity",
                avgHr,
                maxHr,
                0.0,
                "HEALTH_CONNECT",
                sourcePkg,
                healthConnectRecordId
        );
    }

    public static String mapExerciseTypeToString(int typeConstant) {
        switch (typeConstant) {
            case ExerciseSessionRecord.EXERCISE_TYPE_WALKING:
                return "Walking";
            case ExerciseSessionRecord.EXERCISE_TYPE_RUNNING:
                return "Running";
            case ExerciseSessionRecord.EXERCISE_TYPE_BIKING:
                return "Cycling";
            case ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL:
            case ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER:
                return "Swimming";
            case ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING:
            case ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING:
                return "Strength Training";
            case ExerciseSessionRecord.EXERCISE_TYPE_HIKING:
                return "Hiking";
            case ExerciseSessionRecord.EXERCISE_TYPE_YOGA:
                return "Yoga";
            case ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING:
                return "HIIT";
            default:
                return "Workout";
        }
    }
}
