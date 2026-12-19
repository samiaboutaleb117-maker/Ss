# Oppus Charge LSPosed device test checklist

## Before enabling

- [ ] Confirm the installed phone model and Android/One UI build.
- [ ] Install the Oppus Charge APK.
- [ ] Confirm LSPosed Manager lists Oppus Charge as a module.
- [ ] Enable Oppus Charge and scope it to `com.android.systemui` only.
- [ ] Leave **Suppress matched Samsung charging animation** OFF.
- [ ] Keep a recovery route available so Oppus Charge can be disabled from LSPosed Manager.

## Runtime discovery

- [ ] Restart SystemUI or reboot.
- [ ] Open Oppus Charge and refresh Hook Discovery Log.
- [ ] Confirm the status indicates that SystemUI loaded.
- [ ] Check whether `CentralSurfacesImpl.showChargingAnimation` or `showWirelessChargingAnimation` was found on this Samsung build.
- [ ] Check that candidate PowerUI/charging/battery methods were found.
- [ ] Confirm no repeated SystemUI crash or restart occurs.

## Visual behavior

- [ ] Connect USB power while the screen is awake and unlocked.
- [ ] Confirm the custom liquid animation appears once.
- [ ] Confirm live battery percentage updates.
- [ ] Tap the animation to dismiss it.
- [ ] Disconnect power and confirm the window is removed.
- [ ] Test lock-screen behavior with the lock-screen setting enabled.
- [ ] Test screen-off charger connection with the wake-screen option enabled, then disabled.
- [ ] Test the lock-screen setting disabled.
- [ ] Test wireless charging only if the phone actually supports and exposes it.

## Optional replacement test

- [ ] Only proceed if the log shows an exact `showChargingAnimation` or `startChargingAnimation` method.
- [ ] Confirm the custom surface appears reliably with the original animation untouched.
- [ ] Enable the experimental suppression option.
- [ ] Re-test connection and disconnection.
- [ ] If the custom visual does not appear or SystemUI becomes unstable, disable suppression and disable the module from LSPosed Manager.

## Performance

- [ ] Check that the animation exits after the configured duration.
- [ ] Check that it does not reappear on every battery percentage update.
- [ ] Check animation smoothness and SystemUI responsiveness.
- [ ] Refresh/copy the diagnostics log after testing.

## Recovery

- [ ] If SystemUI restarts repeatedly, disable Oppus Charge in LSPosed Manager.
- [ ] If Manager is inaccessible, use the installed LSPosed framework's documented safe-mode recovery process.
- [ ] Do not change other modules while diagnosing Oppus Charge.
