package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.network.PacketDistributor;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.S2CNapPosePacket;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class NapPose {

    private static final Set<UUID> LYING = new HashSet<>();

    private NapPose() {}

    public static void tick(ServerPlayer sp, DoomedData data) {
        boolean lie = data != null && data.isActive() && data.isNapping() && !sp.isSleeping()
                && !sp.isPassenger() && sp.isAlive();
        if (lie) {
            sp.setForcedPose(Pose.SWIMMING);
            if (LYING.add(sp.getUUID()) || sp.tickCount % 10 == 0) send(sp, true);
        } else if (LYING.remove(sp.getUUID())) {
            if (data == null || !data.isDowned()) sp.setForcedPose(null);
            send(sp, false);
        }
    }

    private static void send(ServerPlayer sp, boolean napping) {
        BGNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> sp),
                new S2CNapPosePacket(sp.getId(), napping));
    }

    public static void forget(UUID id) { LYING.remove(id); }

    public static void clear() { LYING.clear(); }
}
