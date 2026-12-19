package com.oppus.charge;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Original Canvas-rendered liquid-glass charging visual, built for Oppus Charge.
 * It recreates the broad visual language of the supplied Huawei reference without
 * reusing Huawei artwork, fonts, or proprietary source assets.
 */
public class LiquidChargeView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Path clipPath = new Path();
    private final Path liquidPath = new Path();
    private final Path secondaryWavePath = new Path();
    private final RectF sphereRect = new RectF();
    private final RectF ringRect = new RectF();
    private ValueAnimator animator;
    private float phase;
    private int percent = 68;
    private boolean charging = true;
    private String powerLabel = "USB POWER";
    private float glowStrength = 0.72f;
    private float motionSpeed = 0.55f;
    private final float density;
    private final Typeface displayTypeface = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface mediumTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    public LiquidChargeView(Context context) {
        this(context, null);
    }

    public LiquidChargeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setFocusable(true);
        setContentDescription("Animated liquid glass charging display");
    }

    public void setBatterySnapshot(BatterySnapshot snapshot) {
        if (snapshot == null) return;
        percent = snapshot.percent;
        charging = snapshot.isConnectedToPower();
        powerLabel = snapshot.powerLabel();
        invalidate();
    }

    public void setPreviewState(int value, boolean connected, String label) {
        percent = Math.max(0, Math.min(100, value));
        charging = connected;
        powerLabel = label == null ? "POWER CONNECTED" : label;
        invalidate();
    }

    public void setVisualTuning(int glowPercent, int speedPercent) {
        glowStrength = Math.max(0f, Math.min(1f, glowPercent / 100f));
        motionSpeed = Math.max(0.2f, Math.min(1f, speedPercent / 100f));
        startMotion();
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startMotion();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopMotion();
        super.onDetachedFromWindow();
    }

    private void startMotion() {
        if (animator != null && animator.isRunning()) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration((long) (6200f / Math.max(0.2f, motionSpeed)));
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(valueAnimator -> {
            phase = (float) valueAnimator.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    private void stopMotion() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    private float d(float value) { return value * density; }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        drawBackground(canvas, w, h);
        drawAmbientParticles(canvas, w, h);

        float cx = w * 0.5f;
        float cy = h * 0.405f;
        float radius = Math.min(w * 0.30f, h * 0.30f);
        radius = Math.max(d(76), radius);
        drawOrbitalDroplets(canvas, cx, cy, radius);
        drawSphere(canvas, cx, cy, radius);
        drawProgressRing(canvas, cx, cy, radius);
        drawLabels(canvas, cx, cy, radius, h);
    }

    private void drawBackground(Canvas canvas, float w, float h) {
        canvas.drawColor(Color.rgb(5, 8, 15));
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(w * 0.50f, h * 0.40f, Math.max(w, h) * 0.72f,
                new int[]{0xFF102331, 0xFF09131E, 0xFF05080F}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(d(1));
        paint.setColor(0x1439D9D0);
        float ringR = Math.min(w * 0.43f, h * 0.30f);
        canvas.drawCircle(w * 0.5f, h * 0.405f, ringR, paint);
        paint.setColor(0x0D8BDDEB);
        canvas.drawCircle(w * 0.5f, h * 0.405f, ringR + d(17), paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawAmbientParticles(Canvas canvas, float w, float h) {
        for (int i = 0; i < 26; i++) {
            float seed = i * 2.399f;
            float x = (float) ((0.08 + 0.84 * ((Math.sin(seed * 1.7) + 1) * 0.5)) * w);
            float y = (float) ((0.08 + 0.83 * ((Math.cos(seed * 2.1) + 1) * 0.5)) * h);
            float twinkle = 0.45f + 0.55f * (float) Math.abs(Math.sin(phase * Math.PI * 2 + seed));
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb((int) (24 + 58 * twinkle), 150, 231, 235));
            canvas.drawCircle(x, y, d(i % 3 == 0 ? 1.25f : 0.7f), paint);
        }
    }

    private void drawOrbitalDroplets(Canvas canvas, float cx, float cy, float radius) {
        for (int i = 0; i < 7; i++) {
            float angle = (float) (phase * Math.PI * 2.0 + i * (Math.PI * 2.0 / 7.0));
            float orbit = radius * (1.30f + 0.08f * (float) Math.sin(angle * 1.8f));
            float x = cx + (float) Math.cos(angle) * orbit * 0.86f;
            float y = cy + (float) Math.sin(angle) * orbit * 0.74f;
            float r = d(2.2f + (i % 3) * 1.15f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x986BE3E1);
            canvas.drawCircle(x, y, r, paint);
            paint.setColor(0xAFFFFFFF);
            canvas.drawCircle(x - r * 0.30f, y - r * 0.32f, r * 0.26f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(d(0.8f));
            paint.setColor(0x668CEBE7);
            canvas.drawCircle(x, y, r, paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawSphere(Canvas canvas, float cx, float cy, float radius) {
        float bob = (float) Math.sin(phase * Math.PI * 2) * d(3.2f);
        cy += bob;
        sphereRect.set(cx - radius, cy - radius, cx + radius, cy + radius);

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(cx, cy, radius * 1.8f,
                new int[]{Color.argb((int) (95 * glowStrength), 65, 230, 226), 0x0036BFC6},
                new float[]{0.34f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius * 1.8f, paint);
        paint.setShader(null);

        paint.setShader(new RadialGradient(cx - radius * 0.26f, cy - radius * 0.38f, radius * 1.48f,
                new int[]{0xFFB4E8EA, 0xFF4B899A, 0xFF173548, 0xFF081522},
                new float[]{0f, 0.42f, 0.78f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setShader(null);

        clipPath.reset();
        clipPath.addCircle(cx, cy, radius - d(1), Path.Direction.CW);
        int save = canvas.save();
        canvas.clipPath(clipPath);

        float fillLevel = cy + radius - (2f * radius * (percent / 100f));
        float wave = d(4.5f) * (0.4f + 0.6f * glowStrength);
        float shift = (float) Math.sin(phase * Math.PI * 2) * d(10);
        liquidPath.reset();
        liquidPath.moveTo(cx - radius * 1.2f, fillLevel);
        liquidPath.cubicTo(cx - radius * 0.65f, fillLevel - wave + shift,
                cx - radius * 0.25f, fillLevel + wave - shift,
                cx + radius * 0.1f, fillLevel);
        liquidPath.cubicTo(cx + radius * 0.55f, fillLevel + wave + shift,
                cx + radius * 0.9f, fillLevel - wave - shift,
                cx + radius * 1.2f, fillLevel);
        liquidPath.lineTo(cx + radius * 1.2f, cy + radius * 1.3f);
        liquidPath.lineTo(cx - radius * 1.2f, cy + radius * 1.3f);
        liquidPath.close();
        paint.setShader(new LinearGradient(0, fillLevel - d(10), 0, cy + radius,
                new int[]{0xB5A9FFF0, 0xE647C8C9, 0xF51A7295}, null, Shader.TileMode.CLAMP));
        canvas.drawPath(liquidPath, paint);
        paint.setShader(null);

        secondaryWavePath.reset();
        float secondY = fillLevel + d(7);
        secondaryWavePath.moveTo(cx - radius, secondY);
        secondaryWavePath.cubicTo(cx - radius * 0.5f, secondY + d(3), cx + radius * 0.2f, secondY - d(4), cx + radius, secondY + d(1));
        secondaryWavePath.lineTo(cx + radius, cy + radius);
        secondaryWavePath.lineTo(cx - radius, cy + radius);
        secondaryWavePath.close();
        paint.setColor(0x2447EDE0);
        canvas.drawPath(secondaryWavePath, paint);

        paint.setShader(new RadialGradient(cx - radius * 0.34f, cy - radius * 0.48f, radius * 0.88f,
                new int[]{0x59FFFFFF, 0x14FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setShader(null);
        canvas.restoreToCount(save);

        // Glass rim and two soft specular reflections.
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(d(1.3f));
        paint.setColor(0xA8C9FFFF);
        canvas.drawCircle(cx, cy, radius - d(0.8f), paint);
        paint.setStrokeWidth(d(2.2f));
        paint.setColor(0x398BFFF0);
        canvas.drawArc(sphereRect, 205, 112, false, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(cx - radius * 0.42f, cy - radius * 0.58f, radius * 0.48f,
                new int[]{0x6EFFFFFF, 0x1AFFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        canvas.drawOval(cx - radius * 0.78f, cy - radius * 0.78f, cx + radius * 0.30f, cy + radius * 0.08f, paint);
        paint.setShader(null);

        paint.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(radius * 0.43f);
        paint.setColor(Color.WHITE);
        paint.setShadowLayer(d(8), 0, d(1), 0x9959E6E2);
        Paint.FontMetrics fm = paint.getFontMetrics();
        float textY = cy - (fm.ascent + fm.descent) / 2f - d(4);
        canvas.drawText(percent + "%", cx, textY, paint);
        paint.clearShadowLayer();

        paint.setTypeface(mediumTypeface);
        paint.setTextSize(d(9));
        paint.setColor(0xDFFFFFFF);
        canvas.drawText(charging ? "CHARGING" : "BATTERY", cx, cy + radius * 0.36f, paint);
    }

    private void drawProgressRing(Canvas canvas, float cx, float cy, float radius) {
        ringRect.set(cx - radius - d(12), cy - radius - d(12), cx + radius + d(12), cy + radius + d(12));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(d(2.2f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(0x2448D2D5);
        canvas.drawArc(ringRect, 0, 360, false, paint);
        paint.setShader(new SweepGradient(cx, cy,
                new int[]{0xFFB7FFF0, 0xFF54D8D7, 0xFF3B9FC1, 0xFFB7FFF0}, null));
        canvas.drawArc(ringRect, -90, 3.6f * percent, false, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    private void drawLabels(Canvas canvas, float cx, float cy, float radius, float height) {
        float y = cy + radius + d(56);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(mediumTypeface);
        paint.setTextSize(d(11));
        paint.setColor(0xFFF0FCFC);
        canvas.drawText(charging ? "POWERING UP" : "READY WHEN YOU ARE", cx, y, paint);

        paint.setTypeface(displayTypeface);
        paint.setTextSize(d(10));
        paint.setColor(0xFF91AEB9);
        canvas.drawText(powerLabel, cx, y + d(23), paint);

        paint.setTextSize(d(9));
        paint.setColor(0x667DADB6);
        canvas.drawText("OPPUS  /  LIQUID GLASS", cx, height - d(23), paint);
    }
}
