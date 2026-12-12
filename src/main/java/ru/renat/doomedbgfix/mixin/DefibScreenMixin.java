package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.PatientSnapshot;
import net.mattlives.doomedmatu.client.screen.DefibScreen;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.renat.doomedbgfix.client.DefibLive;
import ru.renat.doomedbgfix.client.EcgRenderer;
import ru.renat.doomedbgfix.client.PatientHolder;

@Mixin(value = DefibScreen.class, remap = false)
public abstract class DefibScreenMixin implements PatientHolder {

    @Shadow(remap = false) @Final @Mutable
    private PatientSnapshot patient;

    @Shadow(remap = false) @Final
    private int patientId;

    @Override
    public void bg$setPatient(PatientSnapshot snapshot) {
        this.patient = snapshot;
    }

    @Inject(method = "renderDoomed", at = @At("HEAD"), remap = false)
    private void bg$pollPatient(GuiGraphics gg, float hx, float hy, float partialTick, CallbackInfo ci) {
        if (this.patient != null) DefibLive.poll(this.patientId);
    }

    @Inject(method = "drawEcg", at = @At("HEAD"), cancellable = true, remap = false)
    private void bg$drawEcg(GuiGraphics gg, int x0, int baseY, int w, int amp, boolean arrest, float fib, float hr,
                            long now, CallbackInfo ci) {
        EcgRenderer.draw(gg, x0, baseY, w, amp, arrest, fib, hr, now);
        ci.cancel();
    }
}
