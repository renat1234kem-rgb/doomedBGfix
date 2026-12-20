package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.config.DoomedConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

/**
 * Ethylredoxrazine. Every millilitre clears 4 units of blood alcohol (20 per 5 mL) at once, and the millilitres
 * still in the blood hide the symptoms (6 units of alcohol per mL) even though the alcohol is still there.
 * The real blood alcohol is kept in the player's persistent data while symptoms are hidden, and the value Doomed
 * reads is the masked one.
 */
public final class EthylRedox {

    private static final String REAL = "bgfix_bac_real";
    private static final String POOL = "bgfix_redox_pool";
    private static final String LAST = "bgfix_bac_last";
    private static final float CLEARS_PER_ML = 4.0f;
    private static final float MASK_PER_ML = 6.0f;
    private static final float POOL_DECAY_PER_SEC = 1.0f / 30.0f;

    private EthylRedox() {}

    private static float effective(float real, float pool) {
        return Math.max(0.0f, real - pool * MASK_PER_ML);
    }

    public static void apply(ServerPlayer sp, DoomedData d, float ml) {
        CompoundTag t = sp.getPersistentData();
        float real = t.contains(REAL) ? t.getFloat(REAL) : d.getBloodAlcohol();
        float cleared = Math.min(real, CLEARS_PER_ML * ml);
        real -= cleared;
        float pool = t.getFloat(POOL) + ml;
        float eff = effective(real, pool);
        t.putFloat(REAL, real);
        t.putFloat(POOL, pool);
        t.putFloat(LAST, eff);
        d.setBloodAlcohol(eff);
        sp.displayClientMessage(Component.translatable("message.doomedbgfix.redox.done",
            String.format(Locale.ROOT, "%.0f", cleared)), true);
    }

    public static void tick(ServerPlayer sp, DoomedData d) {
        if (d == null || sp.tickCount % 20 != 0) return;
        CompoundTag t = sp.getPersistentData();
        if (!t.contains(REAL) && !t.contains(POOL)) return;
        float real = t.getFloat(REAL);
        float pool = t.getFloat(POOL);
        float drank = Math.max(0.0f, d.getBloodAlcohol() - t.getFloat(LAST));
        real = Math.max(0.0f, real + drank - 0.02f * (float) DoomedConfig.paceFactor());
        pool = Math.max(0.0f, pool - POOL_DECAY_PER_SEC);
        if (pool <= 0.0f || real <= 0.0f) {
            d.setBloodAlcohol(real);
            t.remove(REAL);
            t.remove(POOL);
            t.remove(LAST);
            return;
        }
        float eff = effective(real, pool);
        t.putFloat(REAL, real);
        t.putFloat(POOL, pool);
        t.putFloat(LAST, eff);
        d.setBloodAlcohol(eff);
    }
}
