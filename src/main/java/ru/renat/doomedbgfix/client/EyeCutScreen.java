package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.ClientSfx;
import net.mattlives.doomedmatu.client.screen.PainHand;
import net.mattlives.doomedmatu.registry.DoomedSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.eye.EyeCutModel;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.Packets;

import java.util.Arrays;

public final class EyeCutScreen extends SurgeryScreen {

    private static final float CY = 320f;
    private static final float R = 150f;
    private static final float RING_BAND = 34f;

    private static final float BAR_NEAR = R + 6f;
    private static final float BAR_FAR = R + 130f;
    private static final float BAR_HALF = 24f;
    private static final float HIT_SLACK = 10f;
    private static final float[] MUSCLE_DEG = {-45f, 45f, 135f, 225f};
    private static final float NERVE_DEG = 90f;

    private static final float RIM_SEG_PX = (float) (R * Math.PI * 2.0 / EyeCutModel.RIM) * 1.1f;
    private static final float MUSCLE_SWEEP_PX = 150f;
    private static final float NERVE_SWEEP_PX = 120f;

    private static final ResourceLocation SCALPEL = new ResourceLocation(DoomedBGFix.MODID, "textures/gui/scalpel.png");
    private static final int SCALPEL_TEX_W = 300;
    private static final int SCALPEL_TEX_H = 60;
    private static final int SCALPEL_W = 170;
    private static final int SCALPEL_H = 34;

    private final int mode;
    private final boolean install;
    private final String keys;
    private final float[] server = new float[EyeCutModel.SEGMENTS];
    private final float[] shown = new float[EyeCutModel.SEGMENTS];
    private final float[] pending = new float[EyeCutModel.SEGMENTS];
    private int stage;
    private float lastX;
    private float lastY;

    public EyeCutScreen(Packets.OpenEyeCut packet) {
        super(Component.translatable(keys(packet.mode()) + "title"), packet.part(), packet.patientId(),
                packet.token(), packet.view(), packet.snapshot());
        this.mode = EyeCutModel.normMode(packet.mode());
        this.install = mode == EyeCutModel.MODE_INSTALL;
        this.keys = keys(mode);
        System.arraycopy(packet.progress(), 0, server, 0, EyeCutModel.SEGMENTS);
        System.arraycopy(packet.progress(), 0, shown, 0, EyeCutModel.SEGMENTS);
        this.stage = Math.min(EyeCutModel.currentStage(server, mode), EyeCutModel.STAGES - 1);
    }

    private static String keys(int mode) {
        return EyeCutModel.normMode(mode) == EyeCutModel.MODE_INSTALL ? "doomedbgfix.eye.install." : "doomedbgfix.eye.cut.";
    }

    @Override protected PainHand.HandPose handPose() {
        return install ? PainHand.HandPose.TWEEZERS : PainHand.HandPose.GRASP;
    }

    private float intact(float progress) {
        return install ? progress : 1f - progress;
    }

    @Override
    protected float[] handDrawPos(float vmx, float vmy) {
        if (!holding || install) return null;
        return new float[]{vmx + SCALPEL_W - 30f, vmy + 8f};
    }

    @Override
    protected boolean doMouseClicked(double hx, double hy, int button) {
        if (button != 0 || stopped || done) return false;
        holding = true;
        lastX = (float) hx;
        lastY = (float) hy;
        return true;
    }

    @Override
    protected void sample(float hx, float hy) {
        if (!holding || stopped || done) return;
        float prevX = lastX;
        float prevY = lastY;
        lastX = hx;
        lastY = hy;
        float dx = hx - prevX;
        float dy = hy - prevY;
        if (dx * dx + dy * dy < 0.25f) return;

        switch (EyeCutModel.groupAt(mode, stage)) {
            case EyeCutModel.GROUP_RIM -> {
                float r = (float) Math.hypot(hx - CX, hy - CY);
                if (Math.abs(r - R) > RING_BAND) return;
                float a1 = (float) Math.atan2(prevY - CY, prevX - CX);
                float a2 = (float) Math.atan2(hy - CY, hx - CX);
                float da = a2 - a1;
                while (da > Math.PI) da -= (float) (Math.PI * 2.0);
                while (da < -Math.PI) da += (float) (Math.PI * 2.0);
                add(rimIndex(a2), Math.abs(da) * R / RIM_SEG_PX);
            }
            case EyeCutModel.GROUP_MUSCLE -> {
                for (int i = 0; i < EyeCutModel.MUSCLES; i++) {
                    if (inBar(MUSCLE_DEG[i], hx, hy)) {
                        add(EyeCutModel.RIM + i, Math.abs(perp(MUSCLE_DEG[i], dx, dy)) / MUSCLE_SWEEP_PX);
                    }
                }
            }
            default -> {
                if (inBar(NERVE_DEG, hx, hy)) {
                    add(EyeCutModel.RIM + EyeCutModel.MUSCLES, Math.abs(perp(NERVE_DEG, dx, dy)) / NERVE_SWEEP_PX);
                }
            }
        }
        if (System.currentTimeMillis() - lastSendMs >= SEND_INTERVAL_MS) flush();
    }

    private void add(int index, float work) {
        if (index < 0 || index >= EyeCutModel.SEGMENTS || work <= 0f || shown[index] >= 1f) return;
        pending[index] += work;
        shown[index] = Math.min(1f, shown[index] + work * 0.85f);
    }

    @Override
    protected void flush() {
        for (int i = 0; i < EyeCutModel.SEGMENTS; i++) {
            if (pending[i] > 0.002f && !stopped && !done) {
                BGNetwork.toServer(new Packets.EyeWork(token, part.ordinal(), i, pending[i]));
            }
            pending[i] = 0f;
        }
        lastSendMs = System.currentTimeMillis();
    }

    private static int rimIndex(float angleRad) {
        float t = (float) ((angleRad + Math.PI / 2.0) % (Math.PI * 2.0));
        if (t < 0f) t += (float) (Math.PI * 2.0);
        return Math.min(EyeCutModel.RIM - 1, (int) (t / (Math.PI * 2.0 / EyeCutModel.RIM)));
    }

    private static boolean inBar(float deg, float x, float y) {
        double a = Math.toRadians(deg);
        float rx = x - CX;
        float ry = y - CY;
        float along = (float) (rx * Math.cos(a) + ry * Math.sin(a));
        float across = (float) (-rx * Math.sin(a) + ry * Math.cos(a));
        return along >= BAR_NEAR - HIT_SLACK && along <= BAR_FAR + HIT_SLACK && Math.abs(across) <= BAR_HALF + HIT_SLACK;
    }

    private static float perp(float deg, float dx, float dy) {
        double a = Math.toRadians(deg);
        return (float) (-dx * Math.sin(a) + dy * Math.cos(a));
    }

    void accept(Packets.EyeCutState state) {
        if (state.token() != token) return;

        float before = EyeCutModel.total(server, mode);
        System.arraycopy(state.progress(), 0, server, 0, EyeCutModel.SEGMENTS);
        if (state.view() != null) view = state.view();

        if (state.done()) {
            done = true;
            holding = false;
            Arrays.fill(shown, 1f);
            flashSuccess();
            if (install) {
                ClientSfx.play(DoomedSounds.BEEP1.get(), 0.6f, 1.3f);
            } else {
                ClientSfx.play(DoomedSounds.GORE.get(), 0.9f, 0.5f);
            }
            closeFinished();
            return;
        }
        stage = Mth.clamp(state.stage(), 0, EyeCutModel.STAGES - 1);
        if (!state.valid()) {
            stopped = true;
            holding = false;
            return;
        }

        float after = EyeCutModel.total(server, mode);
        long now = System.currentTimeMillis();
        if (after > before + 1.0E-4f && now - lastSoundMs >= (install ? 450L : 1100L)) {
            lastSoundMs = now;
            if (install) {
                ClientSfx.play(DoomedSounds.BEEP1.get(), 0.25f, 0.8f + after * 0.5f);
            } else {
                ClientSfx.play(DoomedSounds.CUTEYE.get(), 0.5f, 0.4f);
                if (patientId == -1) winceFlash(Math.min(0.55f, 0.15f + after * 0.4f));
            }
        }
    }

    @Override
    protected void renderDoomed(GuiGraphics gg, float hx, float hy, float partialTick) {
        if (holding) sample(hx, hy);
        for (int i = 0; i < EyeCutModel.SEGMENTS; i++) {
            shown[i] += (server[i] - shown[i]) * 0.25f;
            if (Math.abs(server[i] - shown[i]) < 0.002f) shown[i] = server[i];
        }

        backdrop(gg, 72);
        drawNerve(gg);
        drawMuscles(gg);
        if (install) drawImplant(gg); else drawEyeball(gg);
        drawRim(gg);

        float total = EyeCutModel.total(shown, mode);
        float bleed = view.bleed();
        if (total >= 0.02f && bleed >= 0.2f) {
            drawDrops(gg, Math.min(16, 1 + (int) (bleed / 6f)), 0.8f * R, (int) (CY + R * 0.4f), 60, 4);
            int pool = Math.min(110, (int) (bleed * 1.4f));
            gg.fill((int) CX - pool, (int) (CY + R + 150), (int) CX + pool, (int) (CY + R + 155), 0xC06E0B0E);
        }
        drawScalpel(gg, hx, hy);

        int y = (int) (CY + R + 126);
        gg.drawCenteredString(this.font, Component.translatable(keys + "stage." + stage).getString()
                + "   " + Math.round(total * 100f) + "%", (int) CX, y, 0xFFE8E0D0);
        gg.drawCenteredString(this.font, vitals(), (int) CX, y + 14, 0xFFE08080);
        drawHints(gg, keys + "hint." + stage);
    }

    private void drawNerve(GuiGraphics gg) {
        float k = intact(shown[EyeCutModel.RIM + EyeCutModel.MUSCLES]);
        boolean active = stageIsGroup(EyeCutModel.GROUP_NERVE);
        int color = lerp(0xFF4A1A1A, active ? 0xFFEDE3A8 : 0xFF9C9678, k);
        float far = BAR_NEAR + 14f + (BAR_FAR - BAR_NEAR - 14f) * k;
        drawBar(gg, NERVE_DEG, R * 0.55f, far, 17f, color);
    }

    private void drawMuscles(GuiGraphics gg) {
        for (int i = 0; i < EyeCutModel.MUSCLES; i++) {
            float k = intact(shown[EyeCutModel.RIM + i]);
            boolean active = stageIsGroup(EyeCutModel.GROUP_MUSCLE);
            int base = active ? 0xFFB84646 : 0xFF8A4A4A;
            int color = lerp(0xFF3A0808, base, k);
            float far = BAR_NEAR + 16f + (BAR_FAR - BAR_NEAR - 16f) * k;
            drawBar(gg, MUSCLE_DEG[i], R * 0.55f, far, BAR_HALF, color);
        }
    }

    private void drawBar(GuiGraphics gg, float deg, float near, float far, float half, int color) {
        double a = Math.toRadians(deg);
        float ux = (float) Math.cos(a);
        float uy = (float) Math.sin(a);
        float vx = -uy;
        float vy = ux;
        for (float t = near; t <= far; t += 3f) {
            float k = 1f - 0.45f * ((t - near) / Math.max(1f, far - near));
            float w = half * k;
            for (float s = -w; s <= w; s += 3f) {
                int x = Math.round(CX + ux * t + vx * s);
                int y = Math.round(CY + uy * t + vy * s);
                gg.fill(x, y, x + 3, y + 3, color);
            }
        }
    }

    private void drawEyeball(GuiGraphics gg) {
        fillCircle(gg, R, 0xFFEADFD8);
        fillCircle(gg, 64f, 0xFF4F7C88);
        fillCircle(gg, 52f, 0xFF3C6672);
        fillCircle(gg, 26f, 0xFF101010);
        gg.fill((int) CX - 22, (int) CY - 30, (int) CX - 12, (int) CY - 22, 0xCCFFFFFF);
    }

    private void drawImplant(GuiGraphics gg) {
        float glow = EyeCutModel.total(shown, mode);
        fillCircle(gg, R, 0xFF70757D);
        fillCircle(gg, R - 9f, 0xFF9AA0A8);
        fillCircle(gg, R - 24f, 0xFF50555C);
        fillCircle(gg, 70f, 0xFF23282D);
        fillCircle(gg, 62f, lerp(0xFF1B4F49, 0xFF2E9A8E, glow));
        fillCircle(gg, 40f, lerp(0xFF123631, 0xFF58D8C6, glow));
        fillCircle(gg, 20f, 0xFF081210);
        gg.fill((int) CX - 24, (int) CY - 32, (int) CX - 12, (int) CY - 24, 0xCCFFFFFF);
    }

    private boolean stageIsGroup(int group) {
        return stage < EyeCutModel.STAGES && EyeCutModel.groupAt(mode, stage) == group;
    }

    private void fillCircle(GuiGraphics gg, float radius, int color) {
        for (int y = (int) (CY - radius); y < CY + radius; y++) {
            float off = (y + 0.5f - CY) / radius;
            int half = (int) (radius * Math.sqrt(Math.max(0f, 1f - off * off)));
            if (half <= 0) continue;
            gg.fill((int) CX - half, y, (int) CX + half, y + 1, color);
        }
    }

    private void drawRim(GuiGraphics gg) {
        float segRad = (float) (Math.PI * 2.0 / EyeCutModel.RIM);
        boolean active = stageIsGroup(EyeCutModel.GROUP_RIM);
        int step = 0;
        for (float deg = 0f; deg < 360f; deg += 1.2f, step++) {
            float t = (float) Math.toRadians(deg);
            int idx = Math.min(EyeCutModel.RIM - 1, (int) (t / segRad));
            float f = (t - idx * segRad) / segRad;
            boolean done = f <= shown[idx];
            int color;
            if (install) {
                color = done ? 0xFFD8B0A0 : (active ? 0xFF8A1A1A : 0xFF5A1414);
            } else {
                color = done ? 0xFF4A0B0B : (active ? 0xFFD08080 : 0xFFB48A8A);
            }
            float ang = t - (float) (Math.PI / 2.0);
            int x = Math.round(CX + (float) Math.cos(ang) * R);
            int y = Math.round(CY + (float) Math.sin(ang) * R);
            gg.fill(x - 3, y - 3, x + 3, y + 3, color);
            if (install && done && step % 6 == 0) {
                gg.fill(x - 1, y - 6, x + 1, y + 6, 0xFF2A1A1A);
            }
        }
    }

    private void drawScalpel(GuiGraphics gg, float hx, float hy) {
        if (!holding || install) return;
        gg.blit(SCALPEL, Math.round(hx), Math.round(hy) - SCALPEL_H / 2 + 4, SCALPEL_W, SCALPEL_H,
                0f, 0f, SCALPEL_TEX_W, SCALPEL_TEX_H, SCALPEL_TEX_W, SCALPEL_TEX_H);
    }

    private static int lerp(int from, int to, float k) {
        k = Mth.clamp(k, 0f, 1f);
        int r = (int) (((from >> 16) & 0xFF) * (1f - k) + ((to >> 16) & 0xFF) * k);
        int g = (int) (((from >> 8) & 0xFF) * (1f - k) + ((to >> 8) & 0xFF) * k);
        int b = (int) ((from & 0xFF) * (1f - k) + (to & 0xFF) * k);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
