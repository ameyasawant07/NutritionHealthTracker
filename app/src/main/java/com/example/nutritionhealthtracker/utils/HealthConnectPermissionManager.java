package com.example.nutritionhealthtracker.utils;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;

import androidx.health.connect.client.permission.HealthPermission;
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord;
import androidx.health.connect.client.records.DistanceRecord;
import androidx.health.connect.client.records.ExerciseSessionRecord;
import androidx.health.connect.client.records.HeartRateRecord;
import androidx.health.connect.client.records.HeightRecord;
import androidx.health.connect.client.records.HydrationRecord;
import androidx.health.connect.client.records.NutritionRecord;
import androidx.health.connect.client.records.RestingHeartRateRecord;
import androidx.health.connect.client.records.SleepSessionRecord;
import androidx.health.connect.client.records.SpeedRecord;
import androidx.health.connect.client.records.StepsRecord;
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord;
import androidx.health.connect.client.records.WeightRecord;

import java.util.HashSet;
import java.util.Set;

public class HealthConnectPermissionManager {

    // Health Connect settings action string for Android 14+
    private static final String ACTION_HEALTH_CONNECT_SETTINGS = "androidx.health.ACTION_HEALTH_CONNECT_SETTINGS";

    public static Set<String> getRequiredPermissions() {
        Set<String> permissions = new HashSet<>();
        // Use JvmClassMappingKt to convert Java Class to Kotlin KClass as required by HC SDK
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(StepsRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(DistanceRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(ActiveCaloriesBurnedRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(TotalCaloriesBurnedRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(ExerciseSessionRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(SpeedRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(WeightRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(HeightRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(HeartRateRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(RestingHeartRateRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(SleepSessionRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(NutritionRecord.class)));
        permissions.add(HealthPermission.getReadPermission(
                kotlin.jvm.JvmClassMappingKt.getKotlinClass(HydrationRecord.class)));
        return permissions;
    }

    public static boolean hasAllPermissions(Set<String> grantedPermissions) {
        if (grantedPermissions == null) return false;
        Set<String> required = getRequiredPermissions();
        return grantedPermissions.containsAll(required);
    }

    public static boolean hasAnyPermission(Set<String> grantedPermissions) {
        if (grantedPermissions == null || grantedPermissions.isEmpty()) return false;
        Set<String> required = getRequiredPermissions();
        for (String perm : required) {
            if (grantedPermissions.contains(perm)) return true;
        }
        return false;
    }

    public static boolean isPermissionGranted(Set<String> grantedPermissions, String permission) {
        return grantedPermissions != null && grantedPermissions.contains(permission);
    }

    public static void openHealthConnectSettings(Context context) {
        if (context == null) return;
        try {
            // Try Health Connect app settings first
            Intent intent = new Intent(ACTION_HEALTH_CONNECT_SETTINGS);
            context.startActivity(intent);
        } catch (Exception e) {
            try {
                // Fallback to app details settings
                Intent fallbackIntent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                fallbackIntent.setData(Uri.fromParts("package", context.getPackageName(), null));
                context.startActivity(fallbackIntent);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
}
