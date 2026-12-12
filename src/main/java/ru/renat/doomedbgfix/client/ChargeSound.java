package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.screen.AedScreen;
import net.mattlives.doomedmatu.client.screen.DefibScreen;
import net.mattlives.doomedmatu.registry.DoomedSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ChargeSound {

    private static boolean active;

    private ChargeSound() {}

    public static void started() {
        active = true;
    }

    public static void stop() {
        if (!active) return;
        active = false;
        Minecraft.getInstance().getSoundManager().stop(DoomedSounds.AED_CHARGE.getId(), null);
    }

    public static void release(Screen current) {
        if (active && !(current instanceof DefibScreen || current instanceof AedScreen)) stop();
    }
}
