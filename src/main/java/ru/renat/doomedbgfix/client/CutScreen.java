package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.ClientSfx;
import net.mattlives.doomedmatu.client.screen.PainHand;
import net.mattlives.doomedmatu.registry.DoomedSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.cut.CutLayer;
import ru.renat.doomedbgfix.cut.CutMath;
import ru.renat.doomedbgfix.cut.LimbCut;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.Packets;

public final class CutScreen extends SurgeryScreen {

    private static final float CY = 352f;
    private static final float R = 160f;
    private static final float STROKE_SPAN = R * 2f * 1.3f;
    private static final float CONTACT_BAND = 46f;

    private final boolean saw;
    private final LimbCut server = new LimbCut();
    private final LimbCut predicted = new LimbCut();
    private float shown;
    private float lastX;
    private int lastDir;
    private int reversals;
    private float accum;
    private float contact;

    public CutScreen(Packets.OpenCut packet) {
        super(Component.translatable("doomedbgfix.cut.title"), packet.part(), packet.patientId(), packet.token(),
                packet.view(), packet.snapshot());
        this.saw = packet.tool() == 0;
        this.server.setLayers(packet.layers());
        this.predicted.setLayers(packet.layers());
        this.shown = this.server.position();
    }

    @Override protected PainHand.HandPose handPose() { return PainHand.HandPose.GRASP; }

    private float cutY() { return CY - R + 2f * R * shown; }

    private boolean onCutLine(float hx, float hy) {
        return Math.abs(hy - cutY()) <= CONTACT_BAND && Math.abs(hx - CX) <= R + 70f;
    }

    @Override
    protected float[] handDrawPos(float vmx, float vmy) {
        if (!holding) return null;
        return new float[]{Mth.clamp(vmx, CX - R, CX + R) + 190f, cutY() + 8f};
    }

    @Override
    protected boolean doMouseClicked(double hx, double hy, int button) {
        if (button != 0 || stopped || done || !onCutLine((float) hx, (float) hy)) return false;
        holding = true;
        lastX = (float) hx;
        lastDir = 0;
        return true;
    }

    @Override
    protected void sample(float hx, float hy) {
        if (!holding || stopped || done) return;
        float dx = hx - lastX;
        lastX = hx;
        boolean onLine = onCutLine(hx, hy);
        contact = onLine ? 1f : 0f;
        float distance = Math.abs(dx);
        if (!onLine || distance < 0.4f) return;
        int dir = dx > 0 ? 1 : -1;
        if (lastDir != 0 && dir != lastDir) reversals++;
        lastDir = dir;
        float work = distance / STROKE_SPAN * CutMath.WORK_PER_STROKE;
        accum += work;
        predicted.saw(work * 0.85f, new CutMath.Tissue(view.skin(), view.muscle(), view.bone() == 1, saw, 1f));
        if (System.currentTimeMillis() - lastSendMs >= SEND_INTERVAL_MS) flush();
    }

    @Override
    protected void flush() {
        if (accum > 0.0004f && !stopped && !done) {
            BGNetwork.toServer(new Packets.CutWork(token, part.ordinal(), accum, reversals, contact));
            lastSendMs = System.currentTimeMillis();
        }
        accum = 0f;
        reversals = 0;
    }

    void accept(Packets.CutState state) {
        if (state.token() != token || state.part() != part.ordinal() || state.patientId() != patientId) return;
        float before = server.total();
        if (state.view() != null) view = state.view();

        if (state.severed()) {
            done = true;
            holding = false;
            flashSuccess();
            ClientSfx.play(DoomedSounds.BONEHIT.get(), 0.6f, 0.6f);
            closeFinished();
            return;
        }
        if (!state.valid()) {
            stopped = true;
            holding = false;
            return;
        }

        server.setLayers(state.layers());
        predicted.setLayers(state.layers());
        float depth = server.position();
        long now = System.currentTimeMillis();
        if (server.total() > before + 1.0E-4f && now - lastSoundMs >= BGConfig.sawSoundCooldownMs()) {
            lastSoundMs = now;
            ClientSfx.play(DoomedSounds.SAW.get(), CutLayer.at(depth) == CutLayer.BONE ? 0.72f : 1.05f, 0.35f);
            if (patientId == -1) winceFlash(Math.min(0.35f, 0.08f + depth * 0.2f));
        }
    }

    @Override
    protected void renderDoomed(GuiGraphics gg, float hx, float hy, float partialTick) {
        if (holding) sample(hx, hy);
        float target = predicted.position();
        shown += (target - shown) * 0.30f;
        if (Math.abs(target - shown) < 0.002f) shown = target;

        backdrop(gg, 96);
        drawCrossSection(gg);
        drawSaw(gg, hx);

        float bleed = view.bleed();
        if (shown > 0.01f && bleed > 0.2f) {
            drawDrops(gg, Math.min(14, 1 + (int) (bleed / 7f)), 0.5f * R, Math.round(cutY()) + 4, 46, 3);
            int pool = Math.min(90, (int) (bleed * 1.2f));
            gg.fill((int) CX - pool, (int) (CY + R + 16), (int) CX + pool, (int) (CY + R + 20), 0xC06E0B0E);
        }

        CutLayer layer = CutLayer.at(shown);
        int y = (int) (CY + R);
        gg.drawCenteredString(this.font, Component.translatable(layer.key()).getString()
                + "   " + Math.round(shown * 100f) + "%", (int) CX, y + 30, layer == CutLayer.BONE ? 0xFFE0C060 : 0xFFDDDDDD);
        gg.drawCenteredString(this.font, vitals(), (int) CX, y + 44, 0xFFE08080);
        String tourniquet = view.blocked() ? "ok" : view.tourniquet() ? "bad" : "none";
        int color = view.blocked() ? 0xFF70C070 : view.tourniquet() ? 0xFFE0A030 : 0xFFE06060;
        gg.drawCenteredString(this.font, Component.translatable("doomedbgfix.cut.tq." + tourniquet), (int) CX, y + 58, color);
        if (view.bone() == 1) {
            float bp = predicted.done(CutLayer.BONE);
            gg.fill((int) CX - 100, y + 72, (int) CX + 100, y + 78, 0xFF3A2A2A);
            gg.fill((int) CX - 100, y + 72, (int) (CX - 100 + 200 * bp), y + 78, 0xFFD0C0A0);
            gg.drawCenteredString(this.font, Component.translatable("doomedbgfix.cut.fracture"), (int) CX, y + 82, 0xFFC0A080);
        }

        drawHints(gg, "doomedbgfix.cut.hint."
                + (layer == CutLayer.BONE ? "bone" : holding && contact < 0.5f ? "contact" : "saw"));
    }

    private void drawCrossSection(GuiGraphics gg) {
        float top = CY - R;
        for (int y = (int) top; y < CY + R; y++) {
            float off = (y + 0.5f - CY) / R;
            int half = (int) (R * Math.sqrt(Math.max(0f, 1f - off * off)));
            if (half <= 0) continue;
            gg.fill((int) CX - half - 2, y, (int) CX + half + 2, y + 1, 0xFF4A3A36);
            float f = (y - top) / (2f * R);
            CutLayer band = CutLayer.at(f);
            boolean open = predicted.done(band) > 0f && band.frac(f) <= predicted.done(band);
            gg.fill((int) CX - half, y, (int) CX + half, y + 1, open ? woundColor(f) : bandColor(f));
        }
    }

    private void drawSaw(GuiGraphics gg, float hx) {
        int sawY = Math.round(cutY());
        if (!holding) {
            for (int x = (int) (CX - R - 26); x < CX + R + 26; x += 10) gg.fill(x, sawY, x + 5, sawY + 1, 0x88D8D2C6);
            return;
        }
        int sawX = Math.round(Mth.clamp(hx, CX - R, CX + R));
        gg.fill(sawX - 130, sawY - 2, sawX + 180, sawY + 1, 0xFFD8D2C6);
        for (int x = sawX - 126; x < sawX + 176; x += 9) gg.fill(x, sawY + 1, x + 3, sawY + 3, 0xFFD8D2C6);
        gg.fill(sawX + 180, sawY - 6, sawX + 212, sawY + 7, 0xFF5A4632);
    }

    private int bandColor(float f) {
        if (f < CutLayer.SKIN.end || f >= 0.94f) return tint(0xC9, 0x8F, 0x6E, view.skin() / 100f);
        if (f < CutLayer.FAT.end || f >= 0.86f) return 0xFFE8D08A;
        if (f < CutLayer.MUSCLE.end || f >= CutLayer.EXIT.start) return tint(0x9E, 0x3B, 0x34, 0.45f + 0.55f * view.muscle() / 100f);
        return view.bone() == 1 ? 0xFFD8B8A8 : 0xFFE8E2D0;
    }

    private static int woundColor(float f) {
        return f >= CutLayer.BONE.start && f < CutLayer.BONE.end ? 0xFF6E3A32 : 0xFF5A1010;
    }

    private static int tint(int r, int g, int b, float k) {
        k = Mth.clamp(k, 0.25f, 1f);
        return 0xFF000000 | ((int) (r * k) << 16) | ((int) (g * k) << 8) | (int) (b * k);
    }
}
