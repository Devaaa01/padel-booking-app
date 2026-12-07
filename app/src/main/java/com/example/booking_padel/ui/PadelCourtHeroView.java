package com.example.booking_padel.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.booking_padel.R;

/** Isometric 2.5D padel court hero rendered directly on Android Canvas. */
public class PadelCourtHeroView extends View {
    private static final float COS = 0.85f, SIN = 0.52f, TILT_Y = 0.52f;
    private static final float NET_H = 0.14f, WALL_H = 0.34f, RIM_PAD = 1.12f, RIM_DROP = -0.07f;

    private final Paint skyPaint = new Paint(), rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint floorPaint = new Paint(Paint.ANTI_ALIAS_FLAG), linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint netPaint = new Paint(Paint.ANTI_ALIAS_FLAG), glassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glassEdgePaint = new Paint(Paint.ANTI_ALIAS_FLAG), shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ballPaint = new Paint(Paint.ANTI_ALIAS_FLAG), shinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path rimPath = new Path(), floorPath = new Path(), linesPath = new Path();
    private final Path netPath = new Path(), netEdgePath = new Path();
    private final Path farGlassPath = new Path(), nearGlassPath = new Path();
    private final RectF shadowRect = new RectF();

    private int colorSky, colorBg, topBarInsetPx;
    private float cx, cy, unit, ballRadius, animTime, smashProgress = 1f;
    private long lastFrameMs, cheerUntilMs;
    private ValueAnimator animator;

    public PadelCourtHeroView(Context c) { super(c); init(c); }
    public PadelCourtHeroView(Context c, @Nullable AttributeSet a) { super(c, a); init(c); }
    public PadelCourtHeroView(Context c, @Nullable AttributeSet a, int s) { super(c, a, s); init(c); }

    private void init(Context c) {
        colorSky = ContextCompat.getColor(c, R.color.color_sky);
        colorBg = ContextCompat.getColor(c, R.color.color_bg);
        rimPaint.setColor(ContextCompat.getColor(c, R.color.color_court_rim));
        floorPaint.setColor(ContextCompat.getColor(c, R.color.color_court_floor));
        ballPaint.setColor(ContextCompat.getColor(c, R.color.color_lime));
        shinePaint.setColor(0x66FFFFFF);
        linePaint.setStyle(Paint.Style.STROKE); linePaint.setColor(Color.WHITE); linePaint.setStrokeCap(Paint.Cap.ROUND);
        netPaint.setColor(0x78FFFFFF); glassPaint.setColor(0x22A8D8FF);
        glassEdgePaint.setStyle(Paint.Style.STROKE); glassEdgePaint.setColor(0x8CFFFFFF);
        shadowPaint.setColor(Color.BLACK);

        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(4000L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            long now = SystemClock.uptimeMillis();
            float dt = lastFrameMs == 0L ? 0.016f : Math.min((now - lastFrameMs) / 1000f, 0.05f);
            lastFrameMs = now;
            animTime += dt * (now < cheerUntilMs ? 2.2f : 1.0f);
            if (smashProgress < 1f) smashProgress = Math.min(1f, smashProgress + dt * 1.8f);
            invalidate();
        });
        setOnClickListener(v -> smash());

        ViewCompat.setOnApplyWindowInsetsListener(this, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            if (bars.top != topBarInsetPx) {
                topBarInsetPx = bars.top;
                recomputeCourtLayout(getWidth(), getHeight());
                invalidate();
            }
            return insets;
        });
    }

    public void smash() { smashProgress = 0f; }
    public void cheer() { cheerUntilMs = SystemClock.uptimeMillis() + 2600L; }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow(); lastFrameMs = 0L;
        WindowInsetsCompat rootInsets = ViewCompat.getRootWindowInsets(this);
        if (rootInsets != null) {
            int sysTop = rootInsets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            if (sysTop != topBarInsetPx) {
                topBarInsetPx = sysTop;
                recomputeCourtLayout(getWidth(), getHeight());
            }
        }
        ViewCompat.requestApplyInsets(this);
        if (animator != null && !animator.isRunning()) animator.start();
    }

    @Override protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (animator == null) return;
        if (visibility == View.VISIBLE) {
            lastFrameMs = 0L;
            if (isAttachedToWindow() && !animator.isRunning()) {
                animator.start();
            }
        } else if (animator.isRunning()) {
            animator.cancel();
        }
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        recomputeCourtLayout(w, h);
    }

    private void recomputeCourtLayout(int w, int h) {
        if (w <= 0 || h <= 0) return;
        skyPaint.setShader(new LinearGradient(0f, 0f, 0f, h, colorSky, colorBg, Shader.TileMode.CLAMP));
        float density = getResources().getDisplayMetrics().density;
        float topReserve = topBarInsetPx + 62f * density;
        float bottomOverlap = 32f * density;
        float availH = Math.max(h * 0.45f, h - topReserve - bottomOverlap);
        unit = Math.min(w / 3.4f, availH / 1.98f);
        cx = w * 0.5f;
        cy = topReserve + availH * 0.54f;
        ballRadius = Math.max(4f, unit * 0.048f);
        linePaint.setStrokeWidth(Math.max(1.5f, unit * 0.016f));
        glassEdgePaint.setStrokeWidth(Math.max(1.2f, unit * 0.013f));
        buildCourtGeometry();
    }

    private float isoX(float u, float v) { return cx + (u * COS - v * SIN) * unit; }
    private float isoY(float u, float v, float e) { return cy + (u * SIN + v * COS) * unit * TILT_Y - e * unit; }

    private void quad(Path p, float u1, float v1, float e1, float u2, float v2, float e2,
                      float u3, float v3, float e3, float u4, float v4, float e4) {
        p.moveTo(isoX(u1, v1), isoY(u1, v1, e1)); p.lineTo(isoX(u2, v2), isoY(u2, v2, e2));
        p.lineTo(isoX(u3, v3), isoY(u3, v3, e3)); p.lineTo(isoX(u4, v4), isoY(u4, v4, e4));
        p.close();
    }

    private void seg(Path p, float u1, float v1, float e1, float u2, float v2, float e2) {
        p.moveTo(isoX(u1, v1), isoY(u1, v1, e1)); p.lineTo(isoX(u2, v2), isoY(u2, v2, e2));
    }

    private void buildCourtGeometry() {
        rimPath.reset(); floorPath.reset(); linesPath.reset();
        netPath.reset(); netEdgePath.reset(); farGlassPath.reset(); nearGlassPath.reset();
        quad(rimPath, -RIM_PAD, RIM_PAD, 0f, RIM_PAD, RIM_PAD, 0f, RIM_PAD, RIM_PAD, RIM_DROP, -RIM_PAD, RIM_PAD, RIM_DROP);
        quad(rimPath, RIM_PAD, -RIM_PAD, 0f, RIM_PAD, RIM_PAD, 0f, RIM_PAD, RIM_PAD, RIM_DROP, RIM_PAD, -RIM_PAD, RIM_DROP);
        quad(rimPath, -RIM_PAD, -RIM_PAD, 0f, RIM_PAD, -RIM_PAD, 0f, RIM_PAD, RIM_PAD, 0f, -RIM_PAD, RIM_PAD, 0f);
        quad(floorPath, -1f, -1f, 0f, 1f, -1f, 0f, 1f, 1f, 0f, -1f, 1f, 0f);
        quad(linesPath, -1f, -1f, 0f, 1f, -1f, 0f, 1f, 1f, 0f, -1f, 1f, 0f);
        seg(linesPath, -1f, -0.695f, 0f, 1f, -0.695f, 0f);
        seg(linesPath, -1f, 0.695f, 0f, 1f, 0.695f, 0f);
        seg(linesPath, 0f, -0.695f, 0f, 0f, 0.695f, 0f);
        quad(farGlassPath, -1f, -1f, 0f, 1f, -1f, 0f, 1f, -1f, WALL_H, -1f, -1f, WALL_H);
        quad(farGlassPath, -1f, -1f, 0f, -1f, 1f, 0f, -1f, 1f, WALL_H, -1f, -1f, WALL_H);
        quad(netPath, -1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, NET_H, -1f, 0f, NET_H);
        seg(netEdgePath, -1f, 0f, NET_H, 1f, 0f, NET_H);
        seg(netEdgePath, -1f, 0f, 0f, -1f, 0f, NET_H); seg(netEdgePath, 1f, 0f, 0f, 1f, 0f, NET_H);
        quad(nearGlassPath, 1f, -1f, 0f, 1f, 1f, 0f, 1f, 1f, WALL_H, 1f, -1f, WALL_H);
        quad(nearGlassPath, -1f, 1f, 0f, 1f, 1f, 0f, 1f, 1f, WALL_H, -1f, 1f, WALL_H);
    }

    @Override protected void onDraw(@NonNull Canvas canvas) {
        if (getWidth() <= 0 || getHeight() <= 0) return;
        canvas.drawRect(0f, 0f, getWidth(), getHeight(), skyPaint);
        canvas.drawPath(rimPath, rimPaint); canvas.drawPath(floorPath, floorPaint); canvas.drawPath(linesPath, linePaint);
        canvas.drawPath(farGlassPath, glassPaint); canvas.drawPath(farGlassPath, glassEdgePaint);
        canvas.drawPath(netPath, netPaint); canvas.drawPath(netEdgePath, glassEdgePaint);
        float u = 0.52f * (float) Math.sin(animTime * 1.1f), v = 0.78f * (float) Math.sin(animTime * 1.7f);
        float elev = 0.04f + 0.30f * Math.abs((float) Math.cos(animTime * 3.4f))
                + (smashProgress < 1f ? 0.42f * (float) Math.sin(smashProgress * Math.PI) : 0f);
        float sx = isoX(u, v), sy = isoY(u, v, 0f), scale = computeShadowScale(elev);
        shadowPaint.setAlpha((int) (85f * scale));
        shadowRect.set(sx - ballRadius * 1.15f * scale, sy - ballRadius * 0.6f * scale,
                sx + ballRadius * 1.15f * scale, sy + ballRadius * 0.6f * scale);
        canvas.drawOval(shadowRect, shadowPaint);
        float by = isoY(u, v, elev);
        canvas.drawCircle(sx, by, ballRadius, ballPaint);
        canvas.drawCircle(sx - ballRadius * 0.28f, by - ballRadius * 0.28f, ballRadius * 0.28f, shinePaint);
        canvas.drawPath(nearGlassPath, glassPaint); canvas.drawPath(nearGlassPath, glassEdgePaint);
    }

    public static float computeShadowScale(float elev) {
        return Math.max(0.35f, Math.min(1.0f, 1.0f - (elev - 0.04f) / 0.7f));
    }
}
