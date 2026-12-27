package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ru.renat.doomedbgfix.bag.BagVolume;
import ru.renat.doomedbgfix.bag.RingerBuff;
import ru.renat.doomedbgfix.bandage.BandageRework;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.Packets;

import java.util.UUID;

/** Every per-player tick of the add-on, and the cleanup of its per-player state. */
public final class ServerTicks {

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer sp)) return;
        DoomedData data = CutBridge.data(sp);
        CutSessions.tick(sp);
        EyeCutSessions.tick(sp);
        PhantomNerf.tick(sp, data);
        AmputationAftercare.tick(sp, data);
        BandageRework.tick(sp, data);
        BagVolume.sweep(sp);
        HealthyShock.tick(sp, data);
        LocalAnesthesia.tick(sp, data);
        EthylRedox.tick(sp, data);
        RingerBuff.tick(sp, data);
        if (sp.tickCount % 10 == 0) syncStatus(sp);
    }

    /** Runs after Doomed's own tick so that these values win. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLatePlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer sp)) return;
        DoomedData data = CutBridge.data(sp);
        if (data == null) return;
        AutoPump.sustain(sp, data);
        NapPose.tick(sp, data);
        Apnea.tick(sp, data);
    }

    private static void syncStatus(ServerPlayer sp) {
        int ringer = RingerBuff.ticksLeft(sp);
        int pill = SleepAid.ticksLeft(sp);
        boolean redox = EthylRedox.masking(sp);
        float[] numb = LocalAnesthesia.amounts(sp);
        boolean anyNumb = false;
        for (float ml : numb) anyNumb |= ml > 0f;
        if (ringer > 0 || pill > 0 || redox || anyNumb) BGNetwork.send(sp, new Packets.Status(ringer, pill, redox, numb));
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        CutSessions.forget(id);
        EyeCutSessions.forget(id);
        BandageRework.forget(id);
        DefibTuning.forget(id);
        PatientRefresh.forget(id);
        AutoPump.forget(id);
        NapPose.forget(id);
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        CutSessions.clear();
        EyeCutSessions.clear();
        BandageRework.clear();
        DefibTuning.clear();
        PatientRefresh.clear();
        AutoPump.clear();
        NapPose.clear();
    }
}
