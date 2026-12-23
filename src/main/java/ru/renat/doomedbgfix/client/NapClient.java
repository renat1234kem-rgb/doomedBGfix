package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.ClientDoomedData;
import net.mattlives.doomedmatu.network.DoomedNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.net.S2CNapPosePacket;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DoomedBGFix.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class NapClient {

    private static final int TTL_TICKS = 40;
    private static final Map<Integer, Integer> LYING = new HashMap<>();
    private static boolean sneakHeld;

    private NapClient() {}

    public static void accept(S2CNapPosePacket packet) {
        if (packet.napping()) LYING.put(packet.entityId(), TTL_TICKS);
        else if (LYING.containsKey(packet.entityId())) LYING.put(packet.entityId(), 0);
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
        if (sneak && !sneakHeld && mc.screen == null && ClientDoomedData.isNapping() && !mc.player.isSleeping()
                && ClientDoomedData.getConsciousness() < 20.0f) {
            DoomedNetwork.sendToggleNap();
        }
        sneakHeld = sneak;
    }
}
