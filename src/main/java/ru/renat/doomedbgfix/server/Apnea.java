package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;

/** A temporary stop of breathing: Doomed recomputes respiration every tick, so it is held at zero after that. */
public final class Apnea {

    private static final String KEY = "bgfix_apnea_until";

    private Apnea() {}

    public static void start(ServerPlayer sp, int ticks) {
        sp.getPersistentData().putLong(KEY, sp.level().getGameTime() + ticks);
    }

    public static void tick(ServerPlayer sp, DoomedData data) {
        if (sp.getPersistentData().getLong(KEY) > sp.level().getGameTime() && data.isActive()) {
            data.setRespiration(0.0f);
        }
    }
}
