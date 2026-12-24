package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.item.ItemInfo;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.bag.Bleach;

@Mixin(value = ItemInfo.class, remap = false)
public abstract class BleachCapacityMixin {

    @Inject(method = "capacity", at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$oneLitre(ItemStack stack, CallbackInfoReturnable<Float> cir) {
        if (Bleach.is(stack)) cir.setReturnValue((float) Bleach.CAPACITY);
    }
}
