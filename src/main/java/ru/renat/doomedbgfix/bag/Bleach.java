package ru.renat.doomedbgfix.bag;

import net.mattlives.doomedmatu.item.LiquidContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** A bleach bottle holds 1 litre, stacks to 8 and is used up by the millilitre. */
public final class Bleach {

    public static final int CAPACITY = 1000;
    public static final int STACK = 8;
    public static final int STERILIZE_ML = 200;
    private static final ResourceLocation ID = new ResourceLocation("doomedmatu", "bleach");

    private Bleach() {}

    public static boolean is(ItemStack stack) {
        return !stack.isEmpty() && ID.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    public static float ml(ItemStack bottle) {
        return LiquidContainer.isPristine(bottle) ? CAPACITY : LiquidContainer.currentTotal(bottle);
    }

    /** Leaves one bottle in {@code held} and returns the others, so that only one is poured from. */
    public static ItemStack detach(ItemStack held) {
        if (!is(held) || held.getCount() <= 1) return ItemStack.EMPTY;
        ItemStack rest = held.copy();
        rest.setCount(held.getCount() - 1);
        held.setCount(1);
        return rest;
    }

    public static void giveBack(Player player, ItemStack rest) {
        if (!rest.isEmpty() && !player.getInventory().add(rest)) player.drop(rest, false);
    }

    public static float total(Player player) {
        float sum = 0.0f;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (is(stack)) sum += ml(stack) * stack.getCount();
        }
        return sum;
    }

    /** Takes {@code amount} mL out of the bottles in the inventory, one bottle after another. */
    public static void take(Player player, float amount) {
        for (int i = 0; amount > 0.01f && i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!is(stack) || ml(stack) <= 0.0f) continue;
            ItemStack rest = detach(stack);
            if (LiquidContainer.isPristine(stack)) LiquidContainer.addLiquid(stack, "bleach", CAPACITY);
            float used = Math.min(amount, ml(stack));
            LiquidContainer.drain(stack, used);
            amount -= used;
            giveBack(player, rest);
            if (!rest.isEmpty() && amount > 0.01f) i = -1;
        }
    }
}
