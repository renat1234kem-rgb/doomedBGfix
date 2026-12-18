package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.PatientSnapshot;
import net.mattlives.doomedmatu.client.ClientDoomedData;
import net.mattlives.doomedmatu.client.screen.AedScreen;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.client.DefibLive;
import ru.renat.doomedbgfix.client.PatientHolder;

@Mixin(value = AedScreen.class, remap = false)
public abstract class AedScreenMixin implements PatientHolder {

    @Shadow(remap = false) @Final @Mutable
    private PatientSnapshot patient;

    @Shadow(remap = false) @Final
    private int patientId;

    @Shadow(remap = false) @Final @Mutable
    private long snapshotAtMs;

    @Override
    public void bg$setPatient(PatientSnapshot snapshot) {
        this.patient = snapshot;
        this.snapshotAtMs = System.currentTimeMillis();
    }

    @Inject(method = "renderDoomed", at = @At("HEAD"), remap = false)
    private void bg$pollPatient(GuiGraphics gg, float hx, float hy, float partialTick, CallbackInfo ci) {
        if (this.patient != null) DefibLive.poll(this.patientId);
    }

    @Inject(method = "fib", at = @At("RETURN"), cancellable = true, remap = false)
    private void bg$arrestIsShockable(CallbackInfoReturnable<Float> cir) {
        boolean arrest = this.patient != null ? this.patient.isInCardiacArrest() : ClientDoomedData.isInCardiacArrest();
        if (arrest && cir.getReturnValue() <= 0.0f) cir.setReturnValue(1.0f);
    }
}
