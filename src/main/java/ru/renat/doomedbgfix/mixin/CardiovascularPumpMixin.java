package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.CardiovascularHandler;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.renat.doomedbgfix.server.AutoPump;

@Mixin(value = CardiovascularHandler.class, remap = false)
public abstract class CardiovascularPumpMixin {

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private static void bg$autoPump(ServerPlayer sp, DoomedData data, CallbackInfo ci) {
        AutoPump.tick(sp, data);
    }
}
