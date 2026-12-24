package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.item.LiquidContainer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.bag.Bleach;

/** Disinfecting a wound with a stack of bottles pours from one of them. */
@Mixin(value = LiquidContainer.class, remap = false)
public abstract class BleachPourMixin {

    @Unique
    private static ItemStack bg$rest;

    @Inject(method = "applyToWound", at = @At("HEAD"), remap = false)
    private static void bg$split(ItemStack stack, ServerPlayer player, DoomedData data, BodyPart part,
                                 CallbackInfoReturnable<LiquidContainer.HealthUseResult> cir) {
        bg$rest = Bleach.detach(stack);
    }

    @Inject(method = "applyToWound", at = @At("RETURN"), remap = false)
    private static void bg$join(ItemStack stack, ServerPlayer player, DoomedData data, BodyPart part,
                                CallbackInfoReturnable<LiquidContainer.HealthUseResult> cir) {
        Bleach.giveBack(player, bg$rest);
        bg$rest = ItemStack.EMPTY;
    }
}
