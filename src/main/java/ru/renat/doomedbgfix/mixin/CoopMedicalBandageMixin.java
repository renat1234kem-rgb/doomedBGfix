package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.CoopMedical;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.bandage.BandageRework;

@Mixin(value = CoopMedical.class, remap = false)
public abstract class CoopMedicalBandageMixin {

    @Inject(method = "handleBandageProgress", at = @At("HEAD"), remap = false)
    private static void bg$bandageBefore(ServerPlayer healer, ServerPlayer patient, BodyPart part,
                                         float targetProgress, boolean terminal, long token, int sequence,
                                         CallbackInfoReturnable<CoopMedical.BandageProgressResult> cir) {
        BandageRework.before(healer, patient, part);
    }

    @Inject(method = "handleBandageProgress", at = @At("RETURN"), remap = false)
    private static void bg$bandageAfter(ServerPlayer healer, ServerPlayer patient, BodyPart part,
                                        float targetProgress, boolean terminal, long token, int sequence,
                                        CallbackInfoReturnable<CoopMedical.BandageProgressResult> cir) {
        BandageRework.after(healer, patient, part, targetProgress, cir.getReturnValue());
    }
}
