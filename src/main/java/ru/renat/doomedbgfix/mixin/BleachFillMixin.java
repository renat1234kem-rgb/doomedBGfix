package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.item.DrinkItem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.bag.Bleach;

@Mixin(value = DrinkItem.class, remap = false)
public abstract class BleachFillMixin {

    @Shadow(remap = false)
    @Final
    private String defaultLiquid;

    @Inject(method = "defaultMl", at = @At("HEAD"), cancellable = true, remap = false)
    private void bg$oneLitre(CallbackInfoReturnable<Float> cir) {
        if ("bleach".equals(defaultLiquid)) cir.setReturnValue((float) Bleach.CAPACITY);
    }
}
