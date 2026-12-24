package ru.renat.doomedbgfix.mixin;

import ru.renat.doomedbgfix.bag.RingerBuff;
import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.DrugService;
import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.renat.doomedbgfix.bag.BagInfusion;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.server.EthylRedox;
import ru.renat.doomedbgfix.server.LocalAnesthesia;
import ru.renat.doomedbgfix.server.RedoxMarker;

@Mixin(value = DrugService.class, remap = false)
public abstract class DrugServiceMixin {

    @Inject(method = "inject(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/level/ServerPlayer;"
            + "Lnet/mattlives/doomedmatu/body/BodyPart;Lnet/mattlives/doomedmatu/body/DrugType;F)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$partialBags(ServerPlayer healer, ServerPlayer patient, BodyPart part,
                                       DrugType drug, float ml, CallbackInfo ci) {
        if (drug == DrugType.RELIEFCREAM || drug == DrugType.WOUNDGLUE) {
            healer.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.doomedbgfix.topical_only"), true);
            ci.cancel();
            return;
        }
        RedoxMarker.begin(healer, patient, drug);
        if (!BGConfig.bagPartialUse()) return;
        if (BagInfusion.handles(healer, drug)) {
            BagInfusion.inject(healer, patient, part, drug, ml);
            ci.cancel();
        }
    }

    @Inject(method = "applyDrugEffect(Lnet/minecraft/server/level/ServerPlayer;Lnet/mattlives/doomedmatu/capability/DoomedData;"
            + "Lnet/mattlives/doomedmatu/body/BodyPart;Lnet/mattlives/doomedmatu/body/DrugType;F)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$customEffects(ServerPlayer sp, DoomedData data, BodyPart part, DrugType drug, float ml, CallbackInfo ci) {
        if (drug == DrugType.SEDATIVE && BGConfig.localSedative()) {
            LocalAnesthesia.apply(sp, data, part, ml);
            ci.cancel();
        } else if (drug == DrugType.RINGERSOLUTION) {
            if (RedoxMarker.take(sp)) {
                EthylRedox.apply(sp, data, ml);
                ci.cancel();
            } else {
                RingerBuff.apply(sp, data, ml);
            }
        }
    }
}
