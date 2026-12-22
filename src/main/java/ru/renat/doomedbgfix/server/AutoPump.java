package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class AutoPump {

    private static final float SYSTOLIC = 92.0f;
    private static final float DIASTOLIC = 60.0f;
    private static final int TICKS_PER_CHARGE = 18;

    private AutoPump() {}

    private static ItemStack charged(DoomedData data) {
        ItemStack pump = data.getWearables().getWorn("autopump");
        return !pump.isEmpty() && pump.getMaxDamage() > pump.getDamageValue() ? pump : ItemStack.EMPTY;
    }

    public static boolean isPumping(DoomedData data) {
        return data != null && data.isActive() && !data.isDeathPending() && data.isInCardiacArrest()
                && !charged(data).isEmpty();
    }

    public static int secondsLeft(DoomedData data) {
        if (!isPumping(data)) return -1;
        ItemStack pump = charged(data);
        return (pump.getMaxDamage() - pump.getDamageValue()) * TICKS_PER_CHARGE / 20;
    }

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
