# Oppus Charge reference notes

- Selected visual target: the second Huawei Pura 80 charging image previously shown in chat.
- Visual characteristics used as design direction: dark background, translucent liquid sphere, floating droplets, soft highlights, glow, percentage, and restrained typography.
- The project contains original Canvas drawing code. It does not contain Huawei firmware, private source code, trademark assets, or extracted proprietary images.
- No source video was available in the project. Animation timing is an original approximation and must not be described as measured from the original hardware.
- Device integration target: Samsung Galaxy S23 FE / SM-S711N, Android 16.
- LSPosed scope target: `com.android.systemui` only.
- Samsung SystemUI callback names are discovered at runtime from the installed APK. Method matches and window attachment results are recorded in the module's Hook Discovery Log.


## Confirmed upstream Android 16 hook anchors

The AOSP Android 16 QPR2 `CentralSurfacesImpl` implementation exposes `showWirelessChargingAnimation(int)` and `showChargingAnimation(int, int, long)`; the latter constructs and displays the platform `WirelessChargingAnimation`. `CentralSurfacesCommandQueueCallbacks` forwards the wireless request. Oppus Charge includes these class/method names as concrete upstream candidates and logs each matched signature. They are a starting point, not proof of an identical Samsung implementation.

## Public source references

- Android 16 QPR2 `CentralSurfacesImpl`: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-qpr2-release/packages/SystemUI/src/com/android/systemui/statusbar/phone/CentralSurfacesImpl.java
- Android 16 QPR2 `CentralSurfacesCommandQueueCallbacks`: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-qpr2-release/packages/SystemUI/src/com/android/systemui/statusbar/phone/CentralSurfacesCommandQueueCallbacks.java
- LSPosed documentation: https://github.com/LSPosed/LSPosed/wiki/Develop-Xposed-Modules-Using-Modern-Xposed-API
