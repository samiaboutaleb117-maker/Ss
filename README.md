# Oppus Charge — LSPosed Edition

**Version:** 1.1.0-lsposed  
**Application ID:** `com.oppus.charge`  
**LSPosed target scope:** `com.android.systemui` only  
**Build:** Android Gradle Plugin 8.7.3 · Gradle 8.9 · Java 17  
**Compile / target SDK:** 35  
**Minimum Android:** 8.0 (API 26)

Oppus Charge is now packaged as a legacy Xposed-compatible LSPosed module. It keeps the standalone preview/settings app and adds a SystemUI hook entry point. The hook scans the installed SystemUI DEX at runtime for charging, power, and battery classes, then hooks only a conservative list of candidate receiver and charging methods.

## What is implemented

- LSPosed/Xposed module metadata in `AndroidManifest.xml`.
- Legacy entry point in `assets/xposed_init` implementing `IXposedHookLoadPackage`.
- Scope guard: the hook code exits unless the loaded package is `com.android.systemui`.
- Runtime DEX discovery against the SystemUI APK and split APKs.
- Candidate discovery for PowerUI, charging animation, battery controller, and battery warning class names.
- Receiver hooks for methods named `onReceive(Context, Intent)` in relevant classes.
- Candidate method hooks for `onBatteryChanged`, `handleBatteryChanged`, `handlePowerConnected`, `onPluggedIn`, `showChargingAnimation`, `showWirelessChargingAnimation`, `startChargingAnimation`, `showCharging`, `createChargingAnimation`, and `updateBatteryState`.
- Explicit Android 16 AOSP anchor classes: `CentralSurfacesImpl`, `CentralSurfacesCommandQueueCallbacks`, and `CommandQueue`. AOSP's `CentralSurfacesImpl` declares `showWirelessChargingAnimation(int)` and `showChargingAnimation(int, int, long)`; Samsung may rename or restructure these classes, so the installed SystemUI scan and runtime log remain authoritative for this device.
- Real battery percentage and plug-state updates from Android's battery broadcast.
- SystemUI-process charging window using a privileged keyguard window type where the OS permits it, with a fallback window type.
- Lock-screen display toggle, optional screen wake on charger connect, glow/speed tuning, optional tone, display duration, and diagnostic log.
- A settings provider that shares only the module's non-sensitive display preferences and hook diagnostics with SystemUI; provider calls are restricted to the app UID and Android's SystemUI UID.
- A full-screen visual preview that works without LSPosed.

## Important honesty about Samsung hooks

Samsung's SystemUI implementation is proprietary and changes between One UI releases. There is no universal public Samsung method name that can be guaranteed across every build. This module therefore discovers candidate classes and methods from the actual installed SystemUI APK at runtime. The discovery logic is included in the source; it is not a claim that every Samsung charging callback has already been verified on this specific phone.

The first build is an **on-device hook-discovery and integration build**. The public Android 16 AOSP source identifies `CentralSurfacesImpl.showChargingAnimation(int, int, long)` and `showWirelessChargingAnimation(int)` as concrete charging-animation entry points; these are included as explicit candidates. Samsung's proprietary fork is not identical to AOSP, so the installed SystemUI method signatures must still be confirmed on the phone. After LSPosed loads the module, open Oppus Charge and refresh the Hook Discovery Log. It records which methods were found and hooked. If Samsung changed its callback names or behavior, the log will reveal that rather than silently pretending the exact native animation hook was found.

The experimental **Suppress matched Samsung charging animation** option is OFF by default. It only suppresses exact methods named `showChargingAnimation` or `startChargingAnimation` when their return type is `void`. Leave it off until the custom charging surface is confirmed to display correctly. This prevents an uncertain hook from hiding the stock charging UI without showing the replacement.

## Install and enable

1. Build the debug APK using the GitHub Actions workflow below, then install `app-debug.apk`.
2. Open **LSPosed Manager → Modules** and enable **Oppus Charge**.
3. Open the module's **Scope** page and select **System UI** (`com.android.systemui`) only.
4. Restart SystemUI or reboot so the process is loaded with the module.
5. Connect the charger with the display awake. Test once unlocked, then test the lock screen.
6. Open Oppus Charge → **Hook Discovery Log** → **Refresh**. The status and log show the classes and methods the installed build exposed.
7. Keep the experimental suppression switch OFF for the first test. Enable it only after the log shows a matching charging-animation method and the replacement has been visually confirmed.

Do not add Android framework, Settings, Phone, or unrelated applications to the module scope. The hook is intentionally scoped to SystemUI.

## Recovery and safety

This modifies the SystemUI process, so a bad OEM hook can make SystemUI restart or become unstable. For the first test, keep the suppression option off and do not change other modules at the same time. If SystemUI becomes unstable, disable Oppus Charge from LSPosed Manager. Use the framework's documented safe-mode recovery route if the manager cannot be opened. Keep a normal backup before changing root or module configurations.

The module does not flash firmware, change boot partitions, modify the kernel, or write to Samsung's system APK. It uses LSPosed runtime hooks only.

## Visual and platform limitations

The liquid-glass animation is an original Canvas implementation based on the broad visual direction selected from the Huawei Pura 80 reference. No Huawei proprietary code, firmware, font, or extracted artwork is included. It is not yet a measured frame-for-frame replica.

The module attempts to present its view from inside SystemUI using a keyguard-capable system window. Window policy can still differ on Samsung builds; the hook log records attachment failures. The display can be woken once on charger connection when the setting is enabled; this is an explicit user setting and can be disabled. Samsung window policy can still reject the system window, in which case the failure is logged.

The app does not claim Huawei SuperCharge protocol detection. It uses Android's actual battery percentage, plugged source, and battery status only.

## Build with GitHub Actions

1. Upload the **contents** of this folder to the repository root (`settings.gradle`, `build.gradle`, `app/`, `.github/`, and so on).
2. Push to `main` or `master`, or open **Actions → Build Oppus Charge LSPosed APK → Run workflow**.
3. Download the artifact named `OppusCharge-LSPosed-debug-apk` from the completed workflow run.
4. Install the APK, then enable it in LSPosed as described above.

The workflow installs JDK 17, Android SDK platform 35, and Gradle 8.9. The Xposed API is a `compileOnly` dependency: LSPosed supplies the hook API at runtime, and it is not bundled into the APK.

## Source layout

```text
OppusCharge/
├── .github/workflows/build.yml
├── app/
│   ├── src/main/AndroidManifest.xml
│   ├── src/main/assets/xposed_init
│   ├── src/main/java/com/oppus/charge/
│   │   ├── BatterySnapshot.java
│   │   ├── ChargePreferences.java
│   │   ├── ChargePreviewActivity.java
│   │   ├── LiquidChargeView.java
│   │   ├── MainActivity.java
│   │   ├── XposedSettingsProvider.java
│   │   └── xposed/
│   │       ├── OppusChargeEntry.java
│   │       ├── RemoteConfig.java
│   │       ├── SystemUiChargeController.java
│   │       └── SystemUiHookInstaller.java
│   └── build.gradle
├── build.gradle
├── gradle.properties
└── settings.gradle
```

## Verification state

The source and workflow are packaged. This environment does not contain an Android SDK or a local Gradle installation, so the APK has not been compiled here. The runtime hook map cannot be verified without loading the module into the specific S23 FE SystemUI process. Do not treat the hook count as proof that the animation replacement succeeded; verify both the log and visible charging behavior on the phone.
