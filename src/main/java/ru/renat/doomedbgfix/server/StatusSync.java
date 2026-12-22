package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import ru.renat.doomedbgfix.bag.RingerBuff;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.S2CStatusPacket;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class StatusSync {

    private static final Set<UUID> SHOWN = new HashSet<>();

    private StatusSync() {}

    public static void tick(ServerPlayer sp, DoomedData data) {
        if (data == null || sp.tickCount % 20 != 0) return;
        int ringer = RingerBuff.secondsLeft(sp);
        int pump = AutoPump.secondsLeft(data);
        boolean active = ringer > 0 || pump >= 0;
        if (active) SHOWN.add(sp.getUUID());
        else if (!SHOWN.remove(sp.getUUID())) return;
        S2CStatusPacket packet = new S2CStatusPacket(ringer, data.getBloodVolume(), data.getRedCellFraction(),
                RingerBuff.bloodBonusPerMinute(), RingerBuff.redBonusPerMinute(), pump);
        BGNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), packet);
    }

    public static void forget(UUID id) { SHOWN.remove(id); }

    public static void clear() { SHOWN.clear(); }
}
