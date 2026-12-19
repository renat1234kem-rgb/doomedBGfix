package ru.renat.doomedbgfix.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public final class EcgRenderer {

    private static final float PX_PER_SECOND = 1000.0f / 14.0f;
    private static final int MAX_WIDTH = 1024;
    private static final int COLOR = 0x49DA6A;
    private static final long RESET_GAP_MS = 600L;

    private static final float[] TRACE = new float[MAX_WIDTH];
    private static long lastNow = -1L;
    private static float pxCarry;
    private static float phase;
    private static long column;
    private static boolean wasArrest;
    private static boolean wasFib;

    private EcgRenderer() {}

    public static void draw(GuiGraphics gg, int x0, int baseY, int width, int amp,
                            boolean arrest, float fib, float hr, long now) {
        int w = Math.min(width, MAX_WIDTH);
        advance(now, arrest, fib, hr);
        int prev = baseY;
        int off = MAX_WIDTH - w;
        for (int i = 0; i < w; i++) {
            float v = TRACE[off + i];
            int y = baseY - Math.round(v * amp);
            int alpha = Math.round((0.35f + 0.65f * i / w) * 255f);
            gg.fill(x0 + i, Math.min(prev, y), x0 + i + 1, Math.max(prev, y) + 1, alpha << 24 | COLOR);
            prev = y;
        }
    }

    private static void advance(long now, boolean arrest, float fib, float hr) {
        if (lastNow < 0L || now - lastNow > RESET_GAP_MS || now < lastNow) {
            java.util.Arrays.fill(TRACE, 0f);
            pxCarry = 0f;
            phase = 0.85f;
        } else {
            pxCarry += (now - lastNow) / 1000.0f * PX_PER_SECOND;
        }
        lastNow = now;
        boolean fibNow = fib > 0.0f;
        if (arrest && !wasArrest) {
            java.util.Arrays.fill(TRACE, 0f);
        } else if (fibNow && !wasFib && !arrest) {
            for (int k = 0; k < MAX_WIDTH; k++) {
                column++;
                TRACE[k] = sample(false, fib, phase, 1.0f / 60.0f, column);
            }
        }
        wasArrest = arrest;
        wasFib = fibNow;
        int steps = Math.min((int) pxCarry, MAX_WIDTH);
        pxCarry -= (int) pxCarry;
        if (steps <= 0) return;
        System.arraycopy(TRACE, steps, TRACE, 0, MAX_WIDTH - steps);
        float beatsPerPx = Math.max(20.0f, hr) / 60.0f / PX_PER_SECOND;
        for (int k = MAX_WIDTH - steps; k < MAX_WIDTH; k++) {
            if (!arrest) {
                phase += beatsPerPx * (1.0f - Mth.clamp(fib / 120.0f, 0f, 0.6f));
                if (phase >= 1.0f) phase -= (float) Math.floor(phase);
            }
            column++;
            TRACE[k] = sample(arrest, fib, phase, beatsPerPx, column);
        }
    }

    private static float sample(boolean arrest, float fib, float ph, float beatsPerPx, long col) {
        if (arrest) return 0.02f * Mth.sin(col * 0.7f);
        float pxIntoBeat = ph / beatsPerPx;
        float periodPx = 1.0f / beatsPerPx;
        float normal = 0f;
        if (pxIntoBeat < 3f) normal = pxIntoBeat / 3f;
        else if (pxIntoBeat < 6f) normal = 1.0f - (pxIntoBeat - 3f) / 3f * 1.6f;
        else if (pxIntoBeat < 9f) normal = -0.6f + (pxIntoBeat - 6f) / 3f * 0.6f;
        else {
            float tStart = Math.min(periodPx * 0.30f, 20f);
            float tLen = Math.min(periodPx * 0.30f, 14f);
            if (pxIntoBeat > tStart && pxIntoBeat < tStart + tLen) {
                normal = 0.25f * Mth.sin((pxIntoBeat - tStart) / tLen * (float) Math.PI);
            }
        }
        float c = col;
        float chaos = 0.5f * Mth.sin(c * 0.31f) + 0.3f * Mth.sin(c * 0.79f + 1.1f) + 0.2f * Mth.sin(c * 1.93f + 2.3f);
        float w = Mth.clamp(fib / 90.0f, 0f, 1f);
        float v = normal * (1f - w) + chaos * w;
        if (fib > 75.0f) v *= Math.max(0.3f, 1.0f - (fib - 75.0f) / 25.0f * 0.7f);
        return v;
    }
}
