package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.item.BagItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.medicine.MedicineFilter;

@Mixin(value = BagItem.class, remap = false)
public abstract class MedkitFilterMixin {

    @Shadow(remap = false)
    @org.spongepowered.asm.mixin.Final
    private String tagRestriction;

    @Inject(method = "canHold", at = @At("RETURN"), cancellable = true, remap = false)
    private void bg$moreMedicine(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || stack.isEmpty() || stack.getItem() instanceof BagItem) return;
        if ("medical".equals(this.tagRestriction) && MedicineFilter.isMedical(stack)) cir.setReturnValue(true);
    }
}
