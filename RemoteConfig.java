package com.oppus.charge.xposed;

import android.content.ContentResolver;
import android.content.Context;
import android.os.Bundle;

final class RemoteConfig {
    boolean enabled = true;
    boolean lockscreen = true;
    boolean wakeScreen = true;
    boolean replaceNative = false;
    boolean sound = false;
    int glow = 72;
    int speed = 55;
    int duration = 5600;

    static RemoteConfig read(Context context) {
        RemoteConfig c = new RemoteConfig();
        try {
            ContentResolver resolver = context.getContentResolver();
            Bundle b = resolver.call("com.oppus.charge.settings", "get_config", null, null);
            if (b != null) {
                c.enabled = b.getBoolean("enabled", true);
                c.lockscreen = b.getBoolean("lockscreen", true);
                c.wakeScreen = b.getBoolean("wake_screen", true);
                c.replaceNative = b.getBoolean("replace_native", false);
                c.sound = b.getBoolean("sound", false);
                c.glow = b.getInt("glow", 72);
                c.speed = b.getInt("speed", 55);
                c.duration = b.getInt("duration", 5600);
            }
        } catch (Throwable ignored) { }
        return c;
    }
}
