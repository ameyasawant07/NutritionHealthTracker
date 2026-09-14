package com.example.nutritionhealthtracker.utils;

import android.content.Context;
import android.util.Log;

import com.example.nutritionhealthtracker.models.ActivityRecord;
import com.example.nutritionhealthtracker.models.DailyActivitySummary;
import com.example.nutritionhealthtracker.models.ExerciseRecord;
import com.example.nutritionhealthtracker.models.SleepRecord;

import androidx.health.connect.client.records.ExerciseSessionRecord;
import androidx.health.connect.client.records.HeartRateRecord;
import androidx.health.connect.client.records.SleepSessionRecord;
import androidx.health.connect.client.records.WeightRecord;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HealthConnectSyncEngine {

    private static final String TAG = "HealthConnect";
    private static final DateTimeFormatter DISPLAY_DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US);
    private static final DateTimeFormatter KEY_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US);

    public interface SyncCallback {
        void onSyncComplete(boolean success, String message);
    }

    public static void performSync(Context context, SyncCallback callback) {
        if (context == null) {
            if (callback != null) callback.onSyncComplete(false, "Invalid context");
            return;
        }

        HealthConnectAvailability availability = HealthConnectManager.checkAvailability(context);
        if (availability != HealthConnectAvailability.AVAILABLE) {
            if (callback != null) callback.onSyncComplete(false, "Health Connect unavailable: " + availability.getDisplayStatus());
            return;
        }

        // Current time range (today and past 7 days)
        ZonedDateTime nowZoned = ZonedDateTime.now(ZoneId.systemDefault());
        ZonedDateTime startZoned = nowZoned.truncatedTo(ChronoUnit.DAYS).minusDays(7);
        Instant startTime = startZoned.toInstant();
        Instant endTime = Instant.now();

        String currentUserId = DataManager.getCurrentUsername(context);

        // Step 1: Read Steps Today
        Instant todayStart = nowZoned.truncatedTo(ChronoUnit.DAYS).toInstant();
        Instant todayEnd = Instant.now();
        String todayKey = nowZoned.format(KEY_DATE_FORMAT);
        String todayDisplay = nowZoned.format(DISPLAY_DATE_FORMAT);

        HealthConnectManager.readSteps(context, todayStart, todayEnd, new HealthConnectManager.HealthConnectCallback<Integer>() {
            @Override
            public void onSuccess(Integer steps) {
                // Step 2: Read Distance
                HealthConnectManager.readDistanceMeters(context, todayStart, todayEnd, new HealthConnectManager.HealthConnectCallback<Double>() {
                    @Override
                    public void onSuccess(Double distanceMeters) {
                        // Step 3: Read Active Calories
                        HealthConnectManager.readActivityCalories(context, todayStart, todayEnd, new HealthConnectManager.HealthConnectCallback<Double>() {
                            @Override
                            public void onSuccess(Double activeCalories) {
                                // Step 4: Read Heart Rate
                                HealthConnectManager.readHeartRate(context, todayStart, todayEnd, new HealthConnectManager.HealthConnectCallback<List<HeartRateRecord>>() {
                                    @Override
                                    public void onSuccess(List<HeartRateRecord> hrRecords) {
                                        // Save Daily Activity Summary for Today
                                        DailyActivitySummary existingSummary = DataManager.getDailyActivitySummary(context, todayKey);
                                        DailyActivitySummary newSummary = new DailyActivitySummary(
                                                todayDisplay,
                                                todayKey,
                                                steps,
                                                distanceMeters / 1000.0,
                                                activeCalories,
                                                existingSummary != null ? existingSummary.getExerciseCalories() : 0.0,
                                                existingSummary != null ? existingSummary.getActiveMinutes() : 0,
                                                existingSummary != null ? existingSummary.getWorkoutCount() : 0,
                                                calculateAvgHr(hrRecords),
                                                calculateMaxHr(hrRecords),
                                                existingSummary != null ? existingSummary.getSleepDurationHours() : 0.0,
                                                DataManager.getWaterIntake(context, todayKey),
                                                DataManager.getNutritionRecord(context, todayKey) != null ? DataManager.getNutritionRecord(context, todayKey).getCalories() : 0,
                                                "HEALTH_CONNECT",
                                                existingSummary != null ? existingSummary.getSleepSource() : "MANUAL",
                                                existingSummary != null ? existingSummary.getWeightSource() : "MANUAL",
                                                existingSummary != null ? existingSummary.getWeightKg() : DataManager.getProfileWeight(context)
                                        );
                                        DataManager.saveDailyActivitySummary(context, newSummary);

                                        // Step 5: Read Exercise Sessions
                                        HealthConnectManager.readExerciseSessions(context, startTime, endTime, new HealthConnectManager.HealthConnectCallback<List<ExerciseSessionRecord>>() {
                                            @Override
                                            public void onSuccess(List<ExerciseSessionRecord> exercises) {
                                                if (exercises != null) {
                                                    for (ExerciseSessionRecord session : exercises) {
                                                        ExerciseRecord exRecord = ActivityDataMapper.mapExerciseSession(session, currentUserId);
                                                        if (exRecord != null) {
                                                            DataManager.saveExerciseRecord(context, exRecord);
                                                        }
                                                    }
                                                }

                                                // Step 6: Read Weight Records
                                                HealthConnectManager.readWeightRecords(context, startTime, endTime, new HealthConnectManager.HealthConnectCallback<List<WeightRecord>>() {
                                                    @Override
                                                    public void onSuccess(List<WeightRecord> weights) {
                                                        if (weights != null && !weights.isEmpty()) {
                                                            for (WeightRecord w : weights) {
                                                                com.example.nutritionhealthtracker.models.WeightRecord weightRecord = ActivityDataMapper.mapWeightRecord(w);
                                                                if (weightRecord != null) {
                                                                    DataManager.saveWeightRecord(context, weightRecord);
                                                                    DataManager.saveProfile(
                                                                            context,
                                                                            DataManager.getProfileName(context),
                                                                            DataManager.getProfileAge(context),
                                                                            DataManager.getProfileGender(context),
                                                                            DataManager.getProfileHeight(context),
                                                                            weightRecord.getWeightKg()
                                                                    );
                                                                }
                                                            }
                                                        }

                                                        // Step 7: Read Sleep Sessions
                                                        HealthConnectManager.readSleepSessions(context, startTime, endTime, new HealthConnectManager.HealthConnectCallback<List<SleepSessionRecord>>() {
                                                            @Override
                                                            public void onSuccess(List<SleepSessionRecord> sleeps) {
                                                                if (sleeps != null && !sleeps.isEmpty()) {
                                                                    for (SleepSessionRecord s : sleeps) {
                                                                        SleepRecord sleepRecord = ActivityDataMapper.mapSleepSession(s);
                                                                        if (sleepRecord != null) {
                                                                            DataManager.saveSleepRecord(context, sleepRecord);
                                                                        }
                                                                    }
                                                                }

                                                                // Complete sync
                                                                DataManager.saveLastHealthConnectSyncTimestamp(context, System.currentTimeMillis());
                                                                DataManager.setHealthConnectConnected(context, true);

                                                                if (callback != null) {
                                                                    callback.onSyncComplete(true, "Successfully synchronized Health Connect data");
                                                                }
                                                            }

                                                            @Override
                                                            public void onError(Exception e) {
                                                                finishSyncCompletedWithPartial(context, callback, "Sleep sync note: " + e.getMessage());
                                                            }
                                                        });
                                                    }

                                                    @Override
                                                    public void onError(Exception e) {
                                                        finishSyncCompletedWithPartial(context, callback, "Weight sync note: " + e.getMessage());
                                                    }
                                                });
                                            }

                                            @Override
                                            public void onError(Exception e) {
                                                finishSyncCompletedWithPartial(context, callback, "Exercise sync note: " + e.getMessage());
                                            }
                                        });
                                    }

                                    @Override
                                    public void onError(Exception e) {
                                        finishSyncCompletedWithPartial(context, callback, "Heart rate sync note: " + e.getMessage());
                                    }
                                });
                            }

                            @Override
                            public void onError(Exception e) {
                                finishSyncCompletedWithPartial(context, callback, "Active calories note: " + e.getMessage());
                            }
                        });
                    }

                    @Override
                    public void onError(Exception e) {
                        finishSyncCompletedWithPartial(context, callback, "Distance note: " + e.getMessage());
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                if (callback != null) {
                    callback.onSyncComplete(false, "Failed to read Health Connect steps: " + e.getMessage());
                }
            }
        });
    }

    private static void finishSyncCompletedWithPartial(Context context, SyncCallback callback, String note) {
        DataManager.saveLastHealthConnectSyncTimestamp(context, System.currentTimeMillis());
        DataManager.setHealthConnectConnected(context, true);
        if (callback != null) {
            callback.onSyncComplete(true, "Health Connect sync completed (" + note + ")");
        }
    }

    private static double calculateAvgHr(List<HeartRateRecord> hrRecords) {
        if (hrRecords == null || hrRecords.isEmpty()) return 0.0;
        double sum = 0.0;
        int count = 0;
        for (HeartRateRecord hr : hrRecords) {
            for (HeartRateRecord.Sample sample : hr.getSamples()) {
                sum += sample.getBeatsPerMinute();
                count++;
            }
        }
        return count > 0 ? sum / count : 0.0;
    }

    private static double calculateMaxHr(List<HeartRateRecord> hrRecords) {
        if (hrRecords == null || hrRecords.isEmpty()) return 0.0;
        double max = 0.0;
        for (HeartRateRecord hr : hrRecords) {
            for (HeartRateRecord.Sample sample : hr.getSamples()) {
                if (sample.getBeatsPerMinute() > max) {
                    max = sample.getBeatsPerMinute();
                }
            }
        }
        return max;
    }
}
