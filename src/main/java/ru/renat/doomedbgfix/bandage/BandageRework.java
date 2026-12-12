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
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class BandageRework {

    private static final float WRAPPED = 0.9f;
    private static final float LOOSENED = 0.5f;
    private static final float MIN_SEEP = 0.25f;
    private static final long SESSION_TICKS = 200L;

    private record Snapshot(UUID healer, long woundId, float bleeding, float progress) {}

    private static final class Wrap {
        final long woundId;
        float last;
        float spent;
        long until;

        Wrap(long woundId, float last, float spent, long until) {
            this.woundId = woundId;
            this.last = last;
            this.spent = spent;
            this.until = until;
        }
    }

    private static final Map<UUID, Wrap> WRAPS = new HashMap<>();
    private static Snapshot pending;

    private BandageRework() {}

    public static void before(ServerPlayer healer, ServerPlayer patient, BodyPart part) {
        pending = null;
        if (!BGConfig.bandageProgressive() || healer == null || patient == null) return;
        DoomedData data = CutBridge.data(patient);
        if (data == null || !data.isActive()) return;
        WoundRecord wound = WoundLedgerService.selectedOrUrgentDressable(data, part);
        if (wound != null) pending = new Snapshot(healer.getUUID(), wound.id(), wound.bleeding(), wound.dressingProgress());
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

        float quality = BandageProfiles.quality(itemPath(healer.getMainHandItem()));
        float budget = BGConfig.bandageCapacityBase() * quality;
        Wrap wrap = WRAPS.get(snap.healer());
        if (wrap == null || wrap.woundId != snap.woundId() || target < wrap.last - 0.001f) {
            wrap = new Wrap(snap.woundId(), snap.progress(), snap.progress() * budget, 0L);
            WRAPS.put(snap.healer(), wrap);
        }
        wrap.until = healer.serverLevel().getGameTime() + SESSION_TICKS;

        float allowed;
        if (result == CoopMedical.BandageProgressResult.COMPLETED) {
            allowed = Math.max(0f, budget - wrap.spent) + BGConfig.bandageFullWrapBonusUnits() * quality;
            WRAPS.remove(snap.healer());
        } else {
            allowed = Math.min(Math.max(0f, target - wrap.last) * budget, Math.max(0f, budget - wrap.spent));
            wrap.last = target;
            wrap.spent += allowed;
        }

        boolean changed = false;
        float floor = Math.max(0f, snap.bleeding() - allowed);
        if (floor > wound.bleeding()) {
            wound.setBleeding(floor);
            changed = true;
        }
        if (result == CoopMedical.BandageProgressResult.COMPLETED && BGConfig.bandageSoak()
                && wound.dressingProgress() >= WRAPPED && wound.bleeding() > seepLimit()) {
            wound.setDressingProgress(LOOSENED);
            changed = true;
            healer.displayClientMessage(Component.translatable("doomedbgfix.bandage.soaked"), true);
        }
        if (BGConfig.bandageDebug()) {
            healer.sendSystemMessage(Component.literal(String.format(Locale.ROOT,
                    "[bandage] %s target=%.2f wound=%.2f bleed=%.1f (before %.1f, allowed %.1f)",
                    result, target, wound.dressingProgress(), wound.bleeding(), snap.bleeding(), allowed)));
        }
        if (changed) {
            WoundLedgerService.applyProjection(data.getLimb(part));
            DoomedDataUtil.sync(patient);
        }
    }

    public static void tick(ServerPlayer player, DoomedData data) {
        if (data == null || !data.isActive() || player.tickCount % 20 != 0) return;
        float seep = BGConfig.dressedResidualBleedUnits();
        boolean loosen = BGConfig.bandageSoak();
        long now = player.serverLevel().getGameTime();
        boolean sync = false;

        for (BodyPart part : BodyPart.values()) {
            LimbData limb = data.getLimb(part);
            if (limb == null || limb.isDismembered()) continue;

            boolean wrapped = false;
            boolean clotted = false;
            float wrappedBleed = 0f;
            float total = 0f;
            for (WoundRecord w : limb.getWounds()) {
                total += w.bleeding();
                if (w.dressing() == DressingVisual.NONE) continue;
                if (seep > 0f && w.bleeding() > 0f && w.bleeding() <= seep) {
                    w.setBleeding(0f);
                    clotted = true;
                }
                if (w.dressingProgress() >= WRAPPED && !beingWrapped(w.id(), now)) {
                    wrapped = true;
                    wrappedBleed += w.bleeding();
                }
            }
            if (clotted) {
                WoundLedgerService.applyProjection(limb);
                sync = true;
            }
            if (!loosen || !wrapped) continue;

            float unattributed = Math.max(0f, limb.getBleed() - total);
            if (wrappedBleed > seepLimit() || unattributed > MIN_SEEP) {
                loosen(player, data, part, limb);
                sync = true;
            }
        }
        if (sync) DoomedDataUtil.sync(player);
    }

    private static void loosen(ServerPlayer player, DoomedData data, BodyPart part, LimbData limb) {
        WoundLedgerService.reconcileRegion(data, part);
        long now = player.serverLevel().getGameTime();
        for (WoundRecord w : limb.getWounds()) {
            if (w.dressing() != DressingVisual.NONE && w.dressingProgress() >= WRAPPED && !beingWrapped(w.id(), now)) {
                w.setDressingProgress(LOOSENED);
            }
        }
        WoundLedgerService.applyProjection(limb);
        player.displayClientMessage(Component.translatable("doomedbgfix.bandage.soaked"), true);
    }

    private static boolean beingWrapped(long woundId, long now) {
        for (Wrap wrap : WRAPS.values()) {
            if (wrap.woundId == woundId && wrap.until > now) return true;
        }
        return false;
    }

    private static float seepLimit() {
        return Math.max(BGConfig.dressedResidualBleedUnits(), MIN_SEEP);
    }

    public static void forget(UUID player) {
        WRAPS.remove(player);
    }

    public static void clear() {
        WRAPS.clear();
        pending = null;
    }

    private static String itemPath(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id == null ? "" : id.getPath();
    }
}
