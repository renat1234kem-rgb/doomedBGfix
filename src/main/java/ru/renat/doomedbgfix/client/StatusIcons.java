package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.client.screen.DoomedUiTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.net.Packets;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Small icons beside the blood bar of the health panel for the add-on's effects that are running now. */
public final class StatusIcons {

    private static final ResourceLocation ICONS = new ResourceLocation(DoomedBGFix.MODID, "textures/gui/status.png");
    private static final int W = 7;
    private static final int H = 9;
    private static final int SHEET_W = W * 4;
    private static final int STEP = 11;
    /** The server refreshes twice a second; without news for this long the effect is over. */
    private static final long STALE_MS = 2500L;
    private static final int BLINK_BELOW_TICKS = 200;

    /** ticksLeft is negative for effects without a timer. */
    private record Icon(int index, int ticksLeft, List<Component> tip) {}

    private static Packets.Status status;
    private static long receivedAt;

    private StatusIcons() {}

    public static void accept(Packets.Status packet) {
        status = packet;
        receivedAt = System.currentTimeMillis();
    }

    public static void render(GuiGraphics g, Font font, double mx, double my) {
        long now = System.currentTimeMillis();
        if (status == null || now - receivedAt > STALE_MS) return;
        // beside the blood bar of either panel layout
        boolean wide = DoomedUiTheme.diagnostic();
        int x = wide ? 130 : 22;
        int y = wide ? 75 : 28;
        Icon hovered = null;
        int hoveredY = 0;
        for (Icon icon : icons()) {
            boolean ending = icon.ticksLeft() >= 0 && icon.ticksLeft() < BLINK_BELOW_TICKS;
            if (!ending || now / 300L % 2L == 0L) g.blit(ICONS, x, y, (float) (icon.index() * W), 0f, W, H, SHEET_W, H);
            if (mx >= x && mx < x + W && my >= y && my < y + H) {
                hovered = icon;
                hoveredY = y;
            }
            y += STEP;
        }
        if (hovered != null) tooltip(g, font, hovered.tip(), x + W + 5, hoveredY);
    }

    private static List<Icon> icons() {
        List<Icon> list = new ArrayList<>();
        if (status.ringerTicks() > 0) {
            list.add(timed(0, status.ringerTicks(), "doomedbgfix.status.ringer"));
        }
        List<Component> numb = new ArrayList<>();
        float total = 0f;
        for (BodyPart part : BodyPart.VALUES) {
            float ml = status.numb()[part.ordinal()];
            if (ml <= 0f) continue;
            total += ml;
            numb.add(Component.literal("  " + part.displayName() + ": " + amount(ml)));
        }
        if (total > 0f) {
            numb.add(0, Component.translatable("doomedbgfix.status.numb", amount(total), amount(BGConfig.sedativeOverdoseMl())));
            list.add(new Icon(1, -1, numb));
        }
        if (status.pillTicks() > 0) {
            list.add(timed(2, status.pillTicks(), "doomedbgfix.status.pill"));
        }
        if (status.redox()) {
            list.add(new Icon(3, -1, List.of(Component.translatable("doomedbgfix.status.redox"))));
        }
        return list;
    }

    private static Icon timed(int index, int ticks, String key) {
        int seconds = ticks / 20;
        String left = String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
        return new Icon(index, ticks, List.of(Component.translatable(key, left)));
    }

    private static String amount(float ml) {
        return String.format(Locale.ROOT, "%.1f", ml);
    }

    private static void tooltip(GuiGraphics g, Font font, List<Component> lines, int x, int y) {
        int width = 0;
        for (Component line : lines) width = Math.max(width, font.width(line));
        g.pose().pushPose();
        g.pose().translate(0f, 0f, 400f);
        g.fill(x - 3, y - 3, x + width + 3, y + lines.size() * 10 + 1, 0xFF3A5A40);
        g.fill(x - 2, y - 2, x + width + 2, y + lines.size() * 10, 0xF0101820);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), x, y + i * 10, 0xFFE6F0E6, false);
        g.pose().popPose();
    }
}
