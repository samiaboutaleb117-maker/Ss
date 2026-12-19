package com.oppus.charge;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private LiquidChargeView previewView;
    private TextView hookStatusView;
    private TextView diagnosticsView;
    private boolean batteryReceiverRegistered;
    private android.content.BroadcastReceiver batteryReceiver;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF05070D);
        getWindow().setNavigationBarColor(0xFF05070D);
        getWindow().getDecorView().setSystemUiVisibility(0);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xFF05070D);
        if (Build.VERSION.SDK_INT >= 35) {
            scroll.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                view.setPadding(view.getPaddingLeft(), bars.top, view.getPaddingRight(), bars.bottom);
                return insets;
            });
        } else {
            scroll.setFitsSystemWindows(true);
        }

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(18), dp(20), dp(32));
        scroll.addView(page, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        page.addView(buildHeader());
        space(page, 22);
        page.addView(text("A softer way\nto power up.", 32, 0xFFF2FAFC, true));
        space(page, 8);
        page.addView(text("A SystemUI-integrated liquid charging surface.", 14, 0xFF8EA3AE, false));
        space(page, 20);
        page.addView(buildPreviewCard());
        space(page, 16);
        page.addView(buildIntegrationCard());
        space(page, 14);
        page.addView(buildAppearanceCard());
        space(page, 14);
        page.addView(buildDiagnosticsCard());
        space(page, 18);
        TextView footer = text("OPPUS CHARGE  •  LSPOSED EDITION 1.1.0", 10, 0xFF536A78, true);
        footer.setGravity(Gravity.CENTER);
        page.addView(footer);
        setContentView(scroll);
        refreshPreview();
        refreshDiagnostics();
    }

    @Override protected void onResume() {
        super.onResume();
        registerBatteryUpdates();
        refreshPreview();
        refreshDiagnostics();
    }

    @Override protected void onPause() {
        unregisterBatteryUpdates();
        super.onPause();
    }

    private View buildHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo = text("O", 21, 0xFF06151D, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(gradient(0xFF9DFFF1, 0xFF42B8C1, 15));
        row.addView(logo, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(dp(11), 0, 0, 0);
        names.addView(text("OPPUS", 13, 0xFFF3FCFD, true));
        names.addView(text("CHARGE SYSTEMUI", 9, 0xFF7E9AA5, true));
        row.addView(names, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView version = text("LSPOSED", 9, 0xFF9CEBE4, true);
        version.setPadding(dp(10), dp(7), dp(10), dp(7));
        version.setBackground(roundRect(0x2228D5C7, 100));
        row.addView(version);
        return row;
    }

    private View buildPreviewCard() {
        LinearLayout card = panel();
        card.addView(text("LIVE VISUAL PREVIEW", 11, 0xFFD8E9EE, true));
        space(card, 12);
        FrameLayout frame = new FrameLayout(this);
        frame.setBackground(roundRect(0xFF07111B, 22));
        previewView = new LiquidChargeView(this);
        BatterySnapshot snapshot = currentBattery();
        previewView.setBatterySnapshot(snapshot);
        previewView.setVisualTuning(ChargePreferences.getGlow(this), ChargePreferences.getSpeed(this));
        frame.addView(previewView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(350)));
        card.addView(frame, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(350)));
        space(card, 12);
        Button full = button("OPEN FULL-SCREEN PREVIEW", true);
        full.setOnClickListener(v -> startActivity(new Intent(this, ChargePreviewActivity.class)));
        card.addView(full, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));
        return card;
    }

    private View buildIntegrationCard() {
        LinearLayout card = panel();
        card.addView(text("SYSTEMUI / LSPOSED INTEGRATION", 11, 0xFFD8E9EE, true));
        space(card, 6);
        card.addView(text("The module discovers charging-related classes and methods from the SystemUI APK at runtime. It only targets com.android.systemui.",
                12, 0xFF91A6B1, false));
        space(card, 13);

        addSwitch(card, "Enable Oppus SystemUI hook", "Master switch for the charging surface.",
                ChargePreferences.isSystemUiHookEnabled(this), checked ->
                        ChargePreferences.setSystemUiHookEnabled(this, checked));
        space(card, 10);
        addSwitch(card, "Allow display over the lock screen", "Uses a privileged SystemUI window type when available.",
                ChargePreferences.isShowOnLockscreen(this), checked ->
                        ChargePreferences.setShowOnLockscreen(this, checked));
        space(card, 10);
        addSwitch(card, "Wake screen when charger connects", "Optional one-time display wake to show the animation when the screen is off.",
                ChargePreferences.isWakeScreenOnCharge(this), checked ->
                        ChargePreferences.setWakeScreenOnCharge(this, checked));
        space(card, 10);
        addSwitch(card, "Suppress matched Samsung charging animation", "EXPERIMENTAL. Off by default; only exact void methods named showChargingAnimation or startChargingAnimation can be suppressed.",
                ChargePreferences.isReplaceNativeEnabled(this), checked -> {
                    ChargePreferences.setReplaceNativeEnabled(this, checked);
                    Toast.makeText(this, checked ? "Experimental replacement enabled" : "Original Samsung animation will be left untouched", Toast.LENGTH_LONG).show();
                });

        space(card, 14);
        hookStatusView = text(ChargePreferences.getHookStatus(this), 11, 0xFF8FE7DE, true);
        hookStatusView.setPadding(dp(11), dp(10), dp(11), dp(10));
        hookStatusView.setBackground(roundRect(0x1827D2C3, 12));
        card.addView(hookStatusView);
        space(card, 12);

        Button copyScope = button("COPY LSPOSED SCOPE", false);
        copyScope.setOnClickListener(v -> copyText("com.android.systemui", "Scope copied"));
        card.addView(copyScope, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
        space(card, 7);
        Button openManager = button("OPEN LSPOSED MANAGER", true);
        openManager.setOnClickListener(v -> openLsposedManager());
        card.addView(openManager, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
        space(card, 8);
        card.addView(text("Setup: enable Oppus Charge in LSPosed, select ONLY System UI (com.android.systemui) in its scope, then restart SystemUI or reboot. Do not enable the experimental suppression switch until the visual hook is confirmed working.",
                11, 0xFF8499A5, false));
        return card;
    }

    private View buildAppearanceCard() {
        LinearLayout card = panel();
        card.addView(text("APPEARANCE & MOTION", 11, 0xFFD8E9EE, true));
        space(card, 12);
        addSeekSetting(card, "Glow intensity", ChargePreferences.getGlow(this), true);
        space(card, 12);
        addSeekSetting(card, "Animation speed", ChargePreferences.getSpeed(this), false);
        space(card, 12);
        addSwitch(card, "Soft connection tone", "Optional short system-generated notification tone.",
                ChargePreferences.isSoundEnabled(this), checked -> ChargePreferences.setSoundEnabled(this, checked));
        return card;
    }

    private View buildDiagnosticsCard() {
        LinearLayout card = panel();
        card.addView(text("HOOK DISCOVERY LOG", 11, 0xFFD8E9EE, true));
        space(card, 8);
        diagnosticsView = text(ChargePreferences.getHookLog(this), 10, 0xFF8BA2AD, false);
        diagnosticsView.setTypeface(Typeface.MONOSPACE);
        diagnosticsView.setMaxLines(12);
        diagnosticsView.setTextIsSelectable(true);
        diagnosticsView.setPadding(dp(10), dp(10), dp(10), dp(10));
        diagnosticsView.setBackground(roundRect(0xFF060C13, 12));
        card.addView(diagnosticsView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(180)));
        space(card, 10);
        LinearLayout buttons = new LinearLayout(this);
        Button refresh = button("REFRESH", false);
        refresh.setOnClickListener(v -> refreshDiagnostics());
        Button copy = button("COPY LOG", false);
        copy.setOnClickListener(v -> copyText(ChargePreferences.getHookLog(this), "Hook log copied"));
        buttons.addView(refresh, new LinearLayout.LayoutParams(0, dp(42), 1));
        View gap = new View(this);
        buttons.addView(gap, new LinearLayout.LayoutParams(dp(8), 1));
        buttons.addView(copy, new LinearLayout.LayoutParams(0, dp(42), 1));
        card.addView(buttons);
        return card;
    }

    private interface ToggleChanged { void onChanged(boolean value); }

    private void addSwitch(LinearLayout parent, String title, String subtitle, boolean initial, ToggleChanged callback) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(text(title, 14, 0xFFF1F8FA, true));
        TextView hint = text(subtitle, 10, 0xFF8499A5, false);
        hint.setPadding(0, dp(3), dp(10), 0);
        labels.addView(hint);
        row.addView(labels, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Switch toggle = new Switch(this);
        tintSwitch(toggle);
        toggle.setChecked(initial);
        toggle.setOnCheckedChangeListener((button, checked) -> {
            callback.onChanged(checked);
            refreshPreview();
        });
        row.addView(toggle);
        parent.addView(row);
    }

    private void addSeekSetting(LinearLayout parent, String title, int initial, boolean glow) {
        LinearLayout group = new LinearLayout(this);
        group.setOrientation(LinearLayout.VERTICAL);
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(text(title, 14, 0xFFF1F8FA, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView value = text(initial + "%", 11, 0xFF8FE7DE, true);
        heading.addView(value);
        group.addView(heading);
        SeekBar seek = new SeekBar(this);
        seek.setMax(100);
        seek.setProgress(initial);
        seek.setProgressTintList(ColorStateList.valueOf(0xFF73DDD3));
        seek.setThumbTintList(ColorStateList.valueOf(0xFFB0FFF1));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(0xFF27404A));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int v = glow ? progress : Math.max(20, progress);
                value.setText(v + "%");
                if (glow) ChargePreferences.setGlow(MainActivity.this, v);
                else ChargePreferences.setSpeed(MainActivity.this, v);
                refreshPreview();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        group.addView(seek);
        parent.addView(group);
    }

    private void registerBatteryUpdates() {
        if (batteryReceiverRegistered) return;
        if (batteryReceiver == null) {
            batteryReceiver = new android.content.BroadcastReceiver() {
                @Override public void onReceive(Context context, Intent intent) {
                    if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction()) && previewView != null) {
                        previewView.setBatterySnapshot(BatterySnapshot.from(intent));
                    }
                }
            };
        }
        Intent sticky;
        android.content.IntentFilter filter = new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) sticky = registerReceiver(batteryReceiver, filter, Context.RECEIVER_EXPORTED);
        else sticky = registerReceiver(batteryReceiver, filter);
        batteryReceiverRegistered = true;
        if (sticky != null && previewView != null) previewView.setBatterySnapshot(BatterySnapshot.from(sticky));
    }

    private void unregisterBatteryUpdates() {
        if (batteryReceiverRegistered && batteryReceiver != null) {
            try { unregisterReceiver(batteryReceiver); } catch (IllegalArgumentException ignored) { }
            batteryReceiverRegistered = false;
        }
    }

    private void refreshPreview() {
        if (previewView != null) {
            previewView.setBatterySnapshot(currentBattery());
            previewView.setVisualTuning(ChargePreferences.getGlow(this), ChargePreferences.getSpeed(this));
        }
    }

    private BatterySnapshot currentBattery() {
        Intent sticky = registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return BatterySnapshot.from(sticky);
    }

    private void refreshDiagnostics() {
        if (hookStatusView != null) hookStatusView.setText(ChargePreferences.getHookStatus(this));
        if (diagnosticsView != null) diagnosticsView.setText(ChargePreferences.getHookLog(this));
    }

    private void openLsposedManager() {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage("org.lsposed.manager");
            if (launch == null) launch = getPackageManager().getLaunchIntentForPackage("org.lsposed.manager.bridge");
            if (launch != null) startActivity(launch);
            else Toast.makeText(this, "Open LSPosed Manager from your app list.", Toast.LENGTH_LONG).show();
        } catch (Throwable t) {
            Toast.makeText(this, "Open LSPosed Manager from your app list.", Toast.LENGTH_LONG).show();
        }
    }

    private void copyText(String value, String message) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboard != null) clipboard.setPrimaryClip(ClipData.newPlainText("Oppus Charge", value));
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private LinearLayout panel() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(16), dp(16), dp(16));
        layout.setBackground(roundRect(0xFF0A111B, 20));
        return layout;
    }

    private Button button(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(11);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setAllCaps(false);
        b.setTextColor(primary ? 0xFF05151B : 0xFFCDE8E9);
        b.setBackground(roundRect(primary ? 0xFF8DEDE0 : 0xFF142631, 14));
        b.setPadding(dp(12), 0, dp(12), 0);
        return b;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        t.setIncludeFontPadding(true);
        return t;
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private GradientDrawable gradient(int start, int end, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{start, end});
        d.setCornerRadius(dp(radius));
        return d;
    }

    private void space(LinearLayout parent, int h) {
        View v = new View(this);
        parent.addView(v, new LinearLayout.LayoutParams(1, dp(h)));
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private void tintSwitch(Switch control) {
        if (Build.VERSION.SDK_INT >= 21) {
            control.setThumbTintList(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{0xFF8DEDE0, 0xFF6D7E86}));
            control.setTrackTintList(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{0x5573DDD3, 0x443C5360}));
        }
    }
}
