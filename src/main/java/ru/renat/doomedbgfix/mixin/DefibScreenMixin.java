package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.client.screen.DefibScreen;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.renat.doomedbgfix.client.ChargeSound;
import ru.renat.doomedbgfix.client.EcgRenderer;

@Mixin(value = DefibScreen.class, remap = false)
public abstract class DefibScreenMixin {

    @Shadow(remap = false)
    private boolean charging;

    @Unique
    private boolean bg$wasCharging;

    @Inject(method = "renderDoomed", at = @At("HEAD"), remap = false)
    private void bg$stopChargeSound(GuiGraphics gg, float hx, float hy, float partialTick, CallbackInfo ci) {
        if (!this.charging && this.bg$wasCharging) ChargeSound.stop();
        this.bg$wasCharging = this.charging;
    }

    @Inject(method = "drawEcg", at = @At("HEAD"), cancellable = true, remap = false)
    private void bg$drawEcg(GuiGraphics gg, int x0, int baseY, int w, int amp, boolean arrest, float fib, float hr,
                            long now, CallbackInfo ci) {
        EcgRenderer.draw(gg, x0, baseY, w, amp, arrest, fib, hr, now);
        ci.cancel();
    }
}
