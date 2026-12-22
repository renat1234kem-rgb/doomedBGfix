package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.PainHandler;
import net.mattlives.doomedmatu.body.RagdollManager;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = PainHandler.class, remap = false)
public abstract class MovementPainMixin {

    @Redirect(method = "tick", remap = false,
            at = @At(value = "INVOKE", target = "Ljava/lang/Math;hypot(DD)D", remap = false))
    private static double bg$noPainWithoutWalking(double x, double z, ServerPlayer sp, DoomedData data) {
        if (sp.isPassenger() || sp.isVisuallyCrawling() || data.isDowned() || RagdollManager.isRagdolling(sp)) {
            return 0.0;
        }
        return Math.hypot(x, z);
    }
}
