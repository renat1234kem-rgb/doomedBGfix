package ru.renat.doomedbgfix;

import org.junit.jupiter.api.Test;
import ru.renat.doomedbgfix.cut.CutLayer;
import ru.renat.doomedbgfix.cut.CutMath;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CutMathTest {

    private final CutMath.Tissue healthy = CutMath.tissue(100f, 100f, false, true);

    @Test
    void totalWorkIsCloseToVanilla() {
        float work = CutMath.remainingWork(0f, healthy);
        assertTrue(work > 2.0f && work < 2.5f, "work=" + work);
    }

    @Test
    void softTissuePainScalesWithMultiplier() {
        float low = CutMath.pain(0.1f, 0.1f, 1f, 1f);
        float high = CutMath.pain(0.1f, 0.1f, 1f, 2.5f);
        assertEquals(low * 2.5f, high, 1e-4);
        assertEquals(CutMath.pain(0.5f, 0.1f, 1f, 1f), CutMath.pain(0.5f, 0.1f, 1f, 9f), 1e-4);
    }

    @Test
    void boneBoundariesMatchVanilla() {
        assertEquals(0.34f, CutLayer.BONE.start, 1e-4);
        assertEquals(0.66f, CutLayer.BONE.end, 1e-4);
        assertEquals(4.5f, CutLayer.BONE.resistance, 1e-4);
    }

    @Test
    void boneCreditShrinksWithDepth() {
        assertEquals(36000, CutMath.boneCredit(0f, 36000));
        assertEquals(18000, CutMath.boneCredit(0.5f, 36000));
        assertEquals(0, CutMath.boneCredit(1f, 36000));
    }

    @Test
    void bleedingGrowsWithDepth() {
        assertTrue(CutMath.bleedTarget(0.05f, 1f) < CutMath.bleedTarget(0.3f, 1f));
        assertTrue(CutMath.bleedTarget(0.3f, 1f) <= 100f);
    }
}
