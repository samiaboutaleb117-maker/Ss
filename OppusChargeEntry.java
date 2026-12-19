package com.oppus.charge.xposed;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** Legacy Xposed entry point; LSPosed supports legacy Xposed modules. */
public final class OppusChargeEntry implements IXposedHookLoadPackage {
    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (lpparam == null || !"com.android.systemui".equals(lpparam.packageName)) return;
        SystemUiHookInstaller.install(lpparam);
    }
}
