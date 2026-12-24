package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.fluid.ChemistryFluidData;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.registry.ChemFluids;

/** Nothing grows in chlorhexidine: it can carry chemical dirt, never microbes. */
@Mixin(value = ChemistryFluidData.class, remap = false)
public abstract class SterileAntisepticMixin {

    @Inject(method = "set", at = @At("RETURN"), remap = false)
    private static void bg$noMicrobes(FluidStack stack, int chemical, int microbial, CallbackInfoReturnable<FluidStack> cir) {
        if (stack != null && !stack.isEmpty() && stack.hasTag() && ChemFluids.isChlorhexidine(stack.getFluid())) {
            stack.getTag().remove("MicrobialLoad");
        }
    }
}
