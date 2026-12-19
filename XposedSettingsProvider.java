package com.oppus.charge;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;

/** Exposes only non-sensitive Oppus Charge display preferences to the SystemUI hook process. */
public final class XposedSettingsProvider extends ContentProvider {
    public static final String AUTHORITY = "com.oppus.charge.settings";
    public static final Uri URI = Uri.parse("content://" + AUTHORITY);

    @Override public boolean onCreate() { return true; }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        Bundle out = new Bundle();
        if (getContext() == null) return out;
        // Only the module itself and Android's SystemUI process need this small bridge.
        // Keep arbitrary third-party apps from writing fake hook diagnostics into the UI.
        int callerUid = Binder.getCallingUid();
        if (callerUid != Process.myUid() && callerUid != Process.SYSTEM_UID) {
            out.putString("error", "caller_not_allowed");
            return out;
        }
        switch (method == null ? "" : method) {
            case "get_config":
                out.putBoolean("enabled", ChargePreferences.isSystemUiHookEnabled(getContext()));
                out.putBoolean("lockscreen", ChargePreferences.isShowOnLockscreen(getContext()));
                out.putBoolean("wake_screen", ChargePreferences.isWakeScreenOnCharge(getContext()));
                out.putBoolean("replace_native", ChargePreferences.isReplaceNativeEnabled(getContext()));
                out.putBoolean("sound", ChargePreferences.isSoundEnabled(getContext()));
                out.putInt("glow", ChargePreferences.getGlow(getContext()));
                out.putInt("speed", ChargePreferences.getSpeed(getContext()));
                out.putInt("duration", ChargePreferences.getDuration(getContext()));
                break;
            case "set_status":
                String status = extras == null ? "" : extras.getString("status", "");
                ChargePreferences.setHookStatus(getContext(), status);
                break;
            case "append_log":
                String line = extras == null ? "" : extras.getString("line", "");
                if (!line.isEmpty()) ChargePreferences.appendHookLog(getContext(), line);
                break;
            case "clear_log":
                getContext().getSharedPreferences(ChargePreferences.FILE, 0).edit()
                        .putString("hook_log", "").apply();
                break;
            default:
                out.putString("error", "unknown method");
        }
        return out;
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) { return null; }
    @Override public String getType(Uri uri) { return "vnd.android.cursor.item/vnd.oppus.charge.settings"; }
    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { throw new UnsupportedOperationException(); }
}
