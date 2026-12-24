package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.item.SalineItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.bag.Bleach;
import ru.renat.doomedbgfix.registry.RingerBagItem;

/** Doomed asks "is this the saline item" with ItemStack.is(item); a Ringer's solution bag answers yes. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Shadow
    public abstract Item getItem();

    @Inject(method = "getMaxStackSize", at = @At("HEAD"), cancellable = true)
    private void bg$bleachStacks(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> cir) {
        if (Bleach.is((ItemStack) (Object) this)) cir.setReturnValue(Bleach.STACK);
    }

    @Inject(method = "is(Lnet/minecraft/world/item/Item;)Z", at = @At("RETURN"), cancellable = true)
    private void bg$ringerIsSaline(Item item, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && item instanceof SalineItem && !(item instanceof RingerBagItem)
                && this.getItem() instanceof RingerBagItem) {
            cir.setReturnValue(true);
        }
    }
}
