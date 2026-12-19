package com.oppus.charge;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

public class ChargePreviewActivity extends Activity {
    private LiquidChargeView chargeView;
    private android.content.BroadcastReceiver batteryReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        FrameLayout root = new FrameLayout(this);
        chargeView = new LiquidChargeView(this);
        chargeView.setBatterySnapshot(currentBattery());
        chargeView.setVisualTuning(ChargePreferences.getGlow(this), ChargePreferences.getSpeed(this));
        root.addView(chargeView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        TextView closeHint = new TextView(this);
        closeHint.setText("TAP ANYWHERE TO CLOSE");
        closeHint.setTextSize(9);
        closeHint.setTextColor(0x887FADB7);
        closeHint.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams hintParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, dp(40), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        hintParams.bottomMargin = dp(10);
        root.addView(closeHint, hintParams);

        root.setOnClickListener(v -> finish());
        chargeView.setOnClickListener(v -> finish());
        setContentView(root);
        registerBatteryUpdates();
    }

    private void registerBatteryUpdates() {
        batteryReceiver = new android.content.BroadcastReceiver() {
            @Override public void onReceive(android.content.Context context, Intent intent) {
                if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction()) && chargeView != null) {
                    chargeView.setBatterySnapshot(BatterySnapshot.from(intent));
                }
            }
        };
        Intent sticky;
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            sticky = registerReceiver(batteryReceiver, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                    android.content.Context.RECEIVER_EXPORTED);
        } else {
            sticky = registerReceiver(batteryReceiver, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        }
        if (sticky != null) chargeView.setBatterySnapshot(BatterySnapshot.from(sticky));
    }

    private BatterySnapshot currentBattery() {
        Intent sticky = registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return BatterySnapshot.from(sticky);
    }

    @Override
    protected void onDestroy() {
        if (batteryReceiver != null) {
            try { unregisterReceiver(batteryReceiver); } catch (IllegalArgumentException ignored) { }
        }
        super.onDestroy();
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
