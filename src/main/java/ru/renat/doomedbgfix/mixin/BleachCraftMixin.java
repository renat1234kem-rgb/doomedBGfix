package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.crafting.CraftingEngine;
import net.mattlives.doomedmatu.crafting.Recipe;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.renat.doomedbgfix.bag.Bleach;

/** Doomed's own crafting takes liquid out of one bottle of a stack, not out of all of them. */
@Mixin(value = CraftingEngine.class, remap = false)
public abstract class BleachCraftMixin {

    @Shadow(remap = false)
    private static void consume(Recipe.Ingredient ingredient, ItemStack stack) {
        throw new AssertionError();
    }

    @Redirect(method = "tryCraft", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/mattlives/doomedmatu/crafting/CraftingEngine;consume(Lnet/mattlives/doomedmatu/crafting/Recipe$Ingredient;Lnet/minecraft/world/item/ItemStack;)V"))
    private static void bg$oneBottle(Recipe.Ingredient ingredient, ItemStack stack, Recipe recipe, ServerPlayer player, DoomedData data) {
        ItemStack rest = ingredient.isLiquid() ? Bleach.detach(stack) : ItemStack.EMPTY;
        consume(ingredient, stack);
        Bleach.giveBack(player, rest);
    }
}
