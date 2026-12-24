package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.registry.ChemFluids;

/** Syringes may hold the nicotine fluids (for the inhaler filler) and never an external medicine. */
@Mixin(value = FluidSyringeItem.class, remap = false)
public abstract class SyringeCompatMixin {

    @Inject(method = "canContain(Lnet/minecraftforge/fluids/FluidStack;)Z", at = @At("RETURN"), cancellable = true, remap = false)
    private static void bg$filter(FluidStack fluid, CallbackInfoReturnable<Boolean> cir) {
        if (ChemFluids.isTopical(fluid)) cir.setReturnValue(false);
        else if (ChemFluids.isNicotine(fluid) || (fluid != null && !fluid.isEmpty() && ChemFluids.isNicotineSolution(fluid.getFluid()))) {
            cir.setReturnValue(true);
        }
    }
}
