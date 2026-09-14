package com.example.nutritionhealthtracker.utils;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StepTrackerManager implements SensorEventListener {

    private static final String TAG = "StepTrackerManager";
    public static final String ACTION_STEP_UPDATED = "com.example.nutritionhealthtracker.ACTION_STEP_UPDATED";

    public interface StepUpdateListener {
        void onStepUpdated(int stepsToday);
    }

    private static StepTrackerManager instance;
    private final Context context;
    private final SensorManager sensorManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Sensor stepCounterSensor;
    private Sensor stepDetectorSensor;
    private boolean isTracking = false;
    private StepUpdateListener stepUpdateListener;

    // Zero-latency timing thresholds for instant step counting
    private static final long MIN_STEP_INTERVAL_MS = 180; // Max ~333 steps/min
    private long lastStepTimeMs = 0;

    private StepTrackerManager(Context context) {
        this.context = context.getApplicationContext();
        this.sensorManager = (SensorManager) this.context.getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
        }
    }

    public static synchronized StepTrackerManager getInstance(Context context) {
        if (instance == null) {
            instance = new StepTrackerManager(context);
        }
        return instance;
    }

    public void setStepUpdateListener(StepUpdateListener listener) {
        this.stepUpdateListener = listener;
    }

    public synchronized void startTracking() {
        if (isTracking) return;
        if (sensorManager == null) {
            Log.w(TAG, "SensorManager unavailable");
            return;
        }

        boolean registered = false;

        // DUAL-ENGINE 1: Instant Real-Time Step Detector (0 ms latency step-by-step trigger)
        if (stepDetectorSensor != null) {
            boolean success = sensorManager.registerListener(this, stepDetectorSensor, SensorManager.SENSOR_DELAY_FASTEST);
            if (success) {
                registered = true;
                Log.d(TAG, "Registered Step Detector Sensor (Instant 0ms Latency)");
            }
        }

        // DUAL-ENGINE 2: Hardware Step Counter (Background & Pocket Cumulative Sync)
        if (stepCounterSensor != null) {
            boolean success = sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_FASTEST);
            if (success) {
                registered = true;
                Log.d(TAG, "Registered Hardware Step Counter Sensor (Pocket Sync)");
            }
        }

        if (registered) {
            isTracking = true;
        } else {
            Log.w(TAG, "Hardware step sensors not available on this device");
        }
    }

    public synchronized void stopTracking() {
        if (!isTracking || sensorManager == null) return;
        try {
            sensorManager.unregisterListener(this);
            isTracking = false;
            Log.d(TAG, "Unregistered step sensors");
        } catch (Exception e) {
            Log.e(TAG, "Error unregistering step sensors", e);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.values == null || event.values.length == 0) return;

        String todayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        long now = System.currentTimeMillis();

        if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
            // INSTANT STEP TRIGGER (0 ms delay)
            if (event.values[0] == 1.0f) {
                long timeDiff = now - lastStepTimeMs;

                // Anti-Shake Noise Filter: Ignore rapid shaking (< 180ms between steps)
                if (timeDiff < MIN_STEP_INTERVAL_MS && lastStepTimeMs > 0) {
                    return;
                }

                lastStepTimeMs = now;

                // Increment step count INSTANTLY in DataManager & notify UI in real-time
                DataManager.incrementPedometerSteps(context, todayKey, 1);
                int updatedSteps = DataManager.getPedometerSteps(context, todayKey);
                notifyStepUpdated(updatedSteps);
            }

        } else if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            // CUMULATIVE HARDWARE SYNC (Ensures no steps missed during screen-off pocket walking)
            int rawCount = (int) event.values[0];
            int baseline = DataManager.getStepCounterBaseline(context, todayKey);

            if (baseline < 0 || baseline > rawCount) {
                baseline = rawCount;
                DataManager.saveStepCounterBaseline(context, todayKey, baseline);
            }

            int unverifiedStepsToday = Math.max(0, rawCount - baseline);
            int currentSaved = DataManager.getPedometerSteps(context, todayKey);

            if (unverifiedStepsToday > currentSaved) {
                DataManager.savePedometerSteps(context, todayKey, unverifiedStepsToday);
                notifyStepUpdated(unverifiedStepsToday);
                Log.d(TAG, "Hardware step counter synced: " + unverifiedStepsToday + " steps");
            }
        }
    }

    private void notifyStepUpdated(int stepsToday) {
        // Direct UI Listener callback for 0ms instant UI update
        mainHandler.post(() -> {
            if (stepUpdateListener != null) {
                stepUpdateListener.onStepUpdated(stepsToday);
            }
        });

        // Broadcast fallback
        Intent intent = new Intent(ACTION_STEP_UPDATED);
        intent.setPackage(context.getPackageName());
        context.sendBroadcast(intent);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No action needed
    }
}
