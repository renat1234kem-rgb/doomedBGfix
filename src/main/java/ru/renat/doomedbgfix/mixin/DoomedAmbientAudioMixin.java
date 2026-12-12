package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.client.screen.AedScreen;
import net.mattlives.doomedmatu.client.screen.DefibScreen;
import net.mattlives.doomedmatu.client.sound.DoomedAmbientAudio;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.renat.doomedbgfix.client.ChargeSound;

@Mixin(value = DoomedAmbientAudio.class, remap = false)
public abstract class DoomedAmbientAudioMixin {

    @Inject(method = "tickHeartthump", at = @At("HEAD"), cancellable = true, remap = false)
    private static void bg$quietDuringDefib(Minecraft mc, CallbackInfo ci) {
        ChargeSound.release(mc.screen);
        if (mc.screen instanceof DefibScreen || mc.screen instanceof AedScreen) ci.cancel();
    }
}
