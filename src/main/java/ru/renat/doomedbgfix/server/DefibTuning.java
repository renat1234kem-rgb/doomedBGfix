package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;
import ru.renat.doomedbgfix.config.BGConfig;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DefibTuning {

    private static final Map<UUID, Integer> FAILS = new HashMap<>();
    private static UUID current;
    private static boolean wasArrest;

    private DefibTuning() {}

    public static void begin(ServerPlayer patient, DoomedData data) {
        current = patient.getUUID();
        wasArrest = data.isInCardiacArrest();
    }

    public static float restartChance() {
        int fails = current == null ? 0 : FAILS.getOrDefault(current, 0);
        return Math.min(1f, BGConfig.defibArrestRestartChance() + fails * BGConfig.defibArrestPityStep());
    }

    public static void end(ServerPlayer patient, DoomedData data) {
        if (wasArrest) {
            if (data.isInCardiacArrest()) FAILS.merge(patient.getUUID(), 1, Integer::sum);
            else FAILS.remove(patient.getUUID());
        }
        current = null;
        wasArrest = false;
    }

    public static void forget(UUID player) {
        FAILS.remove(player);
    }

    public static void clear() {
        FAILS.clear();
        current = null;
        wasArrest = false;
    }
}
