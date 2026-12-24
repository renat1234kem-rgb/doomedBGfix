package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.fluid.Solution;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.registry.ChemFluids;

/** A mixed solution with an external medicine in it cannot be injected either. */
@Mixin(value = Solution.class, remap = false)
public abstract class SolutionMixin {

    @Inject(method = "isInjectable", at = @At("RETURN"), cancellable = true, remap = false)
    private static void bg$noTopical(FluidStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && Solution.components(stack).stream().anyMatch(c -> ChemFluids.isTopical(c.fluid()))) {
            cir.setReturnValue(false);
        }
    }
}
