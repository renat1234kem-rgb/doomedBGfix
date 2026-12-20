package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.block.entity.SyringeFillerBlockEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.registry.InhalerItem;

/** The syringe filler also fills inhalers. */
@Mixin(value = SyringeFillerBlockEntity.class, remap = false)
public abstract class SyringeFillerMixin {

    @Inject(method = "isRefillable(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true, remap = false)
    private static void bg$inhalers(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && stack.getItem() instanceof InhalerItem) cir.setReturnValue(true);
    }
}
