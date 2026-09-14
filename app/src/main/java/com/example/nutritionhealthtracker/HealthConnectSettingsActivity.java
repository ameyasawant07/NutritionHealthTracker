package com.example.nutritionhealthtracker;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.health.connect.client.PermissionController;

import com.example.nutritionhealthtracker.utils.DataManager;
import com.example.nutritionhealthtracker.utils.HealthConnectAvailability;
import com.example.nutritionhealthtracker.utils.HealthConnectManager;
import com.example.nutritionhealthtracker.utils.HealthConnectPermissionManager;
import com.example.nutritionhealthtracker.utils.HealthConnectSyncEngine;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Set;

import android.util.Log;

public class HealthConnectSettingsActivity extends AppCompatActivity {

    private static final String TAG = "HealthConnect";

    private TextView tvStatusBadge;
    private TextView tvLastSyncTime;
    private TextView tvStepGoalValue;
    private Button btnConnect;
    private Button btnSyncNow;
    private Button btnManagePermissions;
    private Button btnDiagnostics;
    private Button btnDisconnect;
    private Button btnSetStepGoal;
    private ProgressBar progressBarSync;
    private MaterialCardView cardExplanation;

    private ActivityResultLauncher<Set<String>> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        DataManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_health_connect_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Health Connect Settings");
        }

        tvStatusBadge = findViewById(R.id.tvStatusBadge);
        tvLastSyncTime = findViewById(R.id.tvLastSyncTime);
        tvStepGoalValue = findViewById(R.id.tvStepGoalValue);
        btnConnect = findViewById(R.id.btnConnect);
        btnSyncNow = findViewById(R.id.btnSyncNow);
        btnManagePermissions = findViewById(R.id.btnManagePermissions);
        btnDiagnostics = findViewById(R.id.btnDiagnostics);
        btnDisconnect = findViewById(R.id.btnDisconnect);
        btnSetStepGoal = findViewById(R.id.btnSetStepGoal);
        progressBarSync = findViewById(R.id.progressBarSync);
        cardExplanation = findViewById(R.id.cardExplanation);

        permissionLauncher = registerForActivityResult(
                PermissionController.createRequestPermissionResultContract(),
                grantedPermissions -> {
                    Log.d(TAG, "Permission result received. Granted permissions count: " + (grantedPermissions != null ? grantedPermissions.size() : 0));
                    if (HealthConnectPermissionManager.hasAnyPermission(grantedPermissions)) {
                        DataManager.setHealthConnectConnected(this, true);
                        Toast.makeText(this, "Health Connect permissions granted!", Toast.LENGTH_SHORT).show();
                        performSync();
                    } else {
                        Log.w(TAG, "Health Connect permission request denied by user or empty.");
                        Toast.makeText(this, "Health data permission was not granted.", Toast.LENGTH_LONG).show();
                    }
                    updateUIStatus();
                }
        );

        btnConnect.setOnClickListener(v -> requestHealthPermissions());
        btnSyncNow.setOnClickListener(v -> performSync());
        btnManagePermissions.setOnClickListener(v -> HealthConnectPermissionManager.openHealthConnectSettings(this));
        if (btnDiagnostics != null) {
            btnDiagnostics.setOnClickListener(v -> showDiagnosticsDialog());
        }
        btnDisconnect.setOnClickListener(v -> showDisconnectConfirmation());
        btnSetStepGoal.setOnClickListener(v -> showStepGoalDialog());

        updateUIStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUIStatus();
    }

    private void updateUIStatus() {
        HealthConnectAvailability availability = HealthConnectManager.checkAvailability(this);
        boolean isConnected = DataManager.isHealthConnectConnected(this);
        int stepGoal = DataManager.getUserStepGoal(this);

        tvStepGoalValue.setText(String.format(Locale.US, "%,d steps/day", stepGoal));

        long lastSyncTs = DataManager.getLastHealthConnectSyncTimestamp(this);
        if (lastSyncTs > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US);
            tvLastSyncTime.setText("Last Sync: " + sdf.format(new Date(lastSyncTs)));
        } else {
            tvLastSyncTime.setText("Last Sync: Never");
        }

        if (availability != HealthConnectAvailability.AVAILABLE) {
            tvStatusBadge.setText(availability.getFormattedStatus());
            btnConnect.setVisibility(View.GONE);
            btnSyncNow.setEnabled(false);
            btnDisconnect.setVisibility(View.GONE);
            cardExplanation.setVisibility(View.VISIBLE);
            return;
        }

        HealthConnectManager.checkPermissions(this, new HealthConnectManager.HealthConnectCallback<Set<String>>() {
            @Override
            public void onSuccess(Set<String> grantedPermissions) {
                boolean hasPerms = HealthConnectPermissionManager.hasAnyPermission(grantedPermissions);
                if (isConnected && hasPerms) {
                    tvStatusBadge.setText(HealthConnectAvailability.AVAILABLE.getFormattedStatus());
                    btnConnect.setVisibility(View.GONE);
                    btnDisconnect.setVisibility(View.VISIBLE);
                    btnSyncNow.setEnabled(true);
                    cardExplanation.setVisibility(View.GONE);
                } else if (hasPerms) {
                    tvStatusBadge.setText(HealthConnectAvailability.PERMISSION_REQUIRED.getFormattedStatus());
                    btnConnect.setText("Connect Health Data");
                    btnConnect.setVisibility(View.VISIBLE);
                    btnDisconnect.setVisibility(View.GONE);
                    btnSyncNow.setEnabled(true);
                    cardExplanation.setVisibility(View.VISIBLE);
                } else {
                    tvStatusBadge.setText(HealthConnectAvailability.NOT_CONNECTED.getFormattedStatus());
                    btnConnect.setText("Connect Health Data");
                    btnConnect.setVisibility(View.VISIBLE);
                    btnDisconnect.setVisibility(View.GONE);
                    btnSyncNow.setEnabled(false);
                    cardExplanation.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(Exception e) {
                tvStatusBadge.setText("🔴 Connection Error");
                btnConnect.setVisibility(View.VISIBLE);
                btnSyncNow.setEnabled(false);
            }
        });
    }

    private void requestHealthPermissions() {
        Set<String> requiredPermissions = HealthConnectPermissionManager.getRequiredPermissions();
        try {
            permissionLauncher.launch(requiredPermissions);
        } catch (Exception e) {
            Toast.makeText(this, "Opening Health Connect settings...", Toast.LENGTH_SHORT).show();
            HealthConnectPermissionManager.openHealthConnectSettings(this);
        }
    }

    private void performSync() {
        progressBarSync.setVisibility(View.VISIBLE);
        btnSyncNow.setEnabled(false);

        HealthConnectSyncEngine.performSync(this, (success, message) -> {
            progressBarSync.setVisibility(View.GONE);
            btnSyncNow.setEnabled(true);
            Toast.makeText(this, message, success ? Toast.LENGTH_SHORT : Toast.LENGTH_LONG).show();
            updateUIStatus();
        });
    }

    private void showDisconnectConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Disconnect Health Connect?")
                .setMessage("CEP will stop automatically importing health data. Existing imported records will remain safely saved in your account.")
                .setPositiveButton("Disconnect", (dialog, which) -> {
                    DataManager.setHealthConnectConnected(this, false);
                    Toast.makeText(this, "Disconnected from Health Connect.", Toast.LENGTH_SHORT).show();
                    updateUIStatus();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showStepGoalDialog() {
        String[] options = {"5,000 steps", "7,500 steps", "10,000 steps (Default)", "12,500 steps", "15,000 steps", "Custom Goal..."};
        new AlertDialog.Builder(this)
                .setTitle("Set Daily Step Goal")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: DataManager.setUserStepGoal(this, 5000); updateUIStatus(); break;
                        case 1: DataManager.setUserStepGoal(this, 7500); updateUIStatus(); break;
                        case 2: DataManager.setUserStepGoal(this, 10000); updateUIStatus(); break;
                        case 3: DataManager.setUserStepGoal(this, 12500); updateUIStatus(); break;
                        case 4: DataManager.setUserStepGoal(this, 15000); updateUIStatus(); break;
                        case 5: showCustomStepGoalInput(); break;
                    }
                })
                .show();
    }

    private void showCustomStepGoalInput() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("e.g. 8000");

        new AlertDialog.Builder(this)
                .setTitle("Custom Step Goal")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String str = input.getText().toString().trim();
                    if (!str.isEmpty()) {
                        try {
                            int goal = Integer.parseInt(str);
                            if (goal > 0) {
                                DataManager.setUserStepGoal(this, goal);
                                updateUIStatus();
                            }
                        } catch (NumberFormatException e) {
                            Toast.makeText(this, "Invalid step number", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDiagnosticsDialog() {
        HealthConnectAvailability availability = HealthConnectManager.checkAvailability(this);
        Set<String> requiredPermissions = HealthConnectPermissionManager.getRequiredPermissions();

        Log.d(TAG, "Running Diagnostics. Health Connect Availability: " + availability.getDisplayStatus());
        Log.d(TAG, "Package Name: " + getPackageName() + ", Target SDK: 36");
        Log.d(TAG, "Requested Permissions Count: " + requiredPermissions.size());

        HealthConnectManager.checkPermissions(this, new HealthConnectManager.HealthConnectCallback<Set<String>>() {
            @Override
            public void onSuccess(Set<String> grantedPermissions) {
                Set<String> granted = grantedPermissions != null ? grantedPermissions : new java.util.HashSet<>();
                Set<String> missing = new java.util.HashSet<>(requiredPermissions);
                missing.removeAll(granted);

                Log.d(TAG, "Permissions Granted Count: " + granted.size());
                Log.d(TAG, "Permissions Missing Count: " + missing.size());
                for (String p : granted) {
                    Log.d(TAG, "Granted Permission: " + p);
                }
                for (String p : missing) {
                    Log.w(TAG, "Missing Permission: " + p);
                }

                StringBuilder sb = new StringBuilder();
                sb.append("📋 **HEALTH CONNECT DIAGNOSTICS**\n\n");
                sb.append("• **Package Name**: ").append(getPackageName()).append("\n");
                sb.append("• **App Version**: 1.0 (VersionCode: 1)\n");
                sb.append("• **Target SDK**: 36 (Android 14+)\n");
                sb.append("• **Min SDK**: 26 (Android 8.0+)\n");
                sb.append("• **HC SDK Version**: androidx.health.connect:connect-client:1.1.0-alpha10\n");
                sb.append("• **HC Availability**: ").append(availability.getFormattedStatus()).append("\n");
                sb.append("• **HC Client Available**: ").append(availability == HealthConnectAvailability.AVAILABLE ? "YES ✅" : "NO ❌").append("\n\n");

                sb.append("🔒 **PERMISSIONS SUMMARY**:\n");
                sb.append("• **Total Requested**: ").append(requiredPermissions.size()).append(" permissions\n");
                sb.append("• **Granted**: ").append(granted.size()).append(" / ").append(requiredPermissions.size()).append("\n");
                sb.append("• **Missing**: ").append(missing.size()).append(" permissions\n\n");

                if (!missing.isEmpty()) {
                    sb.append("⚠️ **Missing Permissions**:\n");
                    for (String m : missing) {
                        String shortName = m.substring(m.lastIndexOf('.') + 1);
                        sb.append("  • ").append(shortName).append("\n");
                    }
                } else {
                    sb.append("✅ All required Health Connect permissions are GRANTED!\n");
                }

                new AlertDialog.Builder(HealthConnectSettingsActivity.this)
                        .setTitle("Health Connect Diagnostics")
                        .setMessage(sb.toString())
                        .setPositiveButton("Request Permissions", (dialog, which) -> requestHealthPermissions())
                        .setNeutralButton("System Settings", (dialog, which) -> HealthConnectPermissionManager.openHealthConnectSettings(HealthConnectSettingsActivity.this))
                        .setNegativeButton("Close", null)
                        .show();
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Diagnostics error checking permissions: " + e.getMessage(), e);
                new AlertDialog.Builder(HealthConnectSettingsActivity.this)
                        .setTitle("Health Connect Diagnostics")
                        .setMessage("❌ Unable to query Health Connect Client.\n\nError: " + e.getMessage())
                        .setPositiveButton("Close", null)
                        .show();
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
