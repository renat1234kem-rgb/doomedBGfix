package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.BoneState;
import net.mattlives.doomedmatu.body.CoopMedical;
import net.mattlives.doomedmatu.body.DismemberService;
import net.mattlives.doomedmatu.body.HandFunctionService;
import net.mattlives.doomedmatu.body.LimbData;
import net.mattlives.doomedmatu.body.PatientSnapshot;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.capability.DoomedDataUtil;
import net.mattlives.doomedmatu.config.DoomedConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.cut.CutCapability;
import ru.renat.doomedbgfix.cut.CutMath;
import ru.renat.doomedbgfix.cut.CutProgress;
import ru.renat.doomedbgfix.cut.LimbCut;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.Packets;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CutSessions {

    private static final class Session {
        final long token;
        final int patientId;
        final BodyPart part;
        final DismemberService.CutTool tool;
        final boolean self;
        long lastInputTick;

        Session(long token, int patientId, BodyPart part, DismemberService.CutTool tool, boolean self, long tick) {
            this.token = token;
            this.patientId = patientId;
            this.part = part;
            this.tool = tool;
            this.self = self;
            this.lastInputTick = tick;
        }
    }

    private static final Map<UUID, Session> BY_OPERATOR = new HashMap<>();

    private CutSessions() {}

    public static boolean openSelf(ServerPlayer player, BodyPart part, boolean forceInteractive) {
        DoomedData data = CutBridge.data(player);
        DismemberService.CutTool tool = DismemberService.cutTool(player.getMainHandItem());
        if (data == null || !data.isActive() || !DismemberService.isAmputatable(part)
                || data.getLimb(part).isDismembered() || tool == null
                || !HandFunctionService.canPerformTwoHanded(player)) {
            return false;
        }
        start(player, player, -1, part, tool, forceInteractive);
        return true;
    }

    public static boolean openCoop(ServerPlayer healer, ServerPlayer patient, BodyPart part,
                                   DismemberService.CutTool authorizedTool, boolean forceInteractive) {
        DoomedData pd = CutBridge.data(patient);
        if (!DoomedConfig.crossPlayerAmputation() || pd == null || !pd.isActive()
                || !DismemberService.isAmputatable(part) || pd.getLimb(part).isDismembered()
                || authorizedTool == null
                || DismemberService.cutTool(healer.getMainHandItem()) != authorizedTool
                || !HandFunctionService.canPerformTwoHanded(healer)
                || healer.distanceToSqr(patient) > 36.0 || !healer.hasLineOfSight(patient)) {
            return false;
        }
        start(healer, patient, patient.getId(), part, authorizedTool, forceInteractive);
        return true;
    }

    private static void start(ServerPlayer operator, ServerPlayer patient, int patientId, BodyPart part,
                              DismemberService.CutTool tool, boolean forceInteractive) {
        long token = operator.getRandom().nextLong();
        if (token == 0L) token = 1L;
        long now = operator.serverLevel().getGameTime();
        BY_OPERATOR.put(operator.getUUID(), new Session(token, patientId, part, tool, operator == patient, now));

        DoomedData pd = CutBridge.data(patient);
        LimbCut cut = CutCapability.cut(patient, part);
        LimbData limb = pd.getLimb(part);

        cut.heal(limb.getSkinHealth(), limb.getMuscleHealth(), BGConfig.decayScale());
        CutBone.tick(pd, part, cut);

        BGNetwork.send(operator, new Packets.OpenCut(part.ordinal(), patientId, token, cut.layers(),
                tool.ordinal(), Packets.LimbView.of(pd, part), PatientSnapshot.of(pd), forceInteractive));
    }

    public static void work(ServerPlayer operator, long token, int partOrdinal, float work, int reversals, float contact) {
        Session session = BY_OPERATOR.get(operator.getUUID());
        if (session == null || session.token != token || partOrdinal < 0 || partOrdinal >= BodyPart.VALUES.length) return;
        BodyPart part = BodyPart.VALUES[partOrdinal];
        if (part != session.part) return;

        ServerPlayer patient = session.self ? operator : CoopMedical.resolvePatient(operator, session.patientId);
        if (!valid(operator, patient, session)) {
            BY_OPERATOR.remove(operator.getUUID());
            BGNetwork.send(operator, new Packets.CutState(partOrdinal, session.patientId, token,
                    new float[LimbCut.LAYERS], false, false, null));
            return;
        }
        long now = operator.serverLevel().getGameTime();
        long delta = Math.max(1L, now - session.lastInputTick);
        session.lastInputTick = now;

        DoomedData pd = CutBridge.data(patient);
        DoomedData od = CutBridge.data(operator);
        LimbCut cut = CutCapability.cut(patient, part);
        LimbData limb = pd.getLimb(part);

        float rateCap = CutMath.WORK_PER_STROKE * (float) delta / 5f;
        float clamped = Mth.clamp(work, 0f, Math.min(BGConfig.maxWorkPerPacket(), rateCap));
        float effort = od == null || !od.isActive() ? 1f : CutMath.effort(od.getConsciousness(), od.getPain());
        float speed = BGConfig.workPerSecond() / CutMath.WORK_PER_SECOND;
        float applied = clamped * effort * CutMath.technique(reversals, contact) * speed;

        cut.heal(limb.getSkinHealth(), limb.getMuscleHealth(), BGConfig.decayScale());
        CutBone.tick(pd, part, cut);

        CutMath.Tissue tissue = new CutMath.Tissue(limb.getSkinHealth(), limb.getMuscleHealth(),
                limb.getBone() == BoneState.FRACTURED, CutBridge.saw(session.tool), BGConfig.boneResistanceScale());

        if (cut.saw(applied, tissue)) {
            float after = cut.position();
            CutWounds.apply(pd, part, cut, CutBridge.toolBleed(session.tool), CutBridge.toolContamination(session.tool));
            float pain = CutMath.pain(after, applied, CutBridge.toolPain(session.tool), BGConfig.softTissuePainScale()) * BGConfig.painScale();
            pain *= 1.0f - CutBridge.analgesia(pd);
            limb.setPain(limb.getPain() + pain);
            CutBone.onCut(pd, part, cut);
            cut.baseline(limb.getSkinHealth(), limb.getMuscleHealth());
            pd.setAdrenaline(Math.max(pd.getAdrenaline(), 25.0f));
        }

        boolean severed = false;
        if (cut.severed()) {
            severed = finish(operator, patient, pd, session);
        } else {
            DoomedDataUtil.sync(patient);
        }

        BGNetwork.send(operator, new Packets.CutState(partOrdinal, session.patientId, token,
                cut.layers(), !severed, severed, Packets.LimbView.of(pd, part)));
    }

    private static boolean finish(ServerPlayer operator, ServerPlayer patient, DoomedData pd, Session session) {
        BodyPart part = session.part;
        boolean done = DismemberService.performOn(operator, patient, pd, part, session.tool);
        if (!done) return false;

        if (session.self) pd.addTrauma(-20.0f * CutBridge.toolPain(session.tool));

        AmputationAftercare.scaleStumpBleed(pd, part);
        CutProgress progress = CutCapability.get(patient).orElse(null);
        if (progress != null) {
            for (BodyPart distal : part.distalIncludingSelf()) progress.get(distal).reset();
        }
        BY_OPERATOR.remove(operator.getUUID());
        DoomedDataUtil.sync(patient);
        return true;
    }

    public static void stop(ServerPlayer operator, long token) {
        Session session = BY_OPERATOR.get(operator.getUUID());
        if (session != null && session.token == token) BY_OPERATOR.remove(operator.getUUID());
    }

    private static boolean valid(ServerPlayer operator, ServerPlayer patient, Session session) {
        if (operator == null || patient == null || !operator.isAlive() || !patient.isAlive()) return false;
        if (!session.self && !DoomedConfig.crossPlayerAmputation()) return false;
        if (DismemberService.cutTool(operator.getMainHandItem()) != session.tool) return false;
        if (!HandFunctionService.canPerformTwoHanded(operator)) return false;
        if (!session.self && (operator.distanceToSqr(patient) > 36.0 || !operator.hasLineOfSight(patient))) return false;
        DoomedData pd = CutBridge.data(patient);
        return pd != null && pd.isActive() && !pd.getLimb(session.part).isDismembered();
    }

    public static void tick(ServerPlayer player) {
        DoomedData data = CutBridge.data(player);
        if (data == null || !data.isActive()) return;
        CutProgress progress = CutCapability.get(player).orElse(null);
        if (progress == null) return;
        long now = player.serverLevel().getGameTime();

        Session session = BY_OPERATOR.get(player.getUUID());
        if (session != null && now - session.lastInputTick > BGConfig.idleTimeoutTicks()) {
            BY_OPERATOR.remove(player.getUUID());
            session = null;
        }

        for (Map.Entry<BodyPart, LimbCut> entry : progress.all().entrySet()) {
            BodyPart part = entry.getKey();
            LimbCut cut = entry.getValue();
            if (!cut.touched()) continue;
            LimbData limb = data.getLimb(part);
            if (limb.isDismembered()) {
                cut.reset();
                continue;
            }
            cut.heal(limb.getSkinHealth(), limb.getMuscleHealth(), BGConfig.decayScale());
            CutBone.tick(data, part, cut);
            if (!cut.touched() && CutWounds.find(data, part, cut) == null) cut.reset();
            // only while operating on oneself: these are this player's layers, not a coop patient's
            if (session != null && session.self && session.part == part && now % 20L == 0L) {
                BGNetwork.send(player, new Packets.CutState(part.ordinal(), session.patientId,
                        session.token, cut.layers(), true, false, Packets.LimbView.of(data, part)));
            }
        }
    }

    public static void forget(UUID player) {
        BY_OPERATOR.remove(player);
    }

    public static void clear() {
        BY_OPERATOR.clear();
    }
}
