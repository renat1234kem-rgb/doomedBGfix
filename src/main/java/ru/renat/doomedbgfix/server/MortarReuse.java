package ru.renat.doomedbgfix.server;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Set;

/**
 * Grinding herbs in the crafting grid keeps the pestle and mortar: the event fires before the grid is
 * consumed, so one extra mortar is added to the stack that is about to lose one.
 */
public final class MortarReuse {

    private static final Set<String> GRIND_OUTPUTS = Set.of("bittermoss_pulp", "feverbell_powder", "woundwort_paste");
    private static final ResourceLocation MORTAR = new ResourceLocation("doomedmatu", "pestle_mortar");

    @SubscribeEvent
    public void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        ItemStack crafted = event.getCrafting();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(crafted.getItem());
        if (!"doomedmatu".equals(id.getNamespace()) || !GRIND_OUTPUTS.contains(id.getPath())) return;
        Container grid = event.getInventory();
        Item mortar = BuiltInRegistries.ITEM.get(MORTAR);
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack stack = grid.getItem(i);
            if (!stack.isEmpty() && stack.getItem() == mortar) {
                stack.grow(1);
                return;
            }
        }
    }
}
