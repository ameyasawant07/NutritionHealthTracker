package com.example.nutritionhealthtracker;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.health.connect.client.PermissionController;

import com.example.nutritionhealthtracker.models.NutritionRecord;
import com.example.nutritionhealthtracker.models.SleepRecord;
import com.example.nutritionhealthtracker.models.WeightRecord;
import com.example.nutritionhealthtracker.utils.AlarmScheduler;
import com.example.nutritionhealthtracker.utils.CloudSyncEngine;
import com.example.nutritionhealthtracker.utils.DataManager;
import com.example.nutritionhealthtracker.utils.HealthConnectAvailability;
import com.example.nutritionhealthtracker.utils.HealthConnectManager;
import com.example.nutritionhealthtracker.utils.HealthConnectPermissionManager;
import com.example.nutritionhealthtracker.utils.HealthConnectSyncEngine;
import com.example.nutritionhealthtracker.utils.NotificationHelper;
import com.example.nutritionhealthtracker.utils.OfflineBannerHelper;
import com.example.nutritionhealthtracker.utils.SmartAutomaticTrackingEngine;
import com.example.nutritionhealthtracker.utils.StepTrackerManager;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private TextView tvGreeting, tvDashStreak, tvProgressPercent;
    private TextView tvWeight, tvBMI, tvWater, tvWaterSub, tvCalories, tvMeals, tvExercise, tvSleep;
    private TextView tvSteps, tvStepsPercent, tvDistance, tvActivityCalories, tvActiveMinutes, tvWorkouts, tvHeartRate, tvActivitySource, tvWellnessScore;
    private ProgressBar pbProgress, pbSteps;

    private MaterialCardView cardStreakBadge, cardWeight, cardWater, cardNutrition, cardExercise, cardSleep, cardTodayActivity;
    private MaterialCardView cardGraphs, cardDietHub, cardReports, cardHistory, cardExport, cardBackup, cardProfile, cardTips;
    private MaterialCardView cardAIAssistant, cardFoodScanner, cardSmartRec, cardSyncSettings, cardNotificationSettings, cardHCSettings;

    private static final String TAG = "MainActivity";
    private static final String PREF_HC_PERMISSION_REQUESTED = "hc_permission_requested";

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    AlarmScheduler.scheduleUserAlarms(MainActivity.this);
                }
            });

    private final ActivityResultLauncher<String> activityRecognitionPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    Log.d(TAG, "ACTIVITY_RECOGNITION granted. Starting hardware step tracker.");
                    StepTrackerManager.getInstance(MainActivity.this).startTracking();
                }
            });

    private final BroadcastReceiver stepUpdateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateDashboardData();
        }
    };

    // Health Connect permission launcher — registers the app with Health Connect on first launch
    private final ActivityResultLauncher<Set<String>> healthConnectPermissionLauncher =
            registerForActivityResult(
                    PermissionController.createRequestPermissionResultContract(),
                    grantedPermissions -> {
                        Log.d(TAG, "HC permission result on launch. Granted: " +
                                (grantedPermissions != null ? grantedPermissions.size() : 0));
                        if (grantedPermissions != null && !grantedPermissions.isEmpty()) {
                            DataManager.setHealthConnectConnected(this, true);
                            Log.d(TAG, "Health Connect permissions granted on first launch!");
                        }
                        // Mark as requested so we don't prompt again on every launch
                        this.getSharedPreferences("NutritionHealthTrackerPrefs", Context.MODE_PRIVATE).edit()
                                .putBoolean(PREF_HC_PERMISSION_REQUESTED, true).apply();
                    }
            );

    private OfflineBannerHelper offlineBannerHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        DataManager.applyTheme(this); // Apply saved theme before layout inflation
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        View mainRoot = findViewById(R.id.mainRoot);
        if (mainRoot != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainRoot, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        }

        NotificationHelper.createNotificationChannels(this);
        requestNotificationPermissionIfNeeded();
        requestActivityRecognitionPermissionIfNeeded();
        AlarmScheduler.scheduleUserAlarms(this);

        initViews();
        setupListeners();

        offlineBannerHelper = new OfflineBannerHelper(this);
        offlineBannerHelper.setupBanner();

        // Automatically request Health Connect permissions on first launch.
        // This registers our app with Health Connect so it appears in
        // Settings → Health Connect → App permissions.
        requestHealthConnectPermissionsIfNeeded();

        // Start hardware pedometer step sensor tracking
        StepTrackerManager.getInstance(this).startTracking();
    }

    /**
     * Silently initiates the Health Connect permission request on the first app launch.
     * Health Connect only shows an app under "App permissions" after the app has
     * called PermissionController.createRequestPermissionResultContract() at least once.
     */
    private void requestHealthConnectPermissionsIfNeeded() {
        boolean alreadyRequested = this.getSharedPreferences("NutritionHealthTrackerPrefs", Context.MODE_PRIVATE)
                .getBoolean(PREF_HC_PERMISSION_REQUESTED, false);
        if (alreadyRequested) {
            Log.d(TAG, "HC permissions already requested before. Skipping initial prompt.");
            return;
        }
        // Only prompt if Health Connect SDK is available on this device
        HealthConnectAvailability availability = HealthConnectManager.checkAvailability(this);
        if (availability == HealthConnectAvailability.AVAILABLE) {
            Log.d(TAG, "First launch: requesting Health Connect permissions to register app.");
            try {
                Set<String> permissions = HealthConnectPermissionManager.getRequiredPermissions();
                healthConnectPermissionLauncher.launch(permissions);
            } catch (Exception e) {
                Log.e(TAG, "Failed to launch HC permission request on first run", e);
                // Mark as attempted anyway to avoid infinite loops
                this.getSharedPreferences("NutritionHealthTrackerPrefs", Context.MODE_PRIVATE).edit()
                        .putBoolean(PREF_HC_PERMISSION_REQUESTED, true).apply();
            }
        } else {
            Log.w(TAG, "Health Connect not available on this device. Status: " + availability);
            // Mark as attempted so we don't retry every launch
            this.getSharedPreferences("NutritionHealthTrackerPrefs", Context.MODE_PRIVATE).edit()
                    .putBoolean(PREF_HC_PERMISSION_REQUESTED, true).apply();
        }
    }

    private void requestActivityRecognitionPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                    != PackageManager.PERMISSION_GRANTED) {
                activityRecognitionPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION);
            }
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
        } catch (Exception e) {
            Log.e(TAG, "Error registering stepUpdateReceiver", e);
        }
        StepTrackerManager.getInstance(this).setStepUpdateListener(steps -> updateDashboardData());
        StepTrackerManager.getInstance(this).startTracking();

        if (DataManager.isHealthConnectConnected(this)) {
            HealthConnectSyncEngine.performSync(this, (success, message) -> updateDashboardData());
        } else {
            updateDashboardData();
        }
        CloudSyncEngine.triggerAutoSyncIfAvailable(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        StepTrackerManager.getInstance(this).setStepUpdateListener(null);
        try {
            unregisterReceiver(stepUpdateReceiver);
        } catch (Exception e) {
            Log.e(TAG, "Error unregistering stepUpdateReceiver", e);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (offlineBannerHelper != null) {
            offlineBannerHelper.unregister();
        }
    }

    private void initViews() {
        tvGreeting = findViewById(R.id.tvGreeting);
        tvDashStreak = findViewById(R.id.tvDashStreak);
        tvProgressPercent = findViewById(R.id.tvDashProgressPercent);
        pbProgress = findViewById(R.id.pbDashProgress);

        tvWeight = findViewById(R.id.tvDashWeight);
        tvBMI = findViewById(R.id.tvDashBMI);
        tvWater = findViewById(R.id.tvDashWater);
        tvWaterSub = findViewById(R.id.tvDashWaterSub);
        tvCalories = findViewById(R.id.tvDashCalories);
        tvMeals = findViewById(R.id.tvDashMeals);
        tvExercise = findViewById(R.id.tvDashExercise);
        tvSleep = findViewById(R.id.tvDashSleep);

        cardStreakBadge = findViewById(R.id.cardStreakBadge);
        cardWeight = findViewById(R.id.cardWeight);
        cardWater = findViewById(R.id.cardWater);
        cardNutrition = findViewById(R.id.cardNutrition);
        cardExercise = findViewById(R.id.cardExercise);
        cardSleep = findViewById(R.id.cardSleep);
        cardGraphs = findViewById(R.id.cardGraphs);
        cardDietHub = findViewById(R.id.cardDietHub);
        cardReports = findViewById(R.id.cardReports);
        cardHistory = findViewById(R.id.cardHistory);
        cardExport = findViewById(R.id.cardExport);
        cardBackup = findViewById(R.id.cardBackup);
        cardProfile = findViewById(R.id.cardProfile);
        cardTips = findViewById(R.id.cardTips);
        cardAIAssistant = findViewById(R.id.cardAIAssistant);
        cardFoodScanner = findViewById(R.id.cardFoodScanner);
        cardSmartRec = findViewById(R.id.cardSmartRec);
        cardSyncSettings = findViewById(R.id.cardSyncSettings);
        cardNotificationSettings = findViewById(R.id.cardNotificationSettings);
        cardHCSettings = findViewById(R.id.cardHCSettings);

        cardTodayActivity = findViewById(R.id.cardTodayActivity);
        tvSteps = findViewById(R.id.tvDashSteps);
        tvStepsPercent = findViewById(R.id.tvDashStepsPercent);
        pbSteps = findViewById(R.id.pbDashSteps);
        tvDistance = findViewById(R.id.tvDashDistance);
        tvActivityCalories = findViewById(R.id.tvDashActivityCalories);
        tvActiveMinutes = findViewById(R.id.tvDashActiveMinutes);
        tvWorkouts = findViewById(R.id.tvDashWorkouts);
        tvHeartRate = findViewById(R.id.tvDashHeartRate);
        tvActivitySource = findViewById(R.id.tvDashActivitySource);
        tvWellnessScore = findViewById(R.id.tvDashWellnessScore);
    }

    private void updateDashboardData() {
        String todayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        // Greeting & Streak
        String name = DataManager.getProfileName(this);
        if (name != null && !name.trim().isEmpty()) {
            tvGreeting.setText("Welcome back, " + name + "!");
        } else {
            tvGreeting.setText("Welcome to Nutrition & Health Tracker!");
        }

        int currentStreak = DataManager.getCurrentStreak(this);
        tvDashStreak.setText("🔥 " + currentStreak + " Days");

        // 1. Weight & BMI
        WeightRecord latestWeight = DataManager.getLatestWeightRecord(this);
        if (latestWeight != null) {
            tvWeight.setText(String.format(Locale.US, "%.1f kg", latestWeight.getWeightKg()));
            double heightCm = DataManager.getProfileHeight(this);
            if (heightCm > 0) {
                double heightM = heightCm / 100.0;
                double bmi = latestWeight.getWeightKg() / (heightM * heightM);
                tvBMI.setText(String.format(Locale.US, "BMI: %.1f", bmi));
            } else {
                tvBMI.setText("BMI: --");
            }
        } else {
            tvWeight.setText("-- kg");
            tvBMI.setText("BMI: --");
        }

        // 2. Water
        int waterIntake = DataManager.getWaterIntake(this, todayKey);
        int waterTarget = DataManager.getUserWaterTarget(this);
        tvWater.setText(waterIntake + " / " + waterTarget + " ml");

        int waterPercent = targetPercent(waterIntake, waterTarget);
        tvWaterSub.setText(waterPercent + "% goal met");

        // 3. Nutrition & Meals
        NutritionRecord nutritionToday = DataManager.getNutritionRecord(this, todayKey);
        int calories = (nutritionToday != null) ? nutritionToday.getCalories() : 0;
        tvCalories.setText(calories + " kcal");

        boolean hasB = nutritionToday != null && !nutritionToday.getBreakfast().isEmpty();
        boolean hasL = nutritionToday != null && !nutritionToday.getLunch().isEmpty();
        boolean hasD = nutritionToday != null && !nutritionToday.getDinner().isEmpty();

        tvMeals.setText("B: " + (hasB ? "✓" : "✗") + " | L: " + (hasL ? "✓" : "✗") + " | D: " + (hasD ? "✓" : "✗"));

        // 4. Exercise
        int exerciseMins = DataManager.getExerciseMinutesForDate(this, todayKey);
        tvExercise.setText(exerciseMins + " mins");

        // 5. Sleep
        SleepRecord latestSleep = DataManager.getLatestSleepRecord(this);
        if (latestSleep != null) {
            tvSleep.setText(String.format(Locale.US, "%.1f hrs", latestSleep.getDurationHours()));
        } else {
            tvSleep.setText("0.0 hrs");
        }

        // 6. Today's Activity & Smart Automatic Engine Summary
        String displayDate = new SimpleDateFormat("dd MMM yyyy", Locale.US).format(new Date());
        SmartAutomaticTrackingEngine.getDailySummary(this, todayKey, displayDate, summary -> {
            if (summary != null) {
                int stepGoal = DataManager.getUserStepGoal(MainActivity.this);
                int steps = summary.getSteps();
                int stepPct = stepGoal > 0 ? Math.min(100, (int) (((double) steps / stepGoal) * 100)) : 0;

                if (tvSteps != null) tvSteps.setText(String.format(Locale.US, "👣 %,d / %,d steps", steps, stepGoal));
                if (tvStepsPercent != null) tvStepsPercent.setText(stepPct + "%");
                if (pbSteps != null) pbSteps.setProgress(stepPct);

                if (tvDistance != null) tvDistance.setText(String.format(Locale.US, "%.1f km", summary.getDistanceKm()));
                if (tvActivityCalories != null) tvActivityCalories.setText(String.format(Locale.US, "%.0f kcal", summary.getActivityCalories()));
                if (tvActiveMinutes != null) tvActiveMinutes.setText(summary.getActiveMinutes() + " min");
                if (tvWorkouts != null) tvWorkouts.setText("🏃 Workouts: " + summary.getWorkoutCount());

                if (tvHeartRate != null) {
                    if (summary.getAverageHeartRate() > 0) {
                        tvHeartRate.setText(String.format(Locale.US, "❤️ HR: %.0f BPM avg", summary.getAverageHeartRate()));
                    } else {
                        tvHeartRate.setText("❤️ HR: Unavailable");
                    }
                }

                if (tvActivitySource != null) {
                    tvActivitySource.setText("Source: " + (summary.getStepsSource() != null ? summary.getStepsSource() : "Health Connect"));
                }

                int wellnessScore = SmartAutomaticTrackingEngine.calculateDailyWellnessScore(MainActivity.this, summary);
                if (tvWellnessScore != null) {
                    tvWellnessScore.setText("🌟 Daily Wellness Score: " + wellnessScore + "/100 (Based on available data)");
                }
            }
        });

        // Overall Daily Progress Calculation (4 weighted items: Water, Meals, Exercise, Sleep)
        int completedTasks = 0;
        if (waterIntake >= waterTarget) completedTasks++;
        if (hasB && hasL && hasD) completedTasks++;
        if (exerciseMins >= 20) completedTasks++;
        if (latestSleep != null && latestSleep.getDurationHours() >= 7.0) completedTasks++;

        int totalProgressPercent = (completedTasks * 25);
        tvProgressPercent.setText(totalProgressPercent + "%");
        pbProgress.setProgress(totalProgressPercent);
    }

    private int targetPercent(int current, int target) {
        if (target <= 0) return 0;
        return (int) (((double) current / target) * 100);
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void setupListeners() {
        cardStreakBadge.setOnClickListener(v -> startActivity(new Intent(this, StreakActivity.class)));
        cardWeight.setOnClickListener(v -> startActivity(new Intent(this, WeightTrackerActivity.class)));
        cardWater.setOnClickListener(v -> startActivity(new Intent(this, WaterTrackerActivity.class)));
        cardNutrition.setOnClickListener(v -> startActivity(new Intent(this, NutritionActivity.class)));
        cardExercise.setOnClickListener(v -> startActivity(new Intent(this, ExerciseTrackerActivity.class)));
        cardSleep.setOnClickListener(v -> startActivity(new Intent(this, SleepTrackerActivity.class)));
        cardGraphs.setOnClickListener(v -> startActivity(new Intent(this, GraphsActivity.class)));
        cardDietHub.setOnClickListener(v -> startActivity(new Intent(this, DietHubActivity.class)));
        cardReports.setOnClickListener(v -> startActivity(new Intent(this, ReportsActivity.class)));
        cardHistory.setOnClickListener(v -> startActivity(new Intent(this, HealthHistoryActivity.class)));
        cardExport.setOnClickListener(v -> startActivity(new Intent(this, ExportDataActivity.class)));
        cardBackup.setOnClickListener(v -> startActivity(new Intent(this, BackupRestoreActivity.class)));
        cardProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        cardTips.setOnClickListener(v -> startActivity(new Intent(this, HealthTipsActivity.class)));
        if (cardAIAssistant != null) {
            cardAIAssistant.setOnClickListener(v -> startActivity(new Intent(this, AIHealthAssistantActivity.class)));
        }
        if (cardFoodScanner != null) {
            cardFoodScanner.setOnClickListener(v -> startActivity(new Intent(this, FoodScanActivity.class)));
        }
        if (cardTodayActivity != null) {
            cardTodayActivity.setOnClickListener(v -> startActivity(new Intent(this, LiveActivityTrackerActivity.class)));
        }
        if (cardSmartRec != null) {
            cardSmartRec.setOnClickListener(v -> startActivity(new Intent(this, SmartRecommendationsActivity.class)));
        }
        if (cardSyncSettings != null) {
            cardSyncSettings.setOnClickListener(v -> startActivity(new Intent(this, SyncSettingsActivity.class)));
        }
        if (cardNotificationSettings != null) {
            cardNotificationSettings.setOnClickListener(v -> startActivity(new Intent(this, NotificationSettingsActivity.class)));
        }
        if (cardHCSettings != null) {
            cardHCSettings.setOnClickListener(v -> startActivity(new Intent(this, HealthConnectSettingsActivity.class)));
        }
    }
}
