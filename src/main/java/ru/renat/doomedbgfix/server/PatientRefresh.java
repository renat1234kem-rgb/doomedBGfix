package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.body.PatientSnapshot;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.S2CPatientStatePacket;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PatientRefresh {

    private static final long MIN_INTERVAL_TICKS = 8L;
    private static final double MAX_DIST_SQ = 36.0;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private PatientRefresh() {}

    public static void request(ServerPlayer healer, int patientId) {
        ItemStack held = healer.getMainHandItem();
        if (!held.is(DoomedItems.DEFIBRILLATOR.get()) && !held.is(DoomedItems.AED.get())) return;
        long now = healer.serverLevel().getGameTime();
        Long last = LAST.get(healer.getUUID());
        if (last != null && now - last < MIN_INTERVAL_TICKS) return;
        LAST.put(healer.getUUID(), now);

        Entity target = healer.serverLevel().getEntity(patientId);
        if (target instanceof ServerPlayer patient && patient != healer) push(healer, patient);
    }

    public static void push(ServerPlayer healer, ServerPlayer patient) {
        if (healer == patient || healer.distanceToSqr(patient) > MAX_DIST_SQ || !healer.hasLineOfSight(patient)) return;
        DoomedData data = CutBridge.data(patient);
        if (data == null || !data.isActive()) return;
        BGNetwork.sendPatientState(healer, new S2CPatientStatePacket(PatientSnapshot.of(data)));
    }

    public static void forget(UUID player) {
        LAST.remove(player);
    }

    public static void clear() {
        LAST.clear();
    }
}
