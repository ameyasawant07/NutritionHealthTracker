package com.example.nutritionhealthtracker;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;

import com.example.nutritionhealthtracker.utils.DataManager;
import com.example.nutritionhealthtracker.utils.SmartAutomaticTrackingEngine;
import com.example.nutritionhealthtracker.utils.StepTrackerManager;
import com.example.nutritionhealthtracker.models.DailyActivitySummary;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class LiveActivityTrackerActivity extends AppCompatActivity {

    private static final String TAG = "LiveActivityTracker";

    // Views
    private TextView tvCurrentDate, tvActivityEmoji, tvActivityStatus, tvCadence;
    private TextView tvLiveSteps, tvLiveStepPercent, tvGoalLabel;
    private ProgressBar pbLiveSteps;
    private TextView tvSensorStatus;
    private TextView tvLiveDistance, tvLiveCalories, tvCalorieSource;
    private TextView tvLiveActiveTime, tvLiveWorkouts, tvWorkoutSource;
    private TextView tvLiveHR, tvHrAccuracyNote;
    private TextView tvLogWalkingDetail, tvWorkoutLogEntries;
    private TextView tvSessionTimer;
    private LinearLayout layoutSessionTimer;
    private Button btnStartStopWorkout;
    private Button btnWalkingWorkout, btnRunningWorkout, btnGymWorkout;
    private View liveIndicatorDot;

    // State
    private boolean isWorkoutActive = false;
    private long workoutStartTime = 0;
    private String selectedWorkoutType = "Walking";
    private final List<String> workoutSessionLog = new ArrayList<>();
    private int workoutSessionCount = 0;

    // Session elapsed time tracking
    private long sessionElapsedMs = 0;
    private long sessionStartBase = 0;

    // Previous step count for cadence
    private int prevStepsForCadence = 0;
    private long prevCadenceTime = 0;
    private int currentCadence = 0;

    // Handlers
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private Runnable uiUpdateRunnable;
    private Runnable sessionTimerRunnable;

    // Step update receiver
    private final BroadcastReceiver stepUpdateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateAllMetrics();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        DataManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_live_tracker);

        View root = findViewById(android.R.id.content);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        }

        initViews();
        setupButtons();
        checkSensorAvailability();
        startLiveIndicatorAnimation();

        // Set date
        tvCurrentDate.setText(new SimpleDateFormat("EEEE, dd/MM/yyyy", Locale.US).format(new Date()));

        // Start sensor tracking
        StepTrackerManager.getInstance(this).startTracking();

        // Initial data load
        updateAllMetrics();

        // Ultra-fast auto-refresh every 300ms for real-time live step tracking
        uiUpdateRunnable = new Runnable() {
            @Override
            public void run() {
                updateAllMetrics();
                uiHandler.postDelayed(this, 300);
            }
        };
        uiHandler.postDelayed(uiUpdateRunnable, 300);
    }

    private void initViews() {
        tvCurrentDate = findViewById(R.id.tvCurrentDate);
        tvActivityEmoji = findViewById(R.id.tvActivityEmoji);
        tvActivityStatus = findViewById(R.id.tvActivityStatus);
        tvCadence = findViewById(R.id.tvCadence);
        tvLiveSteps = findViewById(R.id.tvLiveSteps);
        tvLiveStepPercent = findViewById(R.id.tvLiveStepPercent);
        tvGoalLabel = findViewById(R.id.tvGoalLabel);
        pbLiveSteps = findViewById(R.id.pbLiveSteps);
        tvSensorStatus = findViewById(R.id.tvSensorStatus);
        tvLiveDistance = findViewById(R.id.tvLiveDistance);
        tvLiveCalories = findViewById(R.id.tvLiveCalories);
        tvCalorieSource = findViewById(R.id.tvCalorieSource);
        tvLiveActiveTime = findViewById(R.id.tvLiveActiveTime);
        tvLiveWorkouts = findViewById(R.id.tvLiveWorkouts);
        tvWorkoutSource = findViewById(R.id.tvWorkoutSource);
        tvLiveHR = findViewById(R.id.tvLiveHR);
        tvHrAccuracyNote = findViewById(R.id.tvHrAccuracyNote);
        tvLogWalkingDetail = findViewById(R.id.tvLogWalkingDetail);
        tvWorkoutLogEntries = findViewById(R.id.tvWorkoutLogEntries);
        layoutSessionTimer = findViewById(R.id.layoutSessionTimer);
        tvSessionTimer = findViewById(R.id.tvSessionTimer);
        btnStartStopWorkout = findViewById(R.id.btnStartStopWorkout);
        btnWalkingWorkout = findViewById(R.id.btnWalkingWorkout);
        btnRunningWorkout = findViewById(R.id.btnRunningWorkout);
        btnGymWorkout = findViewById(R.id.btnGymWorkout);
        liveIndicatorDot = findViewById(R.id.liveIndicatorDot);

        // Back button
        View btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }
    }

    private void setupButtons() {
        // Workout type selection
        btnWalkingWorkout.setOnClickListener(v -> {
            selectedWorkoutType = "🚶 Walking";
            highlightWorkoutType(btnWalkingWorkout);
        });
        btnRunningWorkout.setOnClickListener(v -> {
            selectedWorkoutType = "🏃 Running";
            highlightWorkoutType(btnRunningWorkout);
        });
        btnGymWorkout.setOnClickListener(v -> {
            selectedWorkoutType = "💪 Gym";
            highlightWorkoutType(btnGymWorkout);
        });

        // Start/Stop workout session
        btnStartStopWorkout.setOnClickListener(v -> {
            if (!isWorkoutActive) {
                startWorkoutSession();
            } else {
                stopWorkoutSession();
            }
        });
    }

    private void highlightWorkoutType(Button selected) {
        btnWalkingWorkout.setAlpha(0.5f);
        btnRunningWorkout.setAlpha(0.5f);
        btnGymWorkout.setAlpha(0.5f);
        selected.setAlpha(1.0f);
    }

    private void startWorkoutSession() {
        isWorkoutActive = true;
        workoutStartTime = System.currentTimeMillis();
        sessionStartBase = SystemClock.elapsedRealtime();

        btnStartStopWorkout.setText("⏹  STOP WORKOUT SESSION");
        btnStartStopWorkout.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFFDC2626));
        layoutSessionTimer.setVisibility(View.VISIBLE);

        startSessionTimer();
    }

    private void stopWorkoutSession() {
        isWorkoutActive = false;
        long durationMs = System.currentTimeMillis() - workoutStartTime;
        long durationMins = TimeUnit.MILLISECONDS.toMinutes(durationMs);
        if (durationMins < 1) durationMins = 1;

        workoutSessionCount++;

        // Save session to DataManager
        String todayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        DataManager.savePedometerSteps(this, todayKey, DataManager.getPedometerSteps(this, todayKey));

        // Log entry
        String timeStamp = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
        workoutSessionLog.add(0, selectedWorkoutType + " — " + durationMins + " min  (" + timeStamp + ")");

        btnStartStopWorkout.setText("▶  START WORKOUT SESSION");
        btnStartStopWorkout.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF0D9488));
        layoutSessionTimer.setVisibility(View.GONE);
        tvSessionTimer.setText("00:00:00");

        uiHandler.removeCallbacks(sessionTimerRunnable);
        updateWorkoutLog();
        updateAllMetrics();
    }

    private void startSessionTimer() {
        sessionTimerRunnable = new Runnable() {
            @Override
            public void run() {
                if (isWorkoutActive) {
                    long elapsedMs = SystemClock.elapsedRealtime() - sessionStartBase;
                    long hours = TimeUnit.MILLISECONDS.toHours(elapsedMs);
                    long minutes = TimeUnit.MILLISECONDS.toMinutes(elapsedMs) % 60;
                    long seconds = TimeUnit.MILLISECONDS.toSeconds(elapsedMs) % 60;
                    tvSessionTimer.setText(String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds));
                    uiHandler.postDelayed(this, 1000);
                }
            }
        };
        uiHandler.post(sessionTimerRunnable);
    }

    private void updateWorkoutLog() {
        if (workoutSessionLog.isEmpty()) {
            tvWorkoutLogEntries.setText("No workout sessions logged yet.\nTap ▶ START WORKOUT SESSION above to begin.");
            tvWorkoutLogEntries.setTextColor(0xFF94A3B8);
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < workoutSessionLog.size(); i++) {
                if (i > 0) sb.append("\n");
                sb.append("  ✅  ").append(workoutSessionLog.get(i));
            }
            tvWorkoutLogEntries.setText(sb.toString());
            tvWorkoutLogEntries.setTextColor(0xFF0F172A);
        }
    }

    private void updateAllMetrics() {
        String todayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String displayDate = new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date());

        SmartAutomaticTrackingEngine.getDailySummary(this, todayKey, displayDate, summary -> {
            if (summary == null) return;

            runOnUiThread(() -> {
                int steps = summary.getSteps();
                int stepGoal = DataManager.getUserStepGoal(this);
                double distanceKm = summary.getDistanceKm();
                double calories = summary.getActivityCalories();
                int activeMinutes = summary.getActiveMinutes();
                double avgHr = summary.getAverageHeartRate();

                // --- Big step counter ---
                tvLiveSteps.setText(String.format(Locale.US, "%,d", steps));

                int stepPct = stepGoal > 0 ? Math.min(100, (int) (((double) steps / stepGoal) * 100)) : 0;
                tvLiveStepPercent.setText(stepPct + "%");
                pbLiveSteps.setProgress(stepPct);
                tvGoalLabel.setText(String.format(Locale.US, "Goal: %,d steps", stepGoal));

                // --- Cadence calculation (steps/min) ---
                long now = System.currentTimeMillis();
                if (prevCadenceTime > 0) {
                    long timeDiffMin = (now - prevCadenceTime);
                    int stepDiff = steps - prevStepsForCadence;
                    if (timeDiffMin > 0 && stepDiff >= 0) {
                        currentCadence = (int) ((stepDiff * 60000.0) / timeDiffMin);
                        currentCadence = Math.min(currentCadence, 220);
                    }
                }
                prevStepsForCadence = steps;
                prevCadenceTime = now;
                tvCadence.setText("Cadence: " + currentCadence + " steps/min");

                // --- Activity status ---
                String emoji, status;
                if (currentCadence > 120) {
                    emoji = "🏃";
                    status = "Running — Great pace!";
                } else if (currentCadence > 60) {
                    emoji = "🚶";
                    status = "Walking — Keep it up!";
                } else if (steps > 0) {
                    emoji = "🧍";
                    status = "Light Activity — Steps recorded";
                } else {
                    emoji = "🧍";
                    status = "Idle — Start walking to track!";
                }
                tvActivityEmoji.setText(emoji);
                tvActivityStatus.setText(status);

                // --- Distance ---
                tvLiveDistance.setText(String.format(Locale.US, "%.2f", distanceKm));

                // --- Calories ---
                tvLiveCalories.setText(String.format(Locale.US, "%.0f", calories));
                tvCalorieSource.setText(steps > 0 ? "~" + String.format(Locale.US, "%.0f", calories) + " kcal from " + String.format(Locale.US, "%,d", steps) + " steps" : "0.04 kcal per step");

                // --- Active Time (formatted) ---
                int totalMins = activeMinutes;
                int hours = totalMins / 60;
                int mins = totalMins % 60;
                if (hours > 0) {
                    tvLiveActiveTime.setText(String.format(Locale.US, "%dh %02dm", hours, mins));
                } else {
                    tvLiveActiveTime.setText(String.format(Locale.US, "%02d:%02d", hours, mins));
                }

                // --- Workouts ---
                int totalWorkouts = summary.getWorkoutCount() + workoutSessionCount;
                tvLiveWorkouts.setText(String.valueOf(totalWorkouts));
                tvWorkoutSource.setText(workoutSessionCount > 0
                        ? workoutSessionCount + " manual + auto detected"
                        : "Auto-detected from activity");

                // --- Heart Rate ---
                if (avgHr > 0) {
                    // Real data from Health Connect (wearable)
                    tvLiveHR.setText(String.format(Locale.US, "%.0f", avgHr));
                    tvHrAccuracyNote.setText("✅ REAL — From Health Connect (wearable data)\nAvg: " +
                            String.format(Locale.US, "%.0f", avgHr) + " BPM  •  Max: " +
                            String.format(Locale.US, "%.0f", summary.getMaxHeartRate()) + " BPM");
                } else if (currentCadence > 60) {
                    // Walking detected — show estimated walking HR
                    double estimatedHr = Math.min(108.0, 76.0 + (currentCadence * 0.25));
                    tvLiveHR.setText(String.format(Locale.US, "%.0f~", estimatedHr));
                    tvHrAccuracyNote.setText("⚠️ ESTIMATED — Phone has no HR sensor.\n" +
                            "For real HR, connect a smartwatch (Wear OS, Fitbit, Galaxy Watch) to Health Connect.");
                } else {
                    tvLiveHR.setText("--");
                    tvHrAccuracyNote.setText("⚠️ No HR data available.\n" +
                            "For accurate HR: pair a smartwatch or fitness band with Health Connect.\n" +
                            "Phones do not have built-in HR sensors.");
                }

                // --- Walking log entry ---
                tvLogWalkingDetail.setText(String.format(Locale.US, "%,d steps  •  %.2f km  •  %.0f kcal", steps, distanceKm, calories));
            });
        });
    }

    private void checkSensorAvailability() {
        SensorManager sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        boolean hasStepCounter = sm != null && sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null;
        boolean hasStepDetector = sm != null && sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null;
        boolean hasActivityPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                == PackageManager.PERMISSION_GRANTED;

        StringBuilder sb = new StringBuilder();

        if (!hasActivityPerm) {
            sb.append("❌ ACTIVITY_RECOGNITION permission not granted. Steps CANNOT be counted.\nGo to Settings → Apps → NutritionHealthTracker → Permissions → Physical Activity → Allow.\n\n");
        } else {
            sb.append("✅ Physical Activity permission: GRANTED\n");
        }

        if (hasStepCounter) {
            sb.append("✅ Step Counter sensor: Present and active (most accurate)\n");
        } else {
            sb.append("⚠️ Step Counter sensor: Not available on this device\n");
        }

        if (hasStepDetector) {
            sb.append("✅ Step Detector sensor: Present and active (real-time events)\n");
        } else {
            sb.append("⚠️ Step Detector sensor: Not available\n");
        }

        sb.append("📍 Walk 10–20 steps in your room to verify the counter above increases in real-time.");

        tvSensorStatus.setText(sb.toString());
    }

    private void startLiveIndicatorAnimation() {
        AlphaAnimation anim = new AlphaAnimation(1.0f, 0.0f);
        anim.setDuration(800);
        anim.setRepeatMode(Animation.REVERSE);
        anim.setRepeatCount(Animation.INFINITE);
        if (liveIndicatorDot != null) {
            liveIndicatorDot.startAnimation(anim);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            ContextCompat.registerReceiver(
                    this,
                    stepUpdateReceiver,
                    new IntentFilter(StepTrackerManager.ACTION_STEP_UPDATED),
                    ContextCompat.RECEIVER_NOT_EXPORTED
            );
        } catch (Exception ignored) {}
        StepTrackerManager.getInstance(this).setStepUpdateListener(steps -> updateAllMetrics());
        StepTrackerManager.getInstance(this).startTracking();
        updateAllMetrics();
    }

    @Override
    protected void onPause() {
        super.onPause();
        StepTrackerManager.getInstance(this).setStepUpdateListener(null);
        try {
            unregisterReceiver(stepUpdateReceiver);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        uiHandler.removeCallbacksAndMessages(null);
        if (isWorkoutActive) {
            stopWorkoutSession();
        }
    }
}
