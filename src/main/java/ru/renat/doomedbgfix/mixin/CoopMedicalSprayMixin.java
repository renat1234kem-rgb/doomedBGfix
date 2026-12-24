package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.CoopMedical;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.registry.SprayerItem;
import ru.renat.doomedbgfix.server.Sprayer;

/** Right clicking another player with the sprayer sprays the aimed (or the most damaged) limb. */
@Mixin(value = CoopMedical.class, remap = false)
public abstract class CoopMedicalSprayMixin {

    @Inject(method = "startTreatment", at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$spray(ServerPlayer healer, ServerPlayer patient, DoomedData pd, ItemStack held,
                                 BodyPart aimedPart, CallbackInfoReturnable<Boolean> cir) {
        if (held.getItem() instanceof SprayerItem) {
            boolean aimed = aimedPart != null && !pd.getLimb(aimedPart).isDismembered();
            Sprayer.spray(healer, patient, aimed ? aimedPart : Sprayer.worstLimb(pd));
            cir.setReturnValue(true);
        } else if (Sprayer.isTopicalSyringe(held)) {
            healer.displayClientMessage(Component.translatable("message.doomedbgfix.topical_only"), true);
            cir.setReturnValue(true);
        }
    }
}
