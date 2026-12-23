package ru.renat.doomedbgfix;

import org.junit.jupiter.api.Test;
import ru.renat.doomedbgfix.cut.CutLayer;
import ru.renat.doomedbgfix.cut.CutMath;
import ru.renat.doomedbgfix.cut.LimbCut;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LimbCutTest {

    private final CutMath.Tissue healthy = CutMath.tissue(100f, 100f, false, true);

    private static LimbCut cut(float... layers) {
        LimbCut c = new LimbCut();
        c.setLayers(layers);
        return c;
    }

    @Test
    void sawingReachesTheEnd() {
        LimbCut c = new LimbCut();
        for (int i = 0; i < 200; i++) c.saw(0.08f, healthy);
        assertTrue(c.severed());
        assertEquals(95f, c.skinLoss(), 1e-3);
        assertEquals(85f, c.muscleLoss(), 1e-3);
    }

    @Test
    void healedSkinIsRecutButBoneStays() {
        LimbCut c = cut(1f, 1f, 1f, 0.4f, 0f);
        c.baseline(45f, 45f);
        c.heal(100f, 50f, 1f);
        assertEquals(0f, c.done(CutLayer.SKIN), 1e-4);
        assertTrue(c.done(CutLayer.MUSCLE) > 0.85f);
        assertEquals(0.4f, c.done(CutLayer.BONE), 1e-4);
        assertEquals(0f, c.position(), 1e-4);
    }

    @Test
    void openLayersAreSkipped() {
        LimbCut c = cut(0f, 0f, 1f, 0.4f, 0f);
        c.saw(0.1f, healthy);
        c.saw(0.13f, healthy);
        assertEquals(1f, c.done(CutLayer.FAT), 1e-4);
        assertTrue(c.position() >= CutLayer.BONE.start + 0.4f * CutLayer.BONE.span());
    }

    @Test
    void boneHealingAndWelding() {
        LimbCut c = cut(1f, 1f, 1f, 1f, 0.5f);
        c.boneHealed(0.001f);
        assertEquals(1f, c.done(CutLayer.BONE), 1e-4);
        c.boneHealed(0.5f);
        assertEquals(0.5f, c.done(CutLayer.BONE), 1e-4);
        c.boneRestored();
        assertEquals(CutLayer.BONE.start, c.position(), 1e-4);
    }
}
