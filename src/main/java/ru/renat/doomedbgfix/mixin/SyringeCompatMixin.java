package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.registry.ChemFluids;

/** Syringes and the syringe filler tank may hold pure nicotine (it can only be used through an inhaler). */
@Mixin(value = FluidSyringeItem.class, remap = false)
public abstract class SyringeCompatMixin {

    @Inject(method = "canContain(Lnet/minecraftforge/fluids/FluidStack;)Z", at = @At("RETURN"), cancellable = true, remap = false)
    private static void bg$nicotineFits(FluidStack fluid, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && ChemFluids.isNicotine(fluid)) cir.setReturnValue(true);
    }
}
