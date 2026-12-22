package ru.renat.doomedbgfix.cut;

import net.minecraft.nbt.CompoundTag;

public final class LimbCut {

    public static final float BONE_KNIT = 0.02f;

    private float depth;
    private long lastTouchTick;
    private long woundId;
    private boolean boneThrough;
    private float lastSkin = -1f;
    private float lastMuscle = -1f;

    public float depth()        { return depth; }
    public long lastTouchTick() { return lastTouchTick; }
    public long woundId()       { return woundId; }
    public boolean touched()    { return depth > 0f; }
    public boolean severed()    { return depth >= 1f; }
    public boolean inBone()     { return depth >= CutLayer.BONE.start; }
    public float boneProgress() { return CutMath.boneProgress(depth); }

    public boolean boneThrough() { return boneThrough; }

    public void setDepth(float d, long tick) {
        float v = CutLayer.clamp01(d);
        if (v >= CutLayer.BONE.end) boneThrough = true;
        else if (boneThrough && v > CutLayer.BONE.start) v = CutLayer.BONE.end;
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
        boneThrough = false;
        if (depth > CutLayer.BONE.start) depth = CutLayer.BONE.start;
    }

    public void boneHealed(float healed) {
        if (boneThrough && healed < BONE_KNIT) return;
        boneThrough = false;
        float target = CutLayer.BONE.start + (1f - CutLayer.clamp01(healed)) * CutLayer.BONE.span();
        if (depth > target) depth = target;
    }

    public void reset() {
        depth = 0f; woundId = 0L; boneThrough = false;
        lastSkin = -1f; lastMuscle = -1f; lastTouchTick = 0L;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putFloat("depth", depth);
        t.putLong("touch", lastTouchTick);
        t.putLong("wound", woundId);
        t.putBoolean("boneThrough", boneThrough);
        return t;
    }

    public void load(CompoundTag t) {
        depth = CutLayer.clamp01(t.getFloat("depth"));
        lastTouchTick = t.getLong("touch");
        woundId = Math.max(0L, t.getLong("wound"));
        boneThrough = t.getBoolean("boneThrough") || depth >= CutLayer.BONE.end;
        lastSkin = -1f;
        lastMuscle = -1f;
    }
}
