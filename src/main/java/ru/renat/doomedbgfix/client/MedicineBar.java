package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.screen.DoomedUiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.medicine.MedicineFilter;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.Packets;

import java.util.ArrayList;
import java.util.List;

public final class MedicineBar {

    private static final int CELL = 20;
    private static final int ARROW = 10;
    private static final long SCAN_MS = 400L;

    private record Source(ItemStack stack, int invSlot, int bagSlot, int nestedSlot) {}

    private final List<Source> items = new ArrayList<>();
    private int scroll;
    private long lastScan;

    private static int slots() {
        return BGConfig.medicineBarSlots();
    }

    private int originX(int screenW) {
        int x = DoomedUiTheme.diagnostic() ? BGConfig.medicineBarDiagnosticX() : BGConfig.medicineBarX();
        return x >= 0 ? x : screenW + x;
    }

    private int originY(int screenH) {
        int y = DoomedUiTheme.diagnostic() ? BGConfig.medicineBarDiagnosticY() : BGConfig.medicineBarY();
        return y >= 0 ? y : screenH + y;
    }

    private void refresh(LocalPlayer player) {
        long now = System.currentTimeMillis();
        if (now - lastScan < SCAN_MS) return;
        lastScan = now;
        items.clear();
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack stack = inv.items.get(i);
            if (stack.isEmpty()) continue;
            if (MedicineFilter.isMedical(stack)) {
                items.add(new Source(stack, i, -1, -1));
                continue;
            }
            final int bag = i;
            stack.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
                for (int s = 0; s < handler.getSlots(); s++) {
                    ItemStack inside = handler.getStackInSlot(s);
                    if (MedicineFilter.isMedical(inside)) items.add(new Source(inside.copy(), -1, bag, s));
                }
            });
        }
        scroll = Math.max(0, Math.min(scroll, Math.max(0, items.size() - slots())));
    }

    public void render(GuiGraphics g, int screenW, int screenH, double hx, double hy) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        refresh(player);

        Font font = mc.font;
        int x = originX(screenW);
        int y = originY(screenH);
        int width = ARROW * 2 + slots() * CELL;
        g.fill(x - 1, y - 1, x + width + 1, y + CELL + 1, 0xFF3A5A40);
        g.fill(x, y, x + width, y + CELL, 0xE0101820);
        g.drawString(font, "<", x + 3, y + 6, scroll > 0 ? 0xFFE6F0E6 : 0xFF555F55, false);
        g.drawString(font, ">", x + width - ARROW + 3, y + 6, scroll + slots() < items.size() ? 0xFFE6F0E6 : 0xFF555F55, false);

        ItemStack held = player.getMainHandItem();
        Source hovered = null;
        for (int i = 0; i < slots(); i++) {
            int idx = scroll + i;
            int cx = x + ARROW + i * CELL;
            if (idx >= items.size()) break;
            Source src = items.get(idx);
            boolean isHover = hx >= cx && hx < cx + CELL && hy >= y && hy < y + CELL;
            if (isHover) {
                hovered = src;
                g.fill(cx, y, cx + CELL, y + CELL, 0xFF2A4A34);
            } else if (ItemStack.isSameItemSameTags(src.stack(), held) && src.invSlot() == player.getInventory().selected) {
                g.fill(cx, y, cx + CELL, y + CELL, 0xFF4A5A2A);
            }
            g.renderItem(src.stack(), cx + 2, y + 2);
            g.renderItemDecorations(font, src.stack(), cx + 2, y + 2);
        }
        if (items.isEmpty()) {
            g.drawString(font, Component.translatable("doomedbgfix.medbar.empty"), x + ARROW + 4, y + 6, 0xFF7A857A, false);
        }
        if (hovered != null) {
            Component name = hovered.bagSlot() >= 0
                    ? Component.translatable("doomedbgfix.medbar.in_bag", hovered.stack().getHoverName())
                    : hovered.stack().getHoverName();
            g.drawString(font, name, x, y + CELL + 3, 0xFFE6F0E6, false);
        }
    }

    public boolean click(double hx, double hy, int screenW, int screenH) {
        int x = originX(screenW);
        int y = originY(screenH);
        int width = ARROW * 2 + slots() * CELL;
        if (hx < x || hx >= x + width || hy < y || hy >= y + CELL) return false;

        if (hx < x + ARROW) {
            scroll = Math.max(0, scroll - 1);
            return true;
        }
        if (hx >= x + width - ARROW) {
            scroll = Math.min(Math.max(0, items.size() - slots()), scroll + 1);
            return true;
        }
        int idx = scroll + (int) ((hx - x - ARROW) / CELL);
        if (idx < 0 || idx >= items.size()) return true;
        take(items.get(idx));
        lastScan = 0L;
        return true;
    }

    private void take(Source src) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || mc.getConnection() == null) return;
        Inventory inv = player.getInventory();

        if (src.bagSlot() >= 0) {
            if (src.bagSlot() == inv.selected) {
                player.displayClientMessage(Component.translatable("doomedbgfix.medbar.bag_in_hand"), true);
                return;
            }
            BGNetwork.toServer(new Packets.TakeFromBag(src.bagSlot(), src.nestedSlot()));
            return;
        }
        int slot = src.invSlot();
        if (slot < 9) {
            inv.selected = slot;
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
        } else {
            mc.gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, slot, inv.selected, ClickType.SWAP, player);
        }
    }
}
