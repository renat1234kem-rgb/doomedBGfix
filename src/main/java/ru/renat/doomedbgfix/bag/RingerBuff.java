package ru.renat.doomedbgfix.bag;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.config.DoomedConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import ru.renat.doomedbgfix.config.BGConfig;

import java.util.Locale;

/**
 * Ringer's solution from a bag: +1% red cells per 100 mL at once, plus a regeneration buff of one minute per 100 mL.
 * The buff never lasts longer than the configured maximum (5 minutes), however many bags are used.
 */
public final class RingerBuff {

    private static final String KEY = "bgfix_ringer_until";
    /** Doomed's own regeneration per tick, see BloodHandler: 4.1667e-5 L of blood and a fifth of 35% of that as red cells. */
    private static final float BASE_BLOOD_PER_TICK = 4.1666667e-5f;
    private static final float BASE_RBC_PER_TICK = BASE_BLOOD_PER_TICK / 5.0f * 0.35f;
    private static final float MAX_BLOOD_LITRES = 5.0f;

    private RingerBuff() {}

    public static void apply(ServerPlayer patient, DoomedData data, float ml) {
        if (ml <= 0.0f) return;
        float gain = BGConfig.ringerRbcPer100Ml() * ml / 100.0f;
        data.setRedCellFraction(Math.min(1.0f, data.getRedCellFraction() + gain));

        CompoundTag tag = patient.getPersistentData();
        long now = patient.level().getGameTime();
        long remaining = Math.max(0L, tag.getLong(KEY) - now);
        long add = Math.round(ml / 100.0f * 1200.0f);
        long cap = Math.round(BGConfig.ringerBuffMaxMinutes() * 1200.0f);
        long total = Math.min(cap, remaining + add);
        tag.putLong(KEY, now + total);
        patient.displayClientMessage(Component.translatable("message.doomedbgfix.ringer",
            String.format(Locale.ROOT, "%.0f", gain * 100.0f), total / 20L), true);
    }

    public static int secondsLeft(ServerPlayer sp) {
        CompoundTag tag = sp.getPersistentData();
        if (!tag.contains(KEY)) return 0;
        return (int) Math.max(0L, (tag.getLong(KEY) - sp.level().getGameTime()) / 20L);
    }

    public static float bloodBonusPerMinute() {
        return BASE_BLOOD_PER_TICK * 1200.0f * 0.5f * (float) DoomedConfig.paceFactor();
    }

    public static float redBonusPerMinute() {
        return BASE_RBC_PER_TICK * 1200.0f * 3.0f * (float) DoomedConfig.paceFactor();
    }

    public static void tick(ServerPlayer sp, DoomedData data) {
        if (data == null || sp.tickCount % 20 != 0) return;
        CompoundTag tag = sp.getPersistentData();
        if (!tag.contains(KEY)) return;
        if (sp.level().getGameTime() >= tag.getLong(KEY)) {
            tag.remove(KEY);
            return;
        }
        if (!data.isActive()) return;
        float pace = (float) DoomedConfig.paceFactor();
        if (data.getBloodVolume() < MAX_BLOOD_LITRES) {
            data.setBloodVolume(Math.min(MAX_BLOOD_LITRES, data.getBloodVolume() + BASE_BLOOD_PER_TICK * 20.0f * 0.5f * pace));
        }
        if (data.getRedCellFraction() < 1.0f) {
            data.setRedCellFraction(Math.min(1.0f, data.getRedCellFraction() + BASE_RBC_PER_TICK * 20.0f * 3.0f * pace));
        }
    }
}
