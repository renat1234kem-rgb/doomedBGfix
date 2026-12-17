package ru.renat.doomedbgfix.medicine;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

public final class BagTake {

    private BagTake() {}

    public static void take(ServerPlayer player, int bagSlot, int nestedSlot) {
        Inventory inv = player.getInventory();
        if (bagSlot < 0 || bagSlot >= inv.items.size() || bagSlot == inv.selected) return;
        ItemStack bag = inv.items.get(bagSlot);
        if (bag.isEmpty()) return;

        bag.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            if (nestedSlot < 0 || nestedSlot >= handler.getSlots()) return;
            ItemStack inside = handler.getStackInSlot(nestedSlot);
            if (!MedicineFilter.isMedical(inside)) return;
            ItemStack taken = handler.extractItem(nestedSlot, inside.getCount(), false);
            if (taken.isEmpty()) return;

            ItemStack old = player.getMainHandItem();
            player.setItemInHand(InteractionHand.MAIN_HAND, taken);
            if (!old.isEmpty() && !inv.add(old)) player.drop(old, false);
            player.inventoryMenu.broadcastChanges();
        });
    }
}
