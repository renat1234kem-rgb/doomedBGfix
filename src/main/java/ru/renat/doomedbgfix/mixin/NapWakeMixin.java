package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.EnergyHandler;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.server.SleepAid;

@Mixin(value = EnergyHandler.class, remap = false)
public abstract class NapWakeMixin {

    @Redirect(method = "shouldWake", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/mattlives/doomedmatu/capability/DoomedData;getPain()F", remap = false))
    private static float bg$pillIgnoresPain(DoomedData data, ServerPlayer sp, DoomedData d, boolean comfort) {
        return SleepAid.active(sp) ? 0.0f : data.getPain();
    }

    /** A nap restores energy only once the player has fully passed out. */
    @Redirect(method = "tick", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/mattlives/doomedmatu/capability/DoomedData;addEnergy(F)V", remap = false))
    private static void bg$noRestWhileDozingOff(DoomedData data, float amount, ServerPlayer sp, DoomedData d) {
        if (amount > 0.0f && data.isNapping() && !sp.isSleeping() && data.getConsciousness() > 10.5f) return;
        data.addEnergy(amount);
    }

    @Inject(method = "shouldWake", at = @At("RETURN"), remap = false)
    private static void bg$sayWhy(ServerPlayer sp, DoomedData data, boolean comfort, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) return;
        Component why;
        if (data.getEnergy() >= (comfort ? 90.0f : 75.0f)) {
            why = Component.translatable("doomedbgfix.nap.rested", Math.round(data.getEnergy()));
        } else if (data.getPain() > 40.0f && !SleepAid.active(sp)) {
            why = Component.translatable("doomedbgfix.nap.pain", Math.round(data.getPain()));
        } else {
            why = Component.translatable("doomedbgfix.nap.disturbed");
        }
        sp.displayClientMessage(why, true);
    }
}
