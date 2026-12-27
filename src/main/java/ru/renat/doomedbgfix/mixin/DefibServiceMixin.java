package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.DefibService;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.server.CutBridge;
import ru.renat.doomedbgfix.server.DefibTuning;
import ru.renat.doomedbgfix.server.HealthyShock;
import ru.renat.doomedbgfix.server.PatientRefresh;

@Mixin(value = DefibService.class, remap = false)
public abstract class DefibServiceMixin {

    @Inject(method = "attemptShockWithUnit", at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$healthyShock(ServerPlayer healer, ServerPlayer patient, int power, ItemStack defib,
                                        CallbackInfoReturnable<Boolean> cir) {
        DoomedData data = CutBridge.data(patient);
        if (!HealthyShock.applies(defib, data)) return;
        HealthyShock.deliver(healer, patient, data, defib, power);
        cir.setReturnValue(true);
    }

    /** The result of a shock shows on the monitor; the line of text only repeated it. */
    @Inject(method = "message", at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$noOutcomeText(CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "applyDefibShock", at = @At("HEAD"), remap = false)
    private static void bg$shockBegin(ServerPlayer patient, DoomedData data, float chance, CallbackInfoReturnable<Object> cir) {
        DefibTuning.begin(patient, data);
    }

    @ModifyConstant(method = "applyDefibShock", constant = @Constant(floatValue = 0.2f), remap = false)
    private static float bg$restartChance(float original) {
        return DefibTuning.restartChance();
    }

    @ModifyConstant(method = "attemptShockWithUnit", constant = @Constant(floatValue = 120.0f), remap = false)
    private static float bg$powerTolerance(float original) {
        return BGConfig.defibPowerTolerance();
    }

    @Inject(method = "applyDefibShock", at = @At("RETURN"), remap = false)
    private static void bg$shockEnd(ServerPlayer patient, DoomedData data, float chance, CallbackInfoReturnable<Object> cir) {
        DefibTuning.end(patient, data);
    }

    @Inject(method = "completeManualShock", at = @At("RETURN"), remap = false)
    private static void bg$manualDone(ServerPlayer healer, ServerPlayer patient, int power, long token,
                                      CallbackInfoReturnable<Boolean> cir) {
        PatientRefresh.push(healer, patient);
    }

    @Inject(method = "completeAedShock", at = @At("RETURN"), remap = false)
    private static void bg$aedDone(ServerPlayer healer, ServerPlayer patient, long token, CallbackInfoReturnable<Boolean> cir) {
        PatientRefresh.push(healer, patient);
    }
}
