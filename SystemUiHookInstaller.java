package com.oppus.charge.xposed;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import dalvik.system.DexFile;
import android.app.AndroidAppHelper;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Finds charging-related SystemUI classes from the installed SystemUI APK at runtime.
 * Exact OEM implementation names vary by One UI release, so discovery is performed on-device.
 */
final class SystemUiHookInstaller {
    private static final String TAG = "[OppusCharge/LSPosed] ";
    private static final int MAX_CANDIDATE_CLASSES = 220;
    private static final int MAX_HOOKS = 90;
    private static final Set<String> HOOKED_METHODS = Collections.synchronizedSet(new LinkedHashSet<>());

    private static final String[] FALLBACK_CLASSES = new String[] {
            "com.android.systemui.power.PowerUI",
            "com.android.systemui.power.PowerUI$Receiver",
            "com.android.systemui.power.SecPowerUI",
            "com.android.systemui.power.SecPowerUI$Receiver",
            "com.android.systemui.charging.ChargingAnimationController",
            "com.android.systemui.charging.WirelessChargingAnimation",
            // Confirmed upstream Android 16 entry points for wired and wireless charging UI.
            "com.android.systemui.statusbar.phone.CentralSurfacesImpl",
            "com.android.systemui.statusbar.phone.CentralSurfacesCommandQueueCallbacks",
            "com.android.systemui.statusbar.CommandQueue",
            "com.android.systemui.statusbar.KeyguardIndicationController",
            "com.android.systemui.statusbar.phone.KeyguardIndicationController"
    };

    private SystemUiHookInstaller() { }

    private static volatile boolean installScheduled;

    static synchronized void install(XC_LoadPackage.LoadPackageParam lpparam) {
        if (installScheduled) return;
        installScheduled = true;
        // DEX enumeration is intentionally off the SystemUI main thread.
        Thread worker = new Thread(() -> installNow(lpparam), "OppusCharge-HookDiscovery");
        worker.setPriority(Thread.NORM_PRIORITY - 1);
        worker.setDaemon(true);
        worker.start();
    }

    private static void installNow(XC_LoadPackage.LoadPackageParam lpparam) {
        Context context = AndroidAppHelper.currentApplication();
        if (context != null) SystemUiChargeController.rememberContext(context);

        log(context, "SystemUI process loaded: " + lpparam.processName + "; package=" + lpparam.packageName);
        Set<String> candidates = new LinkedHashSet<>();
        Collections.addAll(candidates, FALLBACK_CLASSES);
        candidates.addAll(discoverCandidateClasses(lpparam.appInfo));

        int hooked = 0;
        int classCount = 0;
        for (String className : candidates) {
            if (classCount++ >= MAX_CANDIDATE_CLASSES || hooked >= MAX_HOOKS) break;
            try {
                Class<?> clazz = Class.forName(className, false, lpparam.classLoader);
                hooked += hookRelevantMethods(clazz);
            } catch (Throwable ignored) {
                // Candidate class is absent or unavailable on this One UI build.
            }
        }

        String status = "SystemUI loaded · " + hooked + " hooks · " + candidates.size() + " classes scanned";
        SystemUiChargeController.setHookStatus(status);
        log(context, status);
        if (hooked == 0) {
            log(context, "No supported charging methods matched. Runtime diagnostics were recorded; no SystemUI UI code was changed.");
        }
    }

    private static Set<String> discoverCandidateClasses(ApplicationInfo info) {
        Set<String> priorityNames = new LinkedHashSet<>();
        Set<String> otherNames = new LinkedHashSet<>();
        if (info == null) return priorityNames;
        List<String> paths = new ArrayList<>();
        if (info.sourceDir != null) paths.add(info.sourceDir);
        if (info.splitSourceDirs != null) Collections.addAll(paths, info.splitSourceDirs);

        for (String path : paths) {
            DexFile dex = null;
            try {
                dex = new DexFile(path);
                Enumeration<String> entries = dex.entries();
                while (entries.hasMoreElements() && priorityNames.size() + otherNames.size() < MAX_CANDIDATE_CLASSES) {
                    String name = entries.nextElement();
                    // Normalize both dotted class names and descriptor-style names.
                    if (name.startsWith("L") && name.endsWith(";")) name = name.substring(1, name.length() - 1);
                    if (name.indexOf('/') >= 0) name = name.replace('/', '.');
                    String lower = name.toLowerCase(Locale.ROOT);
                    boolean systemUiClass = lower.startsWith("com.android.systemui.")
                            || lower.startsWith("com.samsung.android.systemui.");
                    if (!systemUiClass) continue;
                    boolean priority = lower.contains("powerui")
                            || lower.contains("charging")
                            || lower.contains("chargeanimation")
                            || lower.contains("centralsurfaces")
                            || lower.contains("batterycontroller")
                            || lower.contains("batterywarning");
                    boolean relevant = priority || lower.contains("power") || lower.contains("battery") || lower.contains("charge");
                    if (priority) priorityNames.add(name);
                    else if (relevant) otherNames.add(name);
                }
            } catch (Throwable t) {
                log(null, "DEX class discovery unavailable for " + path + ": " + t.getClass().getSimpleName());
            } finally {
                if (dex != null) {
                    try { dex.close(); } catch (Throwable ignored) { }
                }
            }
        }
        priorityNames.addAll(otherNames);
        return priorityNames;
    }

    private static int hookRelevantMethods(Class<?> clazz) {
        int count = 0;
        Method[] methods;
        try { methods = clazz.getDeclaredMethods(); }
        catch (Throwable ignored) { return 0; }

        for (Method method : methods) {
            if (!isRelevantMethod(method)) continue;
            String signature = method.toGenericString();
            if (!HOOKED_METHODS.add(signature)) continue;
            try {
                XposedBridge.hookMethod(method, new ChargingMethodHook(method));
                count++;
                log(null, "Hooked candidate: " + signature);
            } catch (Throwable t) {
                log(null, "Could not hook " + signature + " · " + t.getClass().getSimpleName());
            }
        }
        return count;
    }

    private static boolean isRelevantMethod(Method method) {
        String name = method.getName().toLowerCase(Locale.ROOT);
        if ("onreceive".equals(name)) {
            for (Class<?> p : method.getParameterTypes()) {
                if (Intent.class.isAssignableFrom(p)) return true;
            }
            return false;
        }
        switch (name) {
            case "onbatterychanged":
            case "handlebatterychanged":
            case "handlepowerconnected":
            case "onpluggedin":
            case "showcharginganimation":
            case "showwirelesscharginganimation":
            case "startcharginganimation":
            case "showcharging":
            case "createcharginganimation":
            case "updatebatterystate":
                return method.getParameterTypes().length <= 5;
            default:
                return false;
        }
    }

    private static void log(Context context, String message) {
        String line = TAG + message;
        try { XposedBridge.log(line); } catch (Throwable ignored) { }
        try {
            Context c = context != null ? context : AndroidAppHelper.currentApplication();
            if (c != null) {
                Bundle b = new Bundle();
                b.putString("line", line);
                c.getContentResolver().call("com.oppus.charge.settings", "append_log", null, b);
            }
        } catch (Throwable ignored) { }
    }

    private static final class ChargingMethodHook extends XC_MethodHook {
        private final Method method;
        private final String methodName;

        ChargingMethodHook(Method method) {
            this.method = method;
            this.methodName = method.getName().toLowerCase(Locale.ROOT);
        }

        @Override
        protected void beforeHookedMethod(MethodHookParam param) {
            if (!isReplaceableAnimationMethod()) return;
            Context context = findContext(param.args);
            if (context == null) return;
            RemoteConfig config = RemoteConfig.read(context);
            if (!config.enabled) return;
            if (config.replaceNative && method.getReturnType() == Void.TYPE) {
                SystemUiChargeController.showFromCurrentBattery(context, "native-animation-hook");
                // Only exact charging-animation methods are suppressible, and this is opt-in.
                param.setResult(null);
            }
        }

        @Override
        protected void afterHookedMethod(MethodHookParam param) {
            Context context = findContext(param.args);
            if (context != null) SystemUiChargeController.rememberContext(context);

            if ("onreceive".equals(methodName)) {
                for (Object arg : param.args) {
                    if (arg instanceof Intent) {
                        SystemUiChargeController.onBatteryIntent(context, (Intent) arg);
                        return;
                    }
                }
                return;
            }

            if (isAnimationMethod()) {
                if (context != null) SystemUiChargeController.onNativeAnimation(context);
                return;
            }

            if (isBatteryMethod() && context != null) {
                if ("handlepowerconnected".equals(methodName) || "onpluggedin".equals(methodName)) {
                    SystemUiChargeController.showFromCurrentBattery(context, "power-method:" + method.getName());
                } else {
                    SystemUiChargeController.refreshBatterySnapshot(context);
                }
            }
        }

        private boolean isAnimationMethod() {
            return "showcharginganimation".equals(methodName)
                    || "showwirelesscharginganimation".equals(methodName)
                    || "startcharginganimation".equals(methodName)
                    || "showcharging".equals(methodName)
                    || "createcharginganimation".equals(methodName);
        }

        private boolean isReplaceableAnimationMethod() {
            return "showcharginganimation".equals(methodName)
                    || "startcharginganimation".equals(methodName);
        }

        private boolean isBatteryMethod() {
            return "onbatterychanged".equals(methodName)
                    || "handlebatterychanged".equals(methodName)
                    || "handlepowerconnected".equals(methodName)
                    || "onpluggedin".equals(methodName)
                    || "updatebatterystate".equals(methodName);
        }

        private Context findContext(Object[] args) {
            if (args != null) {
                for (Object arg : args) if (arg instanceof Context) return (Context) arg;
            }
            Context remembered = SystemUiChargeController.getRememberedContext();
            if (remembered != null) return remembered;
            Context application = AndroidAppHelper.currentApplication();
            if (application != null) {
                SystemUiChargeController.rememberContext(application);
                return application;
            }
            return null;
        }
    }
}
