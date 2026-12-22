package ru.renat.doomedbgfix.server;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ru.renat.doomedbgfix.bag.BagVolume;
import ru.renat.doomedbgfix.bag.RingerBuff;
import ru.renat.doomedbgfix.bandage.BandageRework;

import java.util.UUID;

public final class CutTicker {

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer sp)) return;
        CutSessions.tick(sp);
        EyeCutSessions.tick(sp);
        PhantomNerf.tick(sp, CutBridge.data(sp));
        AmputationAftercare.tick(sp, CutBridge.data(sp));
        BandageRework.tick(sp, CutBridge.data(sp));
        BagVolume.sweep(sp);
        HealthyShock.tick(sp, CutBridge.data(sp));
        LocalAnesthesia.tick(sp, CutBridge.data(sp));
        EthylRedox.tick(sp, CutBridge.data(sp));
        RingerBuff.tick(sp, CutBridge.data(sp));
        NapPose.tick(sp, CutBridge.data(sp));
        StatusSync.tick(sp, CutBridge.data(sp));
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        CutSessions.forget(id);
        EyeCutSessions.forget(id);
        BandageRework.forget(id);
        DefibTuning.forget(id);
        PatientRefresh.forget(id);
        NapPose.forget(id);
        StatusSync.forget(id);
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        CutSessions.clear();
        EyeCutSessions.clear();
        BandageRework.clear();
        DefibTuning.clear();
        PatientRefresh.clear();
        NapPose.clear();
        StatusSync.clear();
    }
}
