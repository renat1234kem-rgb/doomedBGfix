package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.ClientDoomedData;
import net.mattlives.doomedmatu.client.screen.StatusPanelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.net.S2CStatusPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Mod.EventBusSubscriber(modid = DoomedBGFix.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class StatusLines {

    private static S2CStatusPacket status;
    private static long receivedAt;

    private StatusLines() {}

    public static void accept(S2CStatusPacket packet) {
        status = packet;
        receivedAt = System.currentTimeMillis();
    }

    private static String clock(int seconds) {
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    private static void draw(GuiGraphics gg, boolean panel) {
        if (status == null || System.currentTimeMillis() - receivedAt > 2500L) return;
        List<Component> lines = new ArrayList<>();
        if (status.pumpSeconds() >= 0) {
            lines.add(Component.translatable("doomedbgfix.status.pump", clock(status.pumpSeconds())));
        }
        if (status.ringerSeconds() > 0 && panel) {
            lines.add(Component.translatable("doomedbgfix.status.ringer", clock(status.ringerSeconds()),
                    String.format(Locale.ROOT, "%.3f", status.bloodPerMin()),
                    String.format(Locale.ROOT, "%.2f", status.redPerMin() * 100.0f)));
            lines.add(Component.translatable("doomedbgfix.status.blood",
                    String.format(Locale.ROOT, "%.3f", status.blood()),
                    String.format(Locale.ROOT, "%.1f", status.redCells() * 100.0f)));
        }
        Minecraft mc = Minecraft.getInstance();
        int y = 4;
        gg.pose().pushPose();
        gg.pose().translate(0.0f, 0.0f, 500.0f);
        for (Component line : lines) {
            gg.drawCenteredString(mc.font, line, mc.getWindow().getGuiScaledWidth() / 2, y, 0xE0E0E0);
            y += 10;
        }
        gg.pose().popPose();
    }

    @SubscribeEvent
    public static void onHud(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) return;
        if (ClientDoomedData.isNapping() && mc.player != null && !mc.player.isSleeping()) {
            event.getGuiGraphics().drawCenteredString(mc.font, Component.translatable("doomedbgfix.nap.wake"),
                    event.getWindow().getGuiScaledWidth() / 2, event.getWindow().getGuiScaledHeight() - 70, 0x9A9A9A);
        }
        draw(event.getGuiGraphics(), false);
    }

    @SubscribeEvent
    public static void onScreen(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof StatusPanelScreen) draw(event.getGuiGraphics(), true);
    }
}
