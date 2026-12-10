package ru.renat.doomedbgfix.bandage;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.CoopMedical;
import net.mattlives.doomedmatu.body.DressingVisual;
import net.mattlives.doomedmatu.body.LimbData;
import net.mattlives.doomedmatu.body.WoundLedgerService;
import net.mattlives.doomedmatu.body.WoundRecord;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.capability.DoomedDataUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.server.CutBridge;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BandageRework {

    private static final float WRAPPED = 0.9f;
    private static final float DRY_PER_SECOND = 2.0f;
    private static final float MIN_SEEP = 0.25f;

    private record Snapshot(UUID healer, long woundId, float bleeding) {}

    private static final class Wrap {
        final long woundId;
        float last;
        float spent;

        Wrap(long woundId) {
            this.woundId = woundId;
        }
    }

    private static final Map<UUID, Wrap> WRAPS = new HashMap<>();
    private static final Map<UUID, float[]> SOAK = new HashMap<>();
    private static Snapshot pending;

    private BandageRework() {}

    public static void before(ServerPlayer healer, ServerPlayer patient, BodyPart part) {
        pending = null;
        if (!BGConfig.bandageProgressive() || healer == null || patient == null) return;
        DoomedData data = CutBridge.data(patient);
        if (data == null || !data.isActive()) return;
        WoundRecord wound = WoundLedgerService.selectedOrUrgentDressable(data, part);
        if (wound != null) pending = new Snapshot(healer.getUUID(), wound.id(), wound.bleeding());
    }

    public static void after(ServerPlayer healer, ServerPlayer patient, BodyPart part, float target,
                             CoopMedical.BandageProgressResult result) {
        Snapshot snap = pending;
        pending = null;
        if (snap == null || result == CoopMedical.BandageProgressResult.REJECTED) {
            if (healer != null && result == CoopMedical.BandageProgressResult.REJECTED) WRAPS.remove(healer.getUUID());
            return;
        }
        DoomedData data = CutBridge.data(patient);
        WoundRecord wound = data == null ? null : WoundLedgerService.findExact(data, part, snap.woundId());
        if (wound == null) return;

        Wrap wrap = WRAPS.get(snap.healer());
        if (wrap == null || wrap.woundId != snap.woundId() || target < wrap.last - 0.001f) {
            wrap = new Wrap(snap.woundId());
            WRAPS.put(snap.healer(), wrap);
        }

        float quality = BandageProfiles.quality(itemPath(healer.getMainHandItem()));
        float budget = BGConfig.bandageCapacityBase() * quality;
        float allowed;
        if (result == CoopMedical.BandageProgressResult.COMPLETED) {
            allowed = Math.max(0f, budget - wrap.spent) + BGConfig.bandageFullWrapBonusUnits() * quality;
            WRAPS.remove(snap.healer());
        } else {
            allowed = Math.min(Math.max(0f, target - wrap.last) * budget, Math.max(0f, budget - wrap.spent));
            wrap.last = target;
            wrap.spent += allowed;
        }

        float floor = Math.max(0f, snap.bleeding() - allowed);
        if (floor > wound.bleeding()) {
            wound.setBleeding(floor);
            WoundLedgerService.applyProjection(data.getLimb(part));
            DoomedDataUtil.sync(patient);
        }
    }

    public static void tick(ServerPlayer player, DoomedData data) {
        if (data == null || !data.isActive() || player.tickCount % 20 != 0) return;
        float seep = BGConfig.dressedResidualBleedUnits();
        boolean soaking = BGConfig.bandageSoak();
        float[] meter = SOAK.get(player.getUUID());
        boolean sync = false;
        boolean wet = false;

        for (BodyPart part : BodyPart.values()) {
            LimbData limb = data.getLimb(part);
            if (limb == null || limb.isDismembered()) continue;

            boolean dressed = false;
            boolean wrapped = false;
            boolean clotted = false;
            float wrappedBleed = 0f;
            float total = 0f;
            for (WoundRecord w : limb.getWounds()) {
                total += w.bleeding();
                if (w.dressing() == DressingVisual.NONE) continue;
                dressed = true;
                if (seep > 0f && w.bleeding() > 0f && w.bleeding() <= seep) {
                    w.setBleeding(0f);
                    clotted = true;
                }
                if (w.dressingProgress() >= WRAPPED) {
                    wrapped = true;
                    wrappedBleed += w.bleeding();
                }
            }
            if (clotted) {
                WoundLedgerService.applyProjection(limb);
                sync = true;
            }
            if (!dressed || !wrapped || !soaking) {
                if (meter != null) meter[part.ordinal()] = 0f;
                continue;
            }

            float unattributed = Math.max(0f, limb.getBleed() - total);
            float leak = wrappedBleed + unattributed;
            if (meter == null) {
                meter = new float[BodyPart.values().length];
                SOAK.put(player.getUUID(), meter);
            }
            int i = part.ordinal();
            if (leak > Math.max(seep, MIN_SEEP)) {
                meter[i] += leak;
                if (meter[i] >= BGConfig.bandageSoakCapacity() * BandageProfiles.quality(limb.getDressingVisual())) {
                    soakThrough(player, data, part, limb);
                    meter[i] = 0f;
                    sync = true;
                }
            } else {
                meter[i] = Math.max(0f, meter[i] - DRY_PER_SECOND);
            }
            wet |= meter[i] > 0f;
        }

        if (!wet) SOAK.remove(player.getUUID());
        if (sync) DoomedDataUtil.sync(player);
    }

    private static void soakThrough(ServerPlayer player, DoomedData data, BodyPart part, LimbData limb) {
        WoundLedgerService.reconcileRegion(data, part);
        boolean remaining = false;
        for (WoundRecord w : limb.getWounds()) {
            if (w.dressing() != DressingVisual.NONE && w.dressingProgress() >= WRAPPED) w.setDressing(DressingVisual.NONE);
            remaining |= w.dressing() != DressingVisual.NONE;
        }
        if (!remaining) limb.setDressingTicks(0);
        WoundLedgerService.applyProjection(limb);
        player.displayClientMessage(Component.translatable("doomedbgfix.bandage.soaked"), true);
    }

    public static void forget(UUID player) {
        WRAPS.remove(player);
        SOAK.remove(player);
    }

    public static void clear() {
        WRAPS.clear();
        SOAK.clear();
        pending = null;
    }

    private static String itemPath(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id == null ? "" : id.getPath();
    }
}
