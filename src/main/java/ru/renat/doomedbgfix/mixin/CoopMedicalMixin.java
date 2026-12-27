package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.CoopMedical;
import net.mattlives.doomedmatu.body.CoopTreatmentType;
import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.body.EyeFunctionService;
import net.mattlives.doomedmatu.body.TreatmentKind;
import net.mattlives.doomedmatu.body.TreatmentService;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.item.BloodBagItem;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.bag.BagVolume;
import ru.renat.doomedbgfix.bandage.BandageRework;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.eye.EyeCutModel;
import ru.renat.doomedbgfix.eye.EyeTools;
import ru.renat.doomedbgfix.registry.SprayerItem;
import ru.renat.doomedbgfix.server.CutBridge;
import ru.renat.doomedbgfix.server.EyeCutSessions;
import ru.renat.doomedbgfix.server.Sprayer;

@Mixin(value = CoopMedical.class, remap = false)
public abstract class CoopMedicalMixin {

    @Shadow(remap = false)
    private static boolean openMinigame(ServerPlayer healer, ServerPlayer patient, DoomedData data, CoopTreatmentType type,
                                        BodyPart limb, DrugType drug, boolean forceInteractive) {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    private static boolean shrapnelTarget(DoomedData data, BodyPart part) {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    private static boolean dislocationTarget(DoomedData data, BodyPart part) {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    private static boolean arrowTarget(DoomedData data, BodyPart part) {
        throw new AssertionError();
    }

    @Inject(method = "injectionVolume", at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$bagVolume(ItemStack held, DrugType drug, CallbackInfoReturnable<Integer> cir) {
        if (!BGConfig.bagPartialUse()) return;
        boolean blood = drug == DrugType.BLOOD && held.getItem() instanceof BloodBagItem;
        boolean saline = drug == DrugType.SALINE && BagVolume.isSaline(held);
        if (blood || saline) cir.setReturnValue(BagVolume.get(held));
    }

    /** Eyes are amputated with their own minigame, and any harmless held item counts as a bare hand. */
    @Inject(method = "beginSelfTreatment", at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$selfTreatment(ServerPlayer player, CoopTreatmentType type, BodyPart part,
                                         boolean forceInteractive, CallbackInfoReturnable<Boolean> cir) {
        if (type == CoopTreatmentType.AMPUTATE && EyeFunctionService.isEye(part)) {
            cir.setReturnValue(EyeCutSessions.openSelf(player, part, EyeCutModel.MODE_CUT, forceInteractive));
            return;
        }
        if (type != CoopTreatmentType.REMOVE_SHRAPNEL && type != CoopTreatmentType.EXTRACT_ARROW
                && type != CoopTreatmentType.DISLOC_BARE) return;
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty() || held.is(DoomedItems.TWEEZERS.get())) return;

        DoomedData data = CutBridge.data(player);
        if (data == null || !data.isActive() || !CoopMedical.canSelfTreat(player)) return;
        boolean valid;
        if (type == CoopTreatmentType.REMOVE_SHRAPNEL) {
            valid = shrapnelTarget(data, part) && TreatmentService.canRemoveShrapnelAtPain(data.getLimb(part).getPain());
        } else if (type == CoopTreatmentType.EXTRACT_ARROW) {
            valid = arrowTarget(data, part);
        } else {
            valid = dislocationTarget(data, part);
        }
        if (valid) cir.setReturnValue(openMinigame(player, player, data, type, part, DrugType.OPIUM, forceInteractive));
    }

    /** Right click on another player: eye surgery, or a puff of the sprayer on the aimed (or most damaged) limb. */
    @Inject(method = "startTreatment", at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$treatOther(ServerPlayer healer, ServerPlayer patient, DoomedData pd, ItemStack held,
                                      BodyPart aimedPart, CallbackInfoReturnable<Boolean> cir) {
        if (EyeCutSessions.startCoop(healer, patient, pd, held, aimedPart)) {
            cir.setReturnValue(true);
        } else if (held.getItem() instanceof SprayerItem && pd != null) {
            boolean aimed = aimedPart != null && !pd.getLimb(aimedPart).isDismembered();
            Sprayer.spray(healer, patient, aimed ? aimedPart : Sprayer.worstLimb(pd));
            cir.setReturnValue(true);
        } else if (Sprayer.isTopicalSyringe(held)) {
            healer.displayClientMessage(Component.translatable("message.doomedbgfix.topical_only"), true);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "openAuthorizedConsentedTreatment", at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$eyeInstallAfterConsent(ServerPlayer healer, ServerPlayer patient, BodyPart part,
                                                  TreatmentKind kind, CallbackInfoReturnable<Boolean> cir) {
        if (kind != TreatmentKind.INSTALL_PROSTHETIC || !EyeFunctionService.isEye(part)
                || !EyeTools.isImplant(healer.getMainHandItem())) return;
        cir.setReturnValue(EyeCutSessions.openCoop(healer, patient, part, EyeCutModel.MODE_INSTALL, false));
    }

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
