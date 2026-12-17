package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.CoopMedical;
import net.mattlives.doomedmatu.body.CoopTreatmentType;
import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.body.TreatmentService;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.server.CutBridge;

@Mixin(value = CoopMedical.class, remap = false)
public abstract class CoopMedicalBareHandMixin {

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

    @Inject(method = "beginSelfTreatment", at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$anyHeldItemCountsAsBareHand(ServerPlayer player, CoopTreatmentType type, BodyPart part,
                                                       boolean forceInteractive, CallbackInfoReturnable<Boolean> cir) {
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
}
