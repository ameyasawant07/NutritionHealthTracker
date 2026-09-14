package com.example.nutritionhealthtracker.utils;

public enum HealthConnectAvailability {
    AVAILABLE("Connected", "🟢"),
    PERMISSION_REQUIRED("Permission Required", "🟡"),
    REQUIRES_UPDATE("Update Required", "🟠"),
    UNAVAILABLE("Not Available", "🔴"),
    NOT_CONNECTED("Not Connected", "⚪");

    private final String displayStatus;
    private final String indicator;

    HealthConnectAvailability(String displayStatus, String indicator) {
        this.displayStatus = displayStatus;
        this.indicator = indicator;
    }

    public String getDisplayStatus() {
        return displayStatus;
    }

    public String getIndicator() {
        return indicator;
    }

    public String getFormattedStatus() {
        return indicator + " " + displayStatus;
    }
}
