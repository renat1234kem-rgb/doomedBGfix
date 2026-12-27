package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.ClientDoomedData;
import net.mattlives.doomedmatu.network.DoomedNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.player.Input;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.net.Packets;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DoomedBGFix.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class NapClient {

    private static final int TTL_TICKS = 40;
    private static final Map<Integer, Integer> LYING = new HashMap<>();
    private static boolean sneakHeld;

    private NapClient() {}

    public static void accept(Packets.NapPose packet) {
        if (packet.napping()) LYING.put(packet.entityId(), TTL_TICKS);
        else if (LYING.containsKey(packet.entityId())) LYING.put(packet.entityId(), 0);
    }

    /** Lying down to nap pins the player in place; Shift (read from the key itself) gets up. */
    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        if (!ClientDoomedData.isNapping() || event.getEntity().isSleeping()) return;
        Input input = event.getInput();
        input.forwardImpulse = 0.0f;
        input.leftImpulse = 0.0f;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
        event.getEntity().setSprinting(false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            LYING.clear();
            return;
        }
        for (Iterator<Map.Entry<Integer, Integer>> it = LYING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Integer> entry = it.next();
            Entity entity = mc.level.getEntity(entry.getKey());
            int left = entry.getValue() - 1;
            if (entity instanceof Player player) {
                player.setForcedPose(left > 0 ? Pose.SWIMMING : null);
            }
            if (left > 0) entry.setValue(left);
            else it.remove();
        }

        boolean sneak = mc.options.keyShift.isDown();
        if (sneak && !sneakHeld && mc.screen == null && ClientDoomedData.isNapping() && !mc.player.isSleeping()) {
            DoomedNetwork.sendToggleNap();
        }
        sneakHeld = sneak;
    }

    @SubscribeEvent
    public static void onHud(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || mc.player.isSleeping() || !ClientDoomedData.isNapping()) return;
        event.getGuiGraphics().drawCenteredString(mc.font, Component.translatable("doomedbgfix.nap.wake"),
                event.getWindow().getGuiScaledWidth() / 2, event.getWindow().getGuiScaledHeight() - 70, 0x9A9A9A);
    }
}
