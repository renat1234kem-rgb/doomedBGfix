package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.PatientSnapshot;
import net.mattlives.doomedmatu.client.screen.DoomedScreen;
import net.mattlives.doomedmatu.client.screen.HealthPanelBackdrop;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.Packets;

import java.util.Locale;

/** What the amputation and the eye surgery screens share: backdrop, mouse handling, blood and closing. */
abstract class SurgeryScreen extends DoomedScreen {

    protected static final float CX = 640f;
    protected static final long SEND_INTERVAL_MS = 100L;

    protected final BodyPart part;
    protected final int patientId;
    protected final long token;
    private final PatientSnapshot snapshot;
    private final long snapshotAtMs = System.currentTimeMillis();

    protected Packets.LimbView view;
    protected boolean holding;
    protected boolean stopped;
    protected boolean done;
    protected long lastSendMs;
    protected long lastSoundMs;

    protected SurgeryScreen(Component title, int part, int patientId, long token,
                            Packets.LimbView view, PatientSnapshot snapshot) {
        super(title);
        this.part = BodyPart.VALUES[Mth.clamp(part, 0, BodyPart.VALUES.length - 1)];
        this.patientId = patientId;
        this.token = token;
        this.view = view;
        this.snapshot = snapshot;
    }

    @Override protected int virtualW() { return 1280; }
    @Override protected int virtualH() { return 720; }

    protected abstract void sample(float hx, float hy);

    protected abstract void flush();

    @Override
    protected boolean doMouseDragged(double hx, double hy, int button, double dx, double dy) {
        if (button != 0 || !holding) return false;
        sample((float) hx, (float) hy);
        return true;
    }

    @Override
    protected boolean doMouseReleased(double hx, double hy, int button) {
        if (button != 0) return false;
        holding = false;
        flush();
        return true;
    }

    protected final void backdrop(GuiGraphics gg, int titleY) {
        if (patientId == -1 || snapshot == null) {
            HealthPanelBackdrop.render(gg, this.font);
        } else {
            HealthPanelBackdrop.render(gg, this.font, snapshot, patientId, snapshotAtMs);
        }
        gg.drawCenteredString(this.font, this.title.getString() + " - " + part.displayName(), (int) CX, titleY, 0xFFFFFF);
    }

    protected final void drawDrops(GuiGraphics gg, int count, float spread, int top, int fall, int length) {
        long t = System.currentTimeMillis() / 90L;
        for (int i = 0; i < count; i++) {
            int x = (int) CX + (int) (Math.sin(i * 12.9898 + t * 0.05) * spread);
            int y = top + (int) ((t + i * 7L) % fall);
            gg.fill(x, y, x + 2, y + length, 0xC08A0F12);
        }
    }

    protected final String vitals() {
        return Component.translatable("doomedbgfix.cut.vitals",
                String.format(Locale.ROOT, "%.2f", view.bleedRate()),
                String.format(Locale.ROOT, "%.2f", view.blood()),
                Math.round(view.pain())).getString();
    }

    protected final void drawHints(GuiGraphics gg, String hintKey) {
        gg.drawCenteredString(this.font, Component.translatable(stopped ? "doomedbgfix.cut.hint.paused" : hintKey),
                (int) CX, 636, 0xFFFFE0A0);
        gg.drawCenteredString(this.font, Component.translatable("doomedbgfix.cut.hint.esc"), (int) CX, 652, 0xFFB0B0B0);
    }

    /** The server finished the operation: close without sending a stop. */
    protected final void closeFinished() {
        SurgeryClient.clear(this);
        if (this.minecraft != null) {
            this.minecraft.setScreen(null);
        } else {
            super.onClose();
        }
    }

    @Override
    public void onClose() {
        if (!done && token != 0L) BGNetwork.toServer(new Packets.CutStop(token));
        SurgeryClient.clear(this);
        super.onClose();
    }
}
