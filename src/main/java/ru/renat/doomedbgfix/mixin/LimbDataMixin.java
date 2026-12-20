package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.LimbData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.renat.doomedbgfix.server.NumbLimb;

/** A limb under the local sedative never gets any pain: every increase is swallowed and remembered. */
@Mixin(value = LimbData.class, remap = false)
public abstract class LimbDataMixin implements NumbLimb {

    @Shadow(remap = false)
    private float pain;

    @Unique
    private float bg$numb;
    @Unique
    private float bg$debt;

    @Inject(method = "setPain(F)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void bg$noPainWhileNumb(float value, CallbackInfo ci) {
        if (this.bg$numb <= 0.0f) return;
        if (value > this.pain) this.bg$debt += value - this.pain;
        this.pain = 0.0f;
        ci.cancel();
    }

    @Override
    public float bg$numb() {
        return this.bg$numb;
    }

    @Override
    public void bg$setNumb(float ml) {
        this.bg$numb = Math.max(0.0f, ml);
        if (this.bg$numb > 0.0f) this.pain = 0.0f;
    }

    @Override
    public float bg$takeDebt() {
        float d = this.bg$debt;
        this.bg$debt = 0.0f;
        return d;
    }
}
