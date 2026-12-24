package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.Consumption;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.bag.Bleach;

/** Drinking from a stack of bottles takes only from one of them. */
@Mixin(value = Consumption.class, remap = false)
public abstract class BleachDrinkMixin {

    @Unique
    private static ItemStack bg$rest;

    @Inject(method = "drinkContainer", at = @At("HEAD"), remap = false)
    private static void bg$split(ServerPlayer sp, DoomedData data, ItemStack stack, float amount, CallbackInfoReturnable<Float> cir) {
        bg$rest = Bleach.detach(stack);
    }

    @Inject(method = "drinkContainer", at = @At("RETURN"), remap = false)
    private static void bg$join(ServerPlayer sp, DoomedData data, ItemStack stack, float amount, CallbackInfoReturnable<Float> cir) {
        Bleach.giveBack(sp, bg$rest);
        bg$rest = ItemStack.EMPTY;
    }
}
