package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.LimbData;
import net.mattlives.doomedmatu.body.LimbHandler;
import net.mattlives.doomedmatu.body.WoundLedgerService;
import net.mattlives.doomedmatu.capability.DoomedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Doomed throws a bandage away when its timer runs out, bleeding or not. Keep it while the limb bleeds or has an
 * unstitched deep wound; a healed limb still sheds it as before.
 */
@Mixin(value = LimbHandler.class, remap = false)
public abstract class DressingKeepMixin {

    @Redirect(method = "tick", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/mattlives/doomedmatu/body/WoundLedgerService;clearDressings(Lnet/mattlives/doomedmatu/capability/DoomedData;Lnet/mattlives/doomedmatu/body/BodyPart;)V"))
    private static void bg$keepWhileHurt(DoomedData data, BodyPart part) {
        LimbData limb = data.getLimb(part);
        if (limb.getBleed() > 0.25f || (limb.isDeepWound() && !limb.isStitched())) {
            limb.setDressingTicks(1200);
            // The timer reaching zero has already hidden the dressing on the limb: restore it from the wounds.
            WoundLedgerService.reconcileRegion(data, part);
        } else {
            WoundLedgerService.clearDressings(data, part);
        }
    }
}
