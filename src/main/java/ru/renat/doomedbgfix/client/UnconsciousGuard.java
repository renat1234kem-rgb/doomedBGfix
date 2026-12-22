package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.ClientDoomedData;
import net.mattlives.doomedmatu.client.screen.DoomedScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.renat.doomedbgfix.DoomedBGFix;

@Mod.EventBusSubscriber(modid = DoomedBGFix.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class UnconsciousGuard {

    private static boolean out;

    private UnconsciousGuard() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        out = mc.player != null && ClientDoomedData.isActive() && !ClientDoomedData.isLastStandActive()
                && ClientDoomedData.getConsciousness() < 20.0f;
        if (!out) return;
        for (int i = 0; i < 4 && mc.screen instanceof DoomedScreen; i++) {
            Screen current = mc.screen;
            current.onClose();
            if (mc.screen == current) mc.setScreen(null);
        }
    }

    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        if (out && event.getNewScreen() instanceof DoomedScreen) event.setCanceled(true);
    }
}
