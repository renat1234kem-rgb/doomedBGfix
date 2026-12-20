package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.LimbData;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import ru.renat.doomedbgfix.config.BGConfig;

import java.util.Locale;

/**
 * The sedative is a local anaesthetic. Every limb keeps its own amount (stored in the player's persistent data),
 * a numb limb receives no pain, the amounts wash out over time, and too much in total puts the patient to sleep.
 */
public final class LocalAnesthesia {

    private static final String KEY = "bgfix_sedative";
    private static final String OVER = "bgfix_sedative_over";
    private static final float MAX_PER_LIMB = 100.0f;

    private LocalAnesthesia() {}

    private static float[] load(ServerPlayer sp) {
        float[] a = new float[BodyPart.VALUES.length];
        CompoundTag t = sp.getPersistentData().getCompound(KEY);
        for (int i = 0; i < a.length; i++) a[i] = t.getFloat(Integer.toString(i));
        return a;
    }

    private static void save(ServerPlayer sp, float[] a) {
        CompoundTag t = new CompoundTag();
        boolean any = false;
        for (int i = 0; i < a.length; i++) {
            if (a[i] > 0.0f) {
                t.putFloat(Integer.toString(i), a[i]);
                any = true;
            }
        }
        if (any) sp.getPersistentData().put(KEY, t);
        else sp.getPersistentData().remove(KEY);
    }

    private static float total(float[] a) {
        float sum = 0.0f;
        for (float v : a) sum += v;
        return sum;
    }

    public static void apply(ServerPlayer sp, DoomedData data, BodyPart part, float ml) {
        float[] a = load(sp);
        int i = part.ordinal();
        a[i] = Math.min(MAX_PER_LIMB, a[i] + ml);
        save(sp, a);
        refresh(sp, data, a);
        sp.displayClientMessage(Component.translatable("message.doomedbgfix.sedative.numb", part.displayName(),
            String.format(Locale.ROOT, "%.1f", a[i]), String.format(Locale.ROOT, "%.1f", total(a))), true);
        overdose(sp, data, total(a));
    }

    public static void tick(ServerPlayer sp, DoomedData data) {
        if (data == null || sp.tickCount % 20 != 0) return;
        CompoundTag persistent = sp.getPersistentData();
        if (!persistent.contains(KEY)) {
            if (persistent.contains(OVER)) overdose(sp, data, 0.0f);
            return;
        }
        float[] a = load(sp);
        float decay = BGConfig.sedativeDecayPerMinute() / 60.0f;
        for (int i = 0; i < a.length; i++) a[i] = Math.max(0.0f, a[i] - decay);
        save(sp, a);
        refresh(sp, data, a);
        overdose(sp, data, total(a));
    }

    private static void refresh(ServerPlayer sp, DoomedData data, float[] a) {
        for (BodyPart part : BodyPart.VALUES) {
            LimbData limb = data.getLimb(part);
            NumbLimb numb = (NumbLimb) (Object) limb;
            float now = a[part.ordinal()];
            float before = numb.bg$numb();
            numb.bg$setNumb(now);
            if (before > 0.0f && now <= 0.0f) {
                float debt = numb.bg$takeDebt();
                if (debt > 0.0f) limb.setPain(limb.getPain() + Math.min(60.0f, debt * 0.6f));
            }
        }
    }

    private static void overdose(ServerPlayer sp, DoomedData data, float total) {
        CompoundTag persistent = sp.getPersistentData();
        boolean over = persistent.getBoolean(OVER);
        if (total >= BGConfig.sedativeOverdoseMl()) {
            data.setSedation(Math.max(data.getSedation(), 90.0f));
            if (!over) {
                persistent.putBoolean(OVER, true);
                sp.displayClientMessage(Component.translatable("message.doomedbgfix.sedative.overdose"), true);
            }
        } else if (over) {
            persistent.remove(OVER);
            data.setSedation(0.0f);
            sp.displayClientMessage(Component.translatable("message.doomedbgfix.sedative.waking"), true);
        }
    }
}
