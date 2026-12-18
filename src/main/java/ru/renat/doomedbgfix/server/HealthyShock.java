package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.LimbData;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.capability.DoomedDataUtil;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import ru.renat.doomedbgfix.config.BGConfig;

public final class HealthyShock {

    private static final String KEY = "bgfix_arrest_until";

    private HealthyShock() {}

    public static boolean applies(ItemStack defib, DoomedData data) {
        if (!BGConfig.healthyShockEnabled()) return false;
        if (data == null || !data.isActive() || data.isInCardiacArrest() || data.getFibrillation() > 0.0f) return false;
        return defib != null && !defib.isEmpty() && defib.is(DoomedItems.DEFIBRILLATOR.get())
                && defib.getMaxDamage() - defib.getDamageValue() > 0;
    }

    public static void deliver(ServerPlayer healer, ServerPlayer patient, DoomedData data, ItemStack defib, int rawPower) {
        int power = Mth.clamp(rawPower, 0, 360);
        int cost = Math.max(5, Math.round(power * 0.05f));
        int left = defib.getMaxDamage() - defib.getDamageValue();
        defib.setDamageValue(defib.getDamageValue() + Math.min(cost, left));

        float seconds = BGConfig.healthyShockArrestSeconds() + power / 100.0f * BGConfig.healthyShockArrestPer100J();
        LimbData thorax = data.getLimb(BodyPart.THORAX);
        thorax.setSkinHealth(thorax.getSkinHealth() - (5.0f + power * 0.04f));
        thorax.setPain(thorax.getPain() + 20.0f + power * 0.1f);
        if (data.getShock() < 25.0f) data.setShock(25.0f);
        data.setFibrillation(0.0f);
        data.setHeartRate(0.0f);
        data.setInCardiacArrest(true);
        data.setSystolicBP(40.0f);
        data.setDiastolicBP(20.0f);

        long until = patient.serverLevel().getGameTime() + Math.round(seconds * 20.0f);
        patient.getPersistentData().putLong(KEY, until);

        healer.displayClientMessage(Component.translatable("message.doomedbgfix.healthy_shock"), true);
        if (patient != healer) {
            patient.displayClientMessage(Component.translatable("message.doomedbgfix.healthy_shock.patient"), true);
        }
        DoomedDataUtil.sync(patient);
    }

    public static void tick(ServerPlayer sp, DoomedData data) {
        CompoundTag tag = sp.getPersistentData();
        if (!tag.contains(KEY)) return;
        if (data == null || !data.isActive() || !data.isInCardiacArrest()) {
            tag.remove(KEY);
            return;
        }
        if (sp.serverLevel().getGameTime() < tag.getLong(KEY)) return;
        tag.remove(KEY);
        data.setFibrillation(0.0f);
        data.setHeartRate(140.0f);
        data.setInCardiacArrest(false);
        sp.displayClientMessage(Component.translatable("message.doomedbgfix.healthy_shock.recovered"), true);
        DoomedDataUtil.sync(sp);
    }
}
