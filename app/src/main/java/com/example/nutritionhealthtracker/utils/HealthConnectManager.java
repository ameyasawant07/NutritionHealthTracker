package com.example.nutritionhealthtracker.utils;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.health.connect.client.HealthConnectClient;
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord;
import androidx.health.connect.client.records.DistanceRecord;
import androidx.health.connect.client.records.ExerciseSessionRecord;
import androidx.health.connect.client.records.HeartRateRecord;
import androidx.health.connect.client.records.NutritionRecord;
import androidx.health.connect.client.records.SleepSessionRecord;
import androidx.health.connect.client.records.StepsRecord;
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord;
import androidx.health.connect.client.records.WeightRecord;
import androidx.health.connect.client.request.ReadRecordsRequest;
import androidx.health.connect.client.response.ReadRecordsResponse;
import androidx.health.connect.client.time.TimeRangeFilter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import kotlin.Result;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.coroutines.EmptyCoroutineContext;

import android.util.Log;

public class HealthConnectManager {

    private static final String TAG = "HealthConnect";
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface HealthConnectCallback<T> {
        void onSuccess(T result);
        void onError(Exception e);
    }

    public static HealthConnectAvailability checkAvailability(Context context) {
        if (context == null) return HealthConnectAvailability.UNAVAILABLE;
        try {
            int sdkStatus = HealthConnectClient.getSdkStatus(context);
            Log.d(TAG, "checkAvailability SDK Status: " + sdkStatus);
            if (sdkStatus == HealthConnectClient.SDK_UNAVAILABLE) {
                return HealthConnectAvailability.UNAVAILABLE;
            } else if (sdkStatus == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) {
                return HealthConnectAvailability.REQUIRES_UPDATE;
            } else if (sdkStatus == HealthConnectClient.SDK_AVAILABLE) {
                return HealthConnectAvailability.AVAILABLE;
            }
        } catch (Exception e) {
            Log.e(TAG, "Exception checking Health Connect availability", e);
        }
        return HealthConnectAvailability.UNAVAILABLE;
    }

    public static HealthConnectClient getClient(Context context) {
        if (checkAvailability(context) != HealthConnectAvailability.AVAILABLE) {
            Log.w(TAG, "getClient: Health Connect unavailable on this device.");
            return null;
        }
        try {
            HealthConnectClient client = HealthConnectClient.getOrCreate(context);
            Log.d(TAG, "getClient: Successfully created HealthConnectClient instance.");
            return client;
        } catch (Exception e) {
            Log.e(TAG, "getClient: Exception creating HealthConnectClient", e);
            return null;
        }
    }

    public static void checkPermissions(Context context, HealthConnectCallback<Set<String>> callback) {
        HealthConnectClient client = getClient(context);
        if (client == null) {
            callback.onSuccess(new HashSet<>());
            return;
        }
        executor.execute(() -> {
            try {
                // Use the permission controller via the client to get granted permissions
                client.getPermissionController().getGrantedPermissions(new Continuation<Set<String>>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object result) {
                        mainHandler.post(() -> {
                            if (result instanceof Result.Failure) {
                                Throwable exc = ((Result.Failure) result).exception;
                                callback.onError(exc instanceof Exception ? (Exception) exc : new Exception(exc));
                            } else {
                                @SuppressWarnings("unchecked")
                                Set<String> granted = (Set<String>) result;
                                callback.onSuccess(granted != null ? granted : new HashSet<>());
                            }
                        });
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public static void readSteps(Context context, Instant startTime, Instant endTime, HealthConnectCallback<Integer> callback) {
        HealthConnectClient client = getClient(context);
        if (client == null) {
            callback.onSuccess(0);
            return;
        }
        executor.execute(() -> {
            try {
                TimeRangeFilter filter = TimeRangeFilter.between(startTime, endTime);
                ReadRecordsRequest<StepsRecord> request = new ReadRecordsRequest<>(
                        kotlin.jvm.JvmClassMappingKt.getKotlinClass(StepsRecord.class),
                        filter,
                        new HashSet<>(),
                        true,
                        1000,
                        null
                );

                client.readRecords(request, new Continuation<ReadRecordsResponse<StepsRecord>>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object result) {
                        mainHandler.post(() -> {
                            if (result instanceof Result.Failure) {
                                Throwable exc = ((Result.Failure) result).exception;
                                callback.onError(exc instanceof Exception ? (Exception) exc : new Exception(exc));
                            } else {
                                @SuppressWarnings("unchecked")
                                ReadRecordsResponse<StepsRecord> response = (ReadRecordsResponse<StepsRecord>) result;
                                int totalSteps = 0;
                                if (response != null && response.getRecords() != null) {
                                    for (StepsRecord record : response.getRecords()) {
                                        totalSteps += (int) record.getCount();
                                    }
                                }
                                callback.onSuccess(totalSteps);
                            }
                        });
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public static void readDistanceMeters(Context context, Instant startTime, Instant endTime, HealthConnectCallback<Double> callback) {
        HealthConnectClient client = getClient(context);
        if (client == null) {
            callback.onSuccess(0.0);
            return;
        }
        executor.execute(() -> {
            try {
                TimeRangeFilter filter = TimeRangeFilter.between(startTime, endTime);
                ReadRecordsRequest<DistanceRecord> request = new ReadRecordsRequest<>(
                        kotlin.jvm.JvmClassMappingKt.getKotlinClass(DistanceRecord.class),
                        filter,
                        new HashSet<>(),
                        true,
                        1000,
                        null
                );

                client.readRecords(request, new Continuation<ReadRecordsResponse<DistanceRecord>>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object result) {
                        mainHandler.post(() -> {
                            if (result instanceof Result.Failure) {
                                Throwable exc = ((Result.Failure) result).exception;
                                callback.onError(exc instanceof Exception ? (Exception) exc : new Exception(exc));
                            } else {
                                @SuppressWarnings("unchecked")
                                ReadRecordsResponse<DistanceRecord> response = (ReadRecordsResponse<DistanceRecord>) result;
                                double totalMeters = 0.0;
                                if (response != null && response.getRecords() != null) {
                                    for (DistanceRecord record : response.getRecords()) {
                                        if (record.getDistance() != null) {
                                            totalMeters += record.getDistance().getMeters();
                                        }
                                    }
                                }
                                callback.onSuccess(totalMeters);
                            }
                        });
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public static void readActivityCalories(Context context, Instant startTime, Instant endTime, HealthConnectCallback<Double> callback) {
        HealthConnectClient client = getClient(context);
        if (client == null) {
            callback.onSuccess(0.0);
            return;
        }
        executor.execute(() -> {
            try {
                TimeRangeFilter filter = TimeRangeFilter.between(startTime, endTime);
                ReadRecordsRequest<ActiveCaloriesBurnedRecord> request = new ReadRecordsRequest<>(
                        kotlin.jvm.JvmClassMappingKt.getKotlinClass(ActiveCaloriesBurnedRecord.class),
                        filter,
                        new HashSet<>(),
                        true,
                        1000,
                        null
                );

                client.readRecords(request, new Continuation<ReadRecordsResponse<ActiveCaloriesBurnedRecord>>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object result) {
                        mainHandler.post(() -> {
                            if (result instanceof Result.Failure) {
                                Throwable exc = ((Result.Failure) result).exception;
                                callback.onError(exc instanceof Exception ? (Exception) exc : new Exception(exc));
                            } else {
                                @SuppressWarnings("unchecked")
                                ReadRecordsResponse<ActiveCaloriesBurnedRecord> response = (ReadRecordsResponse<ActiveCaloriesBurnedRecord>) result;
                                double totalKcal = 0.0;
                                if (response != null && response.getRecords() != null) {
                                    for (ActiveCaloriesBurnedRecord record : response.getRecords()) {
                                        if (record.getEnergy() != null) {
                                            totalKcal += record.getEnergy().getKilocalories();
                                        }
                                    }
                                }
                                callback.onSuccess(totalKcal);
                            }
                        });
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public static void readExerciseSessions(Context context, Instant startTime, Instant endTime, HealthConnectCallback<List<ExerciseSessionRecord>> callback) {
        HealthConnectClient client = getClient(context);
        if (client == null) {
            callback.onSuccess(new ArrayList<>());
            return;
        }
        executor.execute(() -> {
            try {
                TimeRangeFilter filter = TimeRangeFilter.between(startTime, endTime);
                ReadRecordsRequest<ExerciseSessionRecord> request = new ReadRecordsRequest<>(
                        kotlin.jvm.JvmClassMappingKt.getKotlinClass(ExerciseSessionRecord.class),
                        filter,
                        new HashSet<>(),
                        true,
                        1000,
                        null
                );

                client.readRecords(request, new Continuation<ReadRecordsResponse<ExerciseSessionRecord>>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object result) {
                        mainHandler.post(() -> {
                            if (result instanceof Result.Failure) {
                                Throwable exc = ((Result.Failure) result).exception;
                                callback.onError(exc instanceof Exception ? (Exception) exc : new Exception(exc));
                            } else {
                                @SuppressWarnings("unchecked")
                                ReadRecordsResponse<ExerciseSessionRecord> response = (ReadRecordsResponse<ExerciseSessionRecord>) result;
                                List<ExerciseSessionRecord> records = response != null && response.getRecords() != null ? response.getRecords() : new ArrayList<>();
                                callback.onSuccess(records);
                            }
                        });
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public static void readHeartRate(Context context, Instant startTime, Instant endTime, HealthConnectCallback<List<HeartRateRecord>> callback) {
        HealthConnectClient client = getClient(context);
        if (client == null) {
            callback.onSuccess(new ArrayList<>());
            return;
        }
        executor.execute(() -> {
            try {
                TimeRangeFilter filter = TimeRangeFilter.between(startTime, endTime);
                ReadRecordsRequest<HeartRateRecord> request = new ReadRecordsRequest<>(
                        kotlin.jvm.JvmClassMappingKt.getKotlinClass(HeartRateRecord.class),
                        filter,
                        new HashSet<>(),
                        true,
                        1000,
                        null
                );

                client.readRecords(request, new Continuation<ReadRecordsResponse<HeartRateRecord>>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object result) {
                        mainHandler.post(() -> {
                            if (result instanceof Result.Failure) {
                                Throwable exc = ((Result.Failure) result).exception;
                                callback.onError(exc instanceof Exception ? (Exception) exc : new Exception(exc));
                            } else {
                                @SuppressWarnings("unchecked")
                                ReadRecordsResponse<HeartRateRecord> response = (ReadRecordsResponse<HeartRateRecord>) result;
                                List<HeartRateRecord> records = response != null && response.getRecords() != null ? response.getRecords() : new ArrayList<>();
                                callback.onSuccess(records);
                            }
                        });
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public static void readWeightRecords(Context context, Instant startTime, Instant endTime, HealthConnectCallback<List<WeightRecord>> callback) {
        HealthConnectClient client = getClient(context);
        if (client == null) {
            callback.onSuccess(new ArrayList<>());
            return;
        }
        executor.execute(() -> {
            try {
                TimeRangeFilter filter = TimeRangeFilter.between(startTime, endTime);
                ReadRecordsRequest<WeightRecord> request = new ReadRecordsRequest<>(
                        kotlin.jvm.JvmClassMappingKt.getKotlinClass(WeightRecord.class),
                        filter,
                        new HashSet<>(),
                        true,
                        1000,
                        null
                );

                client.readRecords(request, new Continuation<ReadRecordsResponse<WeightRecord>>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object result) {
                        mainHandler.post(() -> {
                            if (result instanceof Result.Failure) {
                                Throwable exc = ((Result.Failure) result).exception;
                                callback.onError(exc instanceof Exception ? (Exception) exc : new Exception(exc));
                            } else {
                                @SuppressWarnings("unchecked")
                                ReadRecordsResponse<WeightRecord> response = (ReadRecordsResponse<WeightRecord>) result;
                                List<WeightRecord> records = response != null && response.getRecords() != null ? response.getRecords() : new ArrayList<>();
                                callback.onSuccess(records);
                            }
                        });
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public static void readSleepSessions(Context context, Instant startTime, Instant endTime, HealthConnectCallback<List<SleepSessionRecord>> callback) {
        HealthConnectClient client = getClient(context);
        if (client == null) {
            callback.onSuccess(new ArrayList<>());
            return;
        }
        executor.execute(() -> {
            try {
                TimeRangeFilter filter = TimeRangeFilter.between(startTime, endTime);
                ReadRecordsRequest<SleepSessionRecord> request = new ReadRecordsRequest<>(
                        kotlin.jvm.JvmClassMappingKt.getKotlinClass(SleepSessionRecord.class),
                        filter,
                        new HashSet<>(),
                        true,
                        1000,
                        null
                );

                client.readRecords(request, new Continuation<ReadRecordsResponse<SleepSessionRecord>>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object result) {
                        mainHandler.post(() -> {
                            if (result instanceof Result.Failure) {
                                Throwable exc = ((Result.Failure) result).exception;
                                callback.onError(exc instanceof Exception ? (Exception) exc : new Exception(exc));
                            } else {
                                @SuppressWarnings("unchecked")
                                ReadRecordsResponse<SleepSessionRecord> response = (ReadRecordsResponse<SleepSessionRecord>) result;
                                List<SleepSessionRecord> records = response != null && response.getRecords() != null ? response.getRecords() : new ArrayList<>();
                                callback.onSuccess(records);
                            }
                        });
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public static void readNutritionRecords(Context context, Instant startTime, Instant endTime, HealthConnectCallback<List<NutritionRecord>> callback) {
        HealthConnectClient client = getClient(context);
        if (client == null) {
            callback.onSuccess(new ArrayList<>());
            return;
        }
        executor.execute(() -> {
            try {
                TimeRangeFilter filter = TimeRangeFilter.between(startTime, endTime);
                ReadRecordsRequest<NutritionRecord> request = new ReadRecordsRequest<>(
                        kotlin.jvm.JvmClassMappingKt.getKotlinClass(NutritionRecord.class),
                        filter,
                        new HashSet<>(),
                        true,
                        1000,
                        null
                );

                client.readRecords(request, new Continuation<ReadRecordsResponse<NutritionRecord>>() {
                    @NonNull
                    @Override
                    public CoroutineContext getContext() {
                        return EmptyCoroutineContext.INSTANCE;
                    }

                    @Override
                    public void resumeWith(@NonNull Object result) {
                        mainHandler.post(() -> {
                            if (result instanceof Result.Failure) {
                                Throwable exc = ((Result.Failure) result).exception;
                                callback.onError(exc instanceof Exception ? (Exception) exc : new Exception(exc));
                            } else {
                                @SuppressWarnings("unchecked")
                                ReadRecordsResponse<NutritionRecord> response = (ReadRecordsResponse<NutritionRecord>) result;
                                List<NutritionRecord> records = response != null && response.getRecords() != null ? response.getRecords() : new ArrayList<>();
                                callback.onSuccess(records);
                            }
                        });
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
}
