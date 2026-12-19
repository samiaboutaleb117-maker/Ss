package com.oppus.charge;

import android.content.Intent;
import android.os.BatteryManager;

public final class BatterySnapshot {
    public final int percent;
    public final int plugged;
    public final int status;
    public final int temperatureTenthsC;
    public final int voltageMillivolts;

    public BatterySnapshot(int percent, int plugged, int status, int temperatureTenthsC, int voltageMillivolts) {
        this.percent = Math.max(0, Math.min(100, percent));
        this.plugged = plugged;
        this.status = status;
        this.temperatureTenthsC = temperatureTenthsC;
        this.voltageMillivolts = voltageMillivolts;
    }

    public static BatterySnapshot from(Intent intent) {
        if (intent == null) return new BatterySnapshot(0, 0, BatteryManager.BATTERY_STATUS_UNKNOWN, 0, 0);
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int percent = scale > 0 ? Math.round(level * 100f / scale) : 0;
        int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN);
        int temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
        int voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
        return new BatterySnapshot(percent, plugged, status, temp, voltage);
    }

    public boolean isConnectedToPower() {
        return plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING;
    }

    public boolean isFull() {
        return status == BatteryManager.BATTERY_STATUS_FULL;
    }

    public String powerLabel() {
        if (isFull()) return "BATTERY FULL";
        if (plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS) return "WIRELESS POWER";
        if (plugged == BatteryManager.BATTERY_PLUGGED_USB) return "USB POWER";
        if (plugged == BatteryManager.BATTERY_PLUGGED_AC) return "AC POWER";
        if (plugged != 0) return "POWER CONNECTED";
        return "CHARGING";
    }
}
