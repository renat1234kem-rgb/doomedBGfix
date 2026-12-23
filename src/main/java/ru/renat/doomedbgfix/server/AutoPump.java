package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AutoPump {

    private static final float SYSTOLIC = 92.0f;
    private static final float DIASTOLIC = 60.0f;
    private static final int TICKS_PER_CHARGE = 18;
    private static final float SPO2 = 92.0f;
    private static final float CONSCIOUSNESS = 45.0f;
    private static final Map<UUID, Float> BRAIN = new HashMap<>();

    private AutoPump() {}

    private static ItemStack charged(DoomedData data) {
        ItemStack pump = data.getWearables().getWorn("autopump");
        return !pump.isEmpty() && pump.getMaxDamage() > pump.getDamageValue() ? pump : ItemStack.EMPTY;
    }

    public static boolean isPumping(DoomedData data) {
        return data != null && data.isActive() && !data.isDeathPending() && data.isInCardiacArrest()
                && !charged(data).isEmpty();
    }

    public static void sustain(ServerPlayer sp, DoomedData data) {
        if (!isPumping(data)) {
            BRAIN.remove(sp.getUUID());
            return;
        }
        data.setSystolicBP(Math.max(data.getSystolicBP(), SYSTOLIC));
        data.setDiastolicBP(Math.max(data.getDiastolicBP(), DIASTOLIC));
        data.setSpO2(Math.max(data.getSpO2(), SPO2));
        if (!data.isNapping() && !sp.isSleeping()) {
            data.setConsciousness(Math.max(data.getConsciousness(), CONSCIOUSNESS));
        }
        float held = BRAIN.merge(sp.getUUID(), data.getBrain(), Math::max);
        if (data.getBrain() > 0f && data.getBrain() < held) data.setBrain(held);
    }

    public static void forget(UUID id) { BRAIN.remove(id); }

    public static void clear() { BRAIN.clear(); }

    public static void tick(ServerPlayer sp, DoomedData data) {
        if (!isPumping(data)) return;
        data.setSystolicBP(Math.max(data.getSystolicBP(), SYSTOLIC));
        data.setDiastolicBP(Math.max(data.getDiastolicBP(), DIASTOLIC));
        if (sp.tickCount % TICKS_PER_CHARGE == 0) {
            ItemStack pump = charged(data);
            pump.setDamageValue(pump.getDamageValue() + 1);
        }
    }
}
