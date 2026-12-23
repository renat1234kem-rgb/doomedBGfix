package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.ClientDoomedData;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.renat.doomedbgfix.DoomedBGFix;

@Mod.EventBusSubscriber(modid = DoomedBGFix.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class StatusLines {

    private StatusLines() {}

    @SubscribeEvent
    public static void onHud(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || mc.player.isSleeping() || !ClientDoomedData.isNapping()) return;
        event.getGuiGraphics().drawCenteredString(mc.font, Component.translatable("doomedbgfix.nap.wake"),
                event.getWindow().getGuiScaledWidth() / 2, event.getWindow().getGuiScaledHeight() - 70, 0x9A9A9A);
    }
}
