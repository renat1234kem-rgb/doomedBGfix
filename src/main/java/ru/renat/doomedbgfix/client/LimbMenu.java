package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.TreatmentService;
import net.mattlives.doomedmatu.client.ClientDoomedData;
import net.mattlives.doomedmatu.client.screen.DirectPressureScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import ru.renat.doomedbgfix.registry.SprayerItem;

import java.util.ArrayList;
import java.util.List;

public final class LimbMenu {

    public enum Action { REMOVE_TOURNIQUET, REMOVE_SPLINT, REDUCE, ARROW, SHRAPNEL, PRESSURE, SPRAY }

    public record Entry(Action action, String key, boolean enabled) {}

    private static final int ROW = 13;
    private static final int PAD = 4;

    public final BodyPart part;
    public final List<Entry> entries;
    private final int x;
    private final int y;
    private final int w;
    private final int h;

    private LimbMenu(BodyPart part, List<Entry> entries, int x, int y, int w, int h) {
        this.part = part;
        this.entries = entries;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public static List<Entry> entriesFor(BodyPart part, boolean spinal) {
        List<Entry> list = new ArrayList<>();
        if (ClientDoomedData.isLimbDismembered(part)) return list;
        if (ClientDoomedData.isLimbTourniqueted(part)) list.add(new Entry(Action.REMOVE_TOURNIQUET, "doomedbgfix.menu.remove_tourniquet", true));
        if (ClientDoomedData.isLimbSplinted(part)) list.add(new Entry(Action.REMOVE_SPLINT, "doomedbgfix.menu.remove_splint", true));
        if (ClientDoomedData.isLimbDislocated(part) && !spinal) list.add(new Entry(Action.REDUCE, "doomedbgfix.menu.reduce", true));
        if (ClientDoomedData.hasLimbArrow(part)) list.add(new Entry(Action.ARROW, "doomedbgfix.menu.arrow", true));
        if (ClientDoomedData.getLimbShrapnel(part) > 0) {
            boolean ok = TreatmentService.canRemoveShrapnelAtPain(ClientDoomedData.getLimbPain(part));
            list.add(new Entry(Action.SHRAPNEL, ok ? "doomedbgfix.menu.shrapnel" : "doomedbgfix.menu.shrapnel_painful", ok));
        }
        if (ClientDoomedData.getLimbBleed(part) > 0.0f) {
            boolean ok = !DirectPressureScreen.bleedBlocked(part);
            list.add(new Entry(Action.PRESSURE, ok ? "doomedbgfix.menu.pressure" : "doomedbgfix.menu.pressure_blocked", ok));
        }
        var player = Minecraft.getInstance().player;
        if (player != null && player.getMainHandItem().getItem() instanceof SprayerItem
                && !SprayerItem.contents(player.getMainHandItem()).isEmpty()) {
            list.add(new Entry(Action.SPRAY, "doomedbgfix.menu.spray", true));
        }
        return list;
    }

    public static LimbMenu open(BodyPart part, List<Entry> entries, double hx, double hy, int screenW, int screenH) {
        Font font = Minecraft.getInstance().font;
        int width = 0;
        for (Entry e : entries) width = Math.max(width, font.width(Component.translatable(e.key())));
        width += PAD * 2;
        int height = entries.size() * ROW + PAD * 2;
        int px = Math.max(18, Math.min((int) hx + 6, screenW - 18 - width));
        int py = Math.max(18, Math.min((int) hy, screenH - 18 - height));
        return new LimbMenu(part, entries, px, py, width, height);
    }

    public boolean contains(double hx, double hy) {
        return hx >= x && hx < x + w && hy >= y && hy < y + h;
    }

    public Entry at(double hx, double hy) {
        if (!contains(hx, hy)) return null;
        int index = (int) ((hy - y - PAD) / ROW);
        return index >= 0 && index < entries.size() ? entries.get(index) : null;
    }

    public void render(GuiGraphics g, double hx, double hy) {
        Font font = Minecraft.getInstance().font;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF3A5A40);
        g.fill(x, y, x + w, y + h, 0xF0101820);
        Entry hovered = at(hx, hy);
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            int ey = y + PAD + i * ROW;
            if (e == hovered && e.enabled()) g.fill(x + 1, ey - 1, x + w - 1, ey + ROW - 2, 0xFF2A4A34);
            g.drawString(font, Component.translatable(e.key()), x + PAD, ey + 1, e.enabled() ? 0xFFE6F0E6 : 0xFF7A857A, false);
        }
    }
}
