package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.network.DoomedNetwork;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.renat.doomedbgfix.server.AutoPump;

@Mixin(value = DoomedNetwork.class, remap = false)
public abstract class PumpSyncMixin {

    @Redirect(method = "syncTo", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/mattlives/doomedmatu/capability/DoomedData;getHeartRate()F", remap = false))
    private static float bg$pumpedHeartRate(DoomedData data) {
        return AutoPump.isPumping(data) ? 100.0f : data.getHeartRate();
    }

    @Redirect(method = "syncTo", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/mattlives/doomedmatu/capability/DoomedData;isInCardiacArrest()Z", remap = false))
    private static boolean bg$pumpedRhythm(DoomedData data) {
        return !AutoPump.isPumping(data) && data.isInCardiacArrest();
    }
}
