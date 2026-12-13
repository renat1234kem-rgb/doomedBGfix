package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.screen.AedScreen;
import net.mattlives.doomedmatu.client.screen.DefibScreen;
import net.mattlives.doomedmatu.registry.DoomedSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.renat.doomedbgfix.DoomedBGFix;

@Mod.EventBusSubscriber(modid = DoomedBGFix.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ChargeSound {

    private static SoundInstance tracked;

    private ChargeSound() {}

    @SubscribeEvent
    public static void onPlay(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound != null && sound.getLocation().equals(DoomedSounds.AED_CHARGE.getId())) tracked = sound;
    }

    public static void stop() {
        SoundInstance sound = tracked;
        tracked = null;
        if (sound != null) Minecraft.getInstance().getSoundManager().stop(sound);
    }

    public static void release(Screen current) {
        if (tracked != null && !(current instanceof DefibScreen || current instanceof AedScreen)) stop();
    }
}
