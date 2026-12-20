package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.registry.DoomedFluids;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.registry.ChemFluids;

/** Ethylredoxrazine is injected through Doomed's syringe flow, so Doomed must see it as an injectable drug fluid. */
@Mixin(value = DoomedFluids.class, remap = false)
public abstract class FluidCompatMixin {

    @Inject(method = "drugFor(Lnet/minecraft/world/level/material/Fluid;)Lnet/mattlives/doomedmatu/body/DrugType;",
            at = @At("RETURN"), cancellable = true, remap = false)
    private static void bg$redoxIsInjectable(Fluid fluid, CallbackInfoReturnable<DrugType> cir) {
        if (cir.getReturnValue() == null && ChemFluids.isRedox(fluid)) {
            cir.setReturnValue(DrugType.RINGERSOLUTION);
        }
    }
}
