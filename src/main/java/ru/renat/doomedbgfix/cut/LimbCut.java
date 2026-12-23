package ru.renat.doomedbgfix.cut;

import net.minecraft.nbt.CompoundTag;

public final class LimbCut {

    public static final int LAYERS = CutLayer.values().length;
    public static final float BONE_KNIT = 0.02f;

    private static final float SKIN_PER_LAYER = 55f;
    private static final float MUSCLE_PER_LAYER = 55f;

    private final float[] done = new float[LAYERS];
    private long woundId;
    private float lastSkin = -1f;
    private float lastMuscle = -1f;

    public float done(CutLayer layer) { return done[layer.ordinal()]; }
    public float[] layers()           { return done.clone(); }
    public long woundId()             { return woundId; }
    public void setWoundId(long id)   { this.woundId = Math.max(0L, id); }

    public void setLayers(float[] values) {
        for (int i = 0; i < LAYERS; i++) done[i] = i < values.length ? CutLayer.clamp01(values[i]) : 0f;
    }

    private CutLayer front() {
        for (CutLayer layer : CutLayer.values()) {
            if (done[layer.ordinal()] < 1f) return layer;
        }
        return null;
    }

    public float position() {
        CutLayer layer = front();
        return layer == null ? 1f : layer.start + done[layer.ordinal()] * layer.span();
    }

    public boolean severed() { return front() == null; }

    public boolean touched() { return total() > 0f; }

    public float total() {
        float sum = 0f;
        for (float v : done) sum += v;
        return sum;
    }

    public boolean saw(float work, CutMath.Tissue tissue) {
        if (!Float.isFinite(work) || work <= 0f) return false;
        boolean progressed = false;
        CutLayer layer = front();
        while (work > 1e-6f && layer != null) {
            int i = layer.ordinal();
            float resistance = CutMath.resistance(position(), tissue);
            float need = (1f - done[i]) * layer.span() * resistance;
            if (work >= need) {
                done[i] = 1f;
                work -= need;
            } else {
                done[i] += work / resistance / layer.span();
                if (done[i] > 0.999f) done[i] = 1f;
                work = 0f;
            }
            progressed = true;
            layer = front();
        }
        return progressed;
    }

    private void close(CutLayer layer, float amount) {
        int i = layer.ordinal();
        done[i] = CutLayer.clamp01(done[i] - amount);
    }

    public void heal(float skinNow, float muscleNow, float scale) {
        if (lastSkin >= 0f) {
            float skin = Math.max(0f, skinNow - lastSkin) * scale;
            float muscle = Math.max(0f, muscleNow - lastMuscle) * scale;
            close(CutLayer.SKIN, skin / SKIN_PER_LAYER);
            close(CutLayer.FAT, skin / SKIN_PER_LAYER);
            close(CutLayer.MUSCLE, muscle / MUSCLE_PER_LAYER);
            close(CutLayer.EXIT, (skin + muscle) / (SKIN_PER_LAYER + MUSCLE_PER_LAYER));
        }
        baseline(skinNow, muscleNow);
    }

    public void baseline(float skinNow, float muscleNow) {
        lastSkin = skinNow;
        lastMuscle = muscleNow;
    }

    public void boneRestored() { done[CutLayer.BONE.ordinal()] = 0f; }

    public void boneHealed(float healed) {
        float left = 1f - CutLayer.clamp01(healed);
        if (left > done(CutLayer.BONE) - BONE_KNIT) return;
        done[CutLayer.BONE.ordinal()] = left;
    }

    public float skinLoss() {
        return 40f * done(CutLayer.SKIN) + 15f * done(CutLayer.FAT) + 40f * done(CutLayer.EXIT);
    }

    public float muscleLoss() {
        return 55f * done(CutLayer.MUSCLE) + 30f * done(CutLayer.EXIT);
    }

    public void reset() {
        for (int i = 0; i < LAYERS; i++) done[i] = 0f;
        woundId = 0L;
        lastSkin = -1f;
        lastMuscle = -1f;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        for (int i = 0; i < LAYERS; i++) t.putFloat("layer" + i, done[i]);
        t.putLong("wound", woundId);
        t.putFloat("lastSkin", lastSkin + 1f);
        t.putFloat("lastMuscle", lastMuscle + 1f);
        return t;
    }

    public void load(CompoundTag t) {
        float old = CutLayer.clamp01(t.getFloat("depth"));
        for (CutLayer layer : CutLayer.values()) {
            int i = layer.ordinal();
            done[i] = CutLayer.clamp01(Math.max(t.getFloat("layer" + i), layer.frac(old)));
        }
        int bone = CutLayer.BONE.ordinal();
        done[bone] = CutLayer.clamp01(Math.max(done[bone], t.getFloat("sawn")));
        woundId = Math.max(0L, t.getLong("wound"));
        lastSkin = t.getFloat("lastSkin") - 1f;
        lastMuscle = t.getFloat("lastMuscle") - 1f;
    }
}
