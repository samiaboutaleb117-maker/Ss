package com.oppus.charge;

import android.content.Context;
import android.content.SharedPreferences;

final class ChargePreferences {
    static final String FILE = "oppus_charge_preferences";
    private static final String KEY_SOUND = "sound_enabled";
    private static final String KEY_GLOW = "glow_level";
    private static final String KEY_SPEED = "motion_speed";
    private static final String KEY_HOOK_ENABLED = "systemui_hook_enabled";
    private static final String KEY_LOCKSCREEN = "show_on_lockscreen";
    private static final String KEY_WAKE_SCREEN = "wake_screen_on_charge";
    private static final String KEY_REPLACE_NATIVE = "replace_native_animation";
    private static final String KEY_DURATION = "animation_duration";
    private static final String KEY_HOOK_STATUS = "hook_status";
    private static final String KEY_HOOK_LOG = "hook_log";

    private ChargePreferences() { }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static boolean isSoundEnabled(Context context) { return prefs(context).getBoolean(KEY_SOUND, false); }
    static void setSoundEnabled(Context context, boolean enabled) { prefs(context).edit().putBoolean(KEY_SOUND, enabled).apply(); }

    static int getGlow(Context context) { return prefs(context).getInt(KEY_GLOW, 72); }
    static void setGlow(Context context, int value) { prefs(context).edit().putInt(KEY_GLOW, Math.max(0, Math.min(100, value))).apply(); }

    static int getSpeed(Context context) { return prefs(context).getInt(KEY_SPEED, 55); }
    static void setSpeed(Context context, int value) { prefs(context).edit().putInt(KEY_SPEED, Math.max(20, Math.min(100, value))).apply(); }

    static boolean isSystemUiHookEnabled(Context context) { return prefs(context).getBoolean(KEY_HOOK_ENABLED, true); }
    static void setSystemUiHookEnabled(Context context, boolean enabled) { prefs(context).edit().putBoolean(KEY_HOOK_ENABLED, enabled).apply(); }

    static boolean isShowOnLockscreen(Context context) { return prefs(context).getBoolean(KEY_LOCKSCREEN, true); }
    static void setShowOnLockscreen(Context context, boolean enabled) { prefs(context).edit().putBoolean(KEY_LOCKSCREEN, enabled).apply(); }

    static boolean isWakeScreenOnCharge(Context context) { return prefs(context).getBoolean(KEY_WAKE_SCREEN, true); }
    static void setWakeScreenOnCharge(Context context, boolean enabled) { prefs(context).edit().putBoolean(KEY_WAKE_SCREEN, enabled).apply(); }

    static boolean isReplaceNativeEnabled(Context context) { return prefs(context).getBoolean(KEY_REPLACE_NATIVE, false); }
    static void setReplaceNativeEnabled(Context context, boolean enabled) { prefs(context).edit().putBoolean(KEY_REPLACE_NATIVE, enabled).apply(); }

    static int getDuration(Context context) { return prefs(context).getInt(KEY_DURATION, 5600); }
    static void setDuration(Context context, int value) { prefs(context).edit().putInt(KEY_DURATION, Math.max(2500, Math.min(12000, value))).apply(); }

    static String getHookStatus(Context context) { return prefs(context).getString(KEY_HOOK_STATUS, "Waiting for SystemUI hook"); }
    static void setHookStatus(Context context, String value) { prefs(context).edit().putString(KEY_HOOK_STATUS, value).apply(); }

    static String getHookLog(Context context) { return prefs(context).getString(KEY_HOOK_LOG, "No hook events recorded yet."); }
    static synchronized void appendHookLog(Context context, String line) {
        SharedPreferences p = prefs(context);
        String old = p.getString(KEY_HOOK_LOG, "");
        String next = (old == null ? "" : old) + line + "\n";
        if (next.length() > 9000) next = next.substring(next.length() - 9000);
        p.edit().putString(KEY_HOOK_LOG, next).apply();
    }
}
