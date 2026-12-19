package com.oppus.charge.xposed;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import com.oppus.charge.BatterySnapshot;
import com.oppus.charge.LiquidChargeView;

import java.lang.ref.WeakReference;

import de.robv.android.xposed.XposedBridge;

/** Owns the liquid animation window inside the SystemUI process. */
final class SystemUiChargeController {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static WeakReference<Context> contextRef = new WeakReference<>(null);
    private static WindowManager windowManager;
    private static LiquidChargeView chargeView;
    private static Runnable removeRunnable;
    private static ToneGenerator tone;
    private static boolean receivedInitialBattery;
    private static boolean lastConnected;
    private static long lastShownAt = -10000L;
    private static String hookStatus = "SystemUI hook starting";

    private SystemUiChargeController() { }

    static void setHookStatus(String status) {
        hookStatus = status;
        Context context = getRememberedContext();
        if (context != null) {
            try {
                Bundle b = new Bundle();
                b.putString("status", status);
                context.getContentResolver().call("com.oppus.charge.settings", "set_status", null, b);
            } catch (Throwable ignored) { }
        }
    }

    static void rememberContext(Context context) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        contextRef = new WeakReference<>(app != null ? app : context);
        if (hookStatus != null && !hookStatus.isEmpty()) {
            try {
                Bundle b = new Bundle();
                b.putString("status", hookStatus);
                (app != null ? app : context).getContentResolver().call("com.oppus.charge.settings", "set_status", null, b);
            } catch (Throwable ignored) { }
        }
    }

    static Context getRememberedContext() { return contextRef.get(); }

    static void onBatteryIntent(Context context, Intent intent) {
        if (intent == null) return;
        if (context != null) rememberContext(context);
        String action = intent.getAction();
        Context c = context != null ? context : getRememberedContext();
        if (c == null) return;

        if (Intent.ACTION_POWER_CONNECTED.equals(action)) {
            receivedInitialBattery = true;
            lastConnected = true;
            showFromCurrentBattery(c, "ACTION_POWER_CONNECTED");
            return;
        }
        if (Intent.ACTION_POWER_DISCONNECTED.equals(action)) {
            receivedInitialBattery = true;
            lastConnected = false;
            remove("ACTION_POWER_DISCONNECTED");
            return;
        }
        if (Intent.ACTION_BATTERY_CHANGED.equals(action)) {
            BatterySnapshot snapshot = BatterySnapshot.from(intent);
            boolean connected = snapshot.isConnectedToPower();
            if (!receivedInitialBattery) {
                // The initial sticky broadcast establishes state but must not replay a connection animation.
                receivedInitialBattery = true;
                lastConnected = connected;
            } else if (connected && !lastConnected) {
                lastConnected = true;
                show(c, snapshot, "battery-connected-edge");
            } else if (!connected && lastConnected) {
                lastConnected = false;
                remove("battery-disconnected-edge");
            }
            updateSnapshot(snapshot);
        }
    }

    static void refreshBatterySnapshot(Context context) {
        if (context == null) return;
        rememberContext(context);
        try {
            Intent sticky = context.registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (sticky != null && chargeView != null) updateSnapshot(BatterySnapshot.from(sticky));
        } catch (Throwable t) {
            log("Could not refresh battery snapshot: " + t.getClass().getSimpleName());
        }
    }

    static void onNativeAnimation(Context context) {
        if (context == null) context = getRememberedContext();
        if (context == null) return;
        rememberContext(context);
        showFromCurrentBattery(context, "native-charging-animation-callback");
    }

    static void showFromCurrentBattery(Context context, String reason) {
        if (context == null) context = getRememberedContext();
        if (context == null) return;
        try {
            Intent sticky = context.registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (sticky != null) show(context, BatterySnapshot.from(sticky), reason);
        } catch (Throwable t) {
            log("Could not get battery snapshot: " + t.getClass().getSimpleName());
        }
    }

    private static void show(Context context, BatterySnapshot snapshot, String reason) {
        RemoteConfig config = RemoteConfig.read(context);
        if (!config.enabled || snapshot == null || !snapshot.isConnectedToPower()) return;
        rememberContext(context);

        long now = android.os.SystemClock.elapsedRealtime();
        if (now - lastShownAt < 1700L) {
            updateSnapshot(snapshot);
            return;
        }
        lastShownAt = now;
        final Context appContext = context.getApplicationContext() != null ? context.getApplicationContext() : context;
        final BatterySnapshot state = snapshot;
        MAIN.post(() -> showOnMain(appContext, state, config, reason));
    }

    private static void showOnMain(Context context, BatterySnapshot snapshot, RemoteConfig config, String reason) {
        try {
            KeyguardManager keyguard = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
            boolean locked = keyguard != null && keyguard.isKeyguardLocked();
            if (locked && !config.lockscreen) {
                log("Skipped charging window: lock-screen display is disabled.");
                return;
            }
            PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            boolean screenOff = power != null && !power.isInteractive();
            if (screenOff && !config.wakeScreen) {
                log("Skipped charging window: screen-wake option is disabled.");
                return;
            }

            removeNow();
            windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
            if (windowManager == null) return;

            chargeView = new LiquidChargeView(context);
            chargeView.setBatterySnapshot(snapshot);
            chargeView.setVisualTuning(config.glow, config.speed);
            chargeView.setAlpha(0f);
            chargeView.setClickable(true);
            chargeView.setOnClickListener(v -> remove("user-dismissed"));

            int commonFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED;
            if (screenOff) commonFlags |= WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON;

            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    locked ? WindowManager.LayoutParams.TYPE_KEYGUARD_DIALOG
                            : WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    commonFlags,
                    PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.TOP | Gravity.START;
            params.setTitle("Oppus Charge · SystemUI charging surface");
            params.dimAmount = 0f;
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }

            try {
                windowManager.addView(chargeView, params);
            } catch (Throwable firstFailure) {
                // Fallback is still inside the SystemUI process; it does not request app overlay permission.
                params.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
                windowManager.addView(chargeView, params);
            }

            chargeView.animate().alpha(1f).setDuration(420L).start();
            if (removeRunnable != null) MAIN.removeCallbacks(removeRunnable);
            removeRunnable = () -> removeNow();
            MAIN.postDelayed(removeRunnable, config.duration);
            if (config.sound) playTone(context);
            log("Displayed liquid charging surface · locked=" + locked + " · trigger=" + reason);
        } catch (Throwable t) {
            chargeView = null;
            windowManager = null;
            log("Could not attach charging surface: " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    private static void updateSnapshot(BatterySnapshot snapshot) {
        MAIN.post(() -> {
            if (chargeView != null) chargeView.setBatterySnapshot(snapshot);
        });
    }

    static void remove(String reason) {
        MAIN.post(() -> {
            removeNow();
            log("Removed charging surface · " + reason);
        });
    }

    private static void removeNow() {
        if (removeRunnable != null) {
            MAIN.removeCallbacks(removeRunnable);
            removeRunnable = null;
        }
        if (chargeView != null && windowManager != null) {
            try { windowManager.removeViewImmediate(chargeView); }
            catch (Throwable ignored) { }
        }
        chargeView = null;
    }

    private static void playTone(Context context) {
        try {
            if (tone == null) tone = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 22);
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 160);
        } catch (Throwable ignored) { }
    }

    private static void log(String message) {
        String line = "[OppusCharge/LSPosed] " + message;
        try { XposedBridge.log(line); } catch (Throwable ignored) { }
        Context c = getRememberedContext();
        if (c != null) {
            try {
                Bundle b = new Bundle();
                b.putString("line", line);
                c.getContentResolver().call("com.oppus.charge.settings", "append_log", null, b);
            } catch (Throwable ignored) { }
        }
    }
}
