package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.body.Organ;
import net.mattlives.doomedmatu.body.OrganState;
import net.mattlives.doomedmatu.body.Trait;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;

/**
 * Nicotine through the inhaler.
 * <p>
 * The solution: a 5 mL puff counts as three cigarettes (mood, dependence, satiety), with no lung tar, a little heart
 * damage and mild nausea. Per cigarette Doomed gives: mood +2.0 (x0.75 / 0.5 / 0.25 / 0.125 at dependence stage 1-4),
 * dependence +2.0, satiety 8 / 7 / 6 / 5 minutes (stage 0 / 2 / 3 / 4).
 * <p>
 * The pure liquid is a poison: no pleasure at all, only poisoning, lung and heart damage and a short stop of breathing.
 * The numbers below are for 5 mL.
 */
public final class NicotineDose {

    private static final float CIGARETTES_PER_ML = 0.6f;
    private static final int APNEA_TICKS = 200;

    private NicotineDose() {}

    public static void solution(ServerPlayer sp, DoomedData d, float ml) {
        if (ml <= 0.0f) return;
        float cigarettes = ml * CIGARETTES_PER_ML;
        int stage = d.getNicotineStage();
        d.addHappiness(2.0f * reward(stage) * cigarettes);
        d.setNicotineDependence(d.getNicotineDependence() + 2.0f * Trait.addictionGainMult(d.getTraits()) * cigarettes);
        d.setNicotineSated(Math.max(d.getNicotineSated(), sated(stage) * 60.0f * cigarettes));

        d.addSicknessAmount(2.0f * cigarettes);
        damage(d, Organ.HEART, 0.4f * cigarettes);

        if (d.getOpiateReception() < 0.0f) d.addOpiateDepot(0.5f * cigarettes, 0.2f);
    }

    public static void pure(ServerPlayer sp, DoomedData d, float ml) {
        if (ml <= 0.0f) return;
        float dose = ml / 5.0f;
        d.addToxaemia(45.0f * dose);
        d.addSicknessAmount(45.0f * dose);
        damage(d, Organ.HEART, 18.0f * dose);
        damage(d, Organ.LUNG_LEFT, 15.0f * dose);
        damage(d, Organ.LUNG_RIGHT, 15.0f * dose);
        d.setRespiration(0.0f);
        Apnea.start(sp, Math.round(APNEA_TICKS * Math.min(1.0f, dose)));
    }

    private static void damage(DoomedData d, Organ organ, float amount) {
        OrganState state = d.getOrgan(organ);
        state.setCondition(state.getCondition() - amount);
    }

    private static float reward(int stage) {
        return switch (stage) {
            case 1 -> 0.75f;
            case 2 -> 0.5f;
            case 3 -> 0.25f;
            case 4 -> 0.125f;
            default -> 1.0f;
        };
    }

    private static float sated(int stage) {
        return switch (stage) {
            case 2 -> 7.0f;
            case 3 -> 6.0f;
            case 4 -> 5.0f;
            default -> 8.0f;
        };
    }
}
