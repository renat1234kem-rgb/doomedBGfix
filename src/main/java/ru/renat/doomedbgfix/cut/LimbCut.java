package ru.renat.doomedbgfix.cut;

import net.minecraft.nbt.CompoundTag;

public final class LimbCut {

    public static final float BONE_KNIT = 0.02f;

    private float depth;
    private float sawn;
    private float muscleSkip;
    private long lastTouchTick;
    private long woundId;
    private float lastSkin = -1f;
    private float lastMuscle = -1f;

    public float depth()        { return depth; }
    public long lastTouchTick() { return lastTouchTick; }
    public long woundId()       { return woundId; }
    public boolean touched()    { return depth > 0f || sawn > 0f; }
    public boolean severed()    { return depth >= 1f; }
    public boolean inBone()     { return depth >= CutLayer.BONE.start; }
    public float boneProgress() { return CutMath.boneProgress(depth); }
    public float sawnBone()     { return sawn; }

    public void planMuscle(float muscleHealth) {
        if (depth <= CutLayer.MUSCLE.start) muscleSkip = CutLayer.clamp01(1f - muscleHealth / 100f);
    }

    private static float skipDone(float v, CutLayer layer, float done) {
        float to = layer.start + done * layer.span();
        return v > layer.start && v < to ? to : v;
    }

    public void setDepth(float d, long tick) {
        float v = CutLayer.clamp01(d);
        v = skipDone(v, CutLayer.MUSCLE, muscleSkip);
        v = skipDone(v, CutLayer.BONE, sawn);
        if (v >= CutLayer.BONE.end) sawn = 1f;
        else if (v > CutLayer.BONE.start) sawn = Math.max(sawn, CutMath.boneProgress(v));
        this.depth = v;
        if (this.depth > 0f) this.lastTouchTick = tick;
    }

    public void setWoundId(long id) { this.woundId = Math.max(0L, id); }

    public void decayByRegen(float skinNow, float muscleNow, float scale) {
        if (lastSkin >= 0f) {
            float regen = Math.max(0f, skinNow - lastSkin) + Math.max(0f, muscleNow - lastMuscle);
            if (regen > 0f) depth = Math.max(0f, depth - regen / 200f * scale);
        }
        lastSkin = skinNow;
        lastMuscle = muscleNow;
    }

    public void closeIfHealed(float skinNow, long now) {
        if (skinNow >= CutMath.SKIN_CLOSED && depth >= CutLayer.FAT.end && now - lastTouchTick > 100L) depth = 0f;
    }

    public void boneRestored() {
        sawn = 0f;
        if (depth > CutLayer.BONE.start) depth = CutLayer.BONE.start;
    }

    public void boneHealed(float healed) {
        float left = 1f - CutLayer.clamp01(healed);
        if (left > sawn - BONE_KNIT) return;
        sawn = left;
        float limit = CutLayer.BONE.start + sawn * CutLayer.BONE.span();
        if (depth > limit) depth = limit;
    }

    public void reset() {
        depth = 0f; sawn = 0f; muscleSkip = 0f; woundId = 0L;
        lastSkin = -1f; lastMuscle = -1f; lastTouchTick = 0L;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putFloat("depth", depth);
        t.putFloat("sawn", sawn);
        t.putFloat("muscleSkip", muscleSkip);
        t.putLong("touch", lastTouchTick);
        t.putLong("wound", woundId);
        return t;
    }

    public void load(CompoundTag t) {
        depth = CutLayer.clamp01(t.getFloat("depth"));
        sawn = CutLayer.clamp01(Math.max(t.getFloat("sawn"),
                t.getBoolean("boneThrough") || depth >= CutLayer.BONE.end ? 1f : CutMath.boneProgress(depth)));
        muscleSkip = CutLayer.clamp01(t.getFloat("muscleSkip"));
        lastTouchTick = t.getLong("touch");
        woundId = Math.max(0L, t.getLong("wound"));
        lastSkin = -1f;
        lastMuscle = -1f;
    }
}
