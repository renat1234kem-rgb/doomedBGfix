package ru.renat.doomedbgfix.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public final class EcgRenderer {

    private static final long SCROLL_WRAP_MS = 1_000_000L;
    private static final int SUBSAMPLES = 4;
    private static final int COLOR = 0x49DA6A;

    private EcgRenderer() {}

    public static void draw(GuiGraphics gg, int x0, int baseY, int width, int amp,
                            boolean arrest, float fib, float hr, long now) {
        float scroll = (now % SCROLL_WRAP_MS) / 14.0f;
        float beatPx = Mth.clamp(2200.0f / Math.max(40.0f, hr), 16.0f, 52.0f);
        int prev = baseY;
        for (int i = 0; i < width; i++) {
            float lo = Float.MAX_VALUE;
            float hi = -Float.MAX_VALUE;
            float v = 0f;
            for (int k = 0; k < SUBSAMPLES; k++) {
                v = value(i + scroll + k / (float) SUBSAMPLES, arrest, fib, beatPx);
                lo = Math.min(lo, v);
                hi = Math.max(hi, v);
            }
            int top = baseY - Math.round(hi * amp);
            int bottom = baseY - Math.round(lo * amp);
            int alpha = Math.round((0.35f + 0.65f * i / width) * 255f);
            gg.fill(x0 + i, Math.min(prev, top), x0 + i + 1, Math.max(prev, bottom) + 1, alpha << 24 | COLOR);
            prev = baseY - Math.round(v * amp);
        }
    }

    private static float value(float tp, boolean arrest, float fib, float beatPx) {
        if (arrest) return 0.02f * Mth.sin(tp * 0.7f);
        float ph = (tp - (float) Math.floor(tp / beatPx) * beatPx) / beatPx;
        float normal = 0f;
        if (ph < 0.06f) normal = ph / 0.06f;
        else if (ph < 0.12f) normal = 1.0f - (ph - 0.06f) / 0.06f * 1.6f;
        else if (ph < 0.18f) normal = -0.6f + (ph - 0.12f) / 0.06f * 0.6f;
        else if (ph > 0.45f && ph < 0.62f) normal = 0.25f * Mth.sin((ph - 0.45f) / 0.17f * (float) Math.PI);

        float chaos = 0.5f * Mth.sin(tp * 0.31f) + 0.3f * Mth.sin(tp * 0.79f + 1.1f) + 0.2f * Mth.sin(tp * 1.93f + 2.3f);
        float w = Mth.clamp(fib / 90.0f, 0f, 1f);
        float v = normal * (1f - w) + chaos * w;
        if (fib > 75.0f) v *= Math.max(0.3f, 1.0f - (fib - 75.0f) / 25.0f * 0.7f);
        return v;
    }
}
