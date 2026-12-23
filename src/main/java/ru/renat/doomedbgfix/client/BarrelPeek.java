package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.block.entity.FluidBarrelBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.C2SBarrelQueryPacket;
import ru.renat.doomedbgfix.net.S2CBarrelInfoPacket;

@Mod.EventBusSubscriber(modid = DoomedBGFix.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BarrelPeek {

    private static BlockPos looking;
    private static S2CBarrelInfoPacket info;
    private static int wait;

    private BarrelPeek() {}

    public static void accept(S2CBarrelInfoPacket packet) { info = packet; }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        BlockPos target = null;
        if (mc.level != null && mc.screen == null && mc.options.keyShift.isDown()
                && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockEntity(hit.getBlockPos()) instanceof FluidBarrelBlockEntity) {
            target = hit.getBlockPos().immutable();
        }
        if (target == null) {
            looking = null;
            info = null;
            return;
        }
        if (!target.equals(looking)) {
            looking = target;
            info = null;
            wait = 0;
        }
        if (--wait <= 0) {
            wait = 10;
            BGNetwork.CHANNEL.sendToServer(new C2SBarrelQueryPacket(target));
        }
    }

    @SubscribeEvent
    public static void onHud(RenderGuiEvent.Post event) {
        if (info == null || looking == null || !looking.equals(info.pos())) return;
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics gg = event.getGuiGraphics();
        int x = event.getWindow().getGuiScaledWidth() / 2 + 12;
        int y = event.getWindow().getGuiScaledHeight() / 2 + 8;
        if (info.fluid().isEmpty()) {
            gg.drawString(mc.font, Component.translatable("doomedbgfix.barrel.empty"), x, y, 0x9A9A9A);
            return;
        }
        gg.drawString(mc.font, info.fluid().getDisplayName(), x, y, 0xFFFFFF);
        gg.drawString(mc.font, Component.translatable("doomedbgfix.barrel.amount", info.fluid().getAmount(), 16000),
                x, y + 10, 0xC0C0C0);
        if (info.purity() >= 0) {
            gg.drawString(mc.font, Component.translatable("doomedbgfix.barrel.purity", info.purity(), info.spread()), x, y + 20, 0xC0C0C0);
        }
    }
}
