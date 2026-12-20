package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.body.Organ;
import net.mattlives.doomedmatu.body.OrganState;
import net.mattlives.doomedmatu.body.Trait;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;

/**
 * Pure nicotine through the inhaler: 1 mL counts as one cigarette.
 * Per cigarette Doomed gives: mood +2.0 (x0.75 / 0.5 / 0.25 / 0.125 at dependence stage 1-4), dependence +2.0,
 * satiety 8 / 7 / 6 / 5 minutes (stage 0 / 2 / 3 / 4), lung tar +0.3.
 * The inhaler keeps the mood, dependence and satiety (times the number of cigarettes) and swaps the tar for poisoning,
 * nausea and a little heart damage. While in opiate withdrawal it takes the edge off.
 */
public final class NicotineDose {

    private NicotineDose() {}

    public static void apply(ServerPlayer sp, DoomedData d, float cigarettes) {
        if (cigarettes <= 0.0f) return;
        int stage = d.getNicotineStage();
        d.addHappiness(2.0f * reward(stage) * cigarettes);
        d.setNicotineDependence(d.getNicotineDependence() + 2.0f * Trait.addictionGainMult(d.getTraits()) * cigarettes);
        d.setNicotineSated(Math.max(d.getNicotineSated(), sated(stage) * 60.0f * cigarettes));

        d.addToxaemia(2.0f * cigarettes);
        d.addSicknessAmount(2.4f * cigarettes);
        OrganState heart = d.getOrgan(Organ.HEART);
        heart.setCondition(heart.getCondition() - 0.3f * cigarettes);

        if (d.getOpiateReception() < 0.0f) {
            d.addOpiateDepot(0.5f * cigarettes, 0.2f);
        }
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
