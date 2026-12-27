package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.PatientSnapshot;
import net.mattlives.doomedmatu.client.ClientDoomedData;
import net.mattlives.doomedmatu.client.screen.AedScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AedScreen.class, remap = false)
public abstract class AedScreenMixin {

    @Shadow(remap = false) @Final
    private PatientSnapshot patient;

    @Inject(method = "fib", at = @At("RETURN"), cancellable = true, remap = false)
    private void bg$arrestIsShockable(CallbackInfoReturnable<Float> cir) {
        boolean arrest = this.patient != null ? this.patient.isInCardiacArrest() : ClientDoomedData.isInCardiacArrest();
        if (arrest && cir.getReturnValue() <= 0.0f) cir.setReturnValue(1.0f);
    }
}
