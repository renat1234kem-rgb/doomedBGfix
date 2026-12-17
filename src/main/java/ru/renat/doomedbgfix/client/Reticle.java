package ru.renat.doomedbgfix.client;

import net.minecraft.client.gui.GuiGraphics;

public final class Reticle {

    private Reticle() {}

    public static void draw(GuiGraphics gg, int x, int y) {
        arm(gg, x - 8, y, x - 3, y + 1);
        arm(gg, x + 4, y, x + 9, y + 1);
        arm(gg, x, y - 8, x + 1, y - 3);
        arm(gg, x, y + 4, x + 1, y + 9);
        gg.fill(x, y, x + 1, y + 1, 0xFFFF5555);
    }

    private static void arm(GuiGraphics gg, int x0, int y0, int x1, int y1) {
        gg.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xB0000000);
        gg.fill(x0, y0, x1, y1, 0xFFFFFFFF);
    }
}
