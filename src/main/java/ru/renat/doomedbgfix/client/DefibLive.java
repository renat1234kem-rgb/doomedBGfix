package ru.renat.doomedbgfix.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.S2CPatientStatePacket;

public final class DefibLive {

    private static final long POLL_MS = 700L;
    private static long lastPoll;

    private DefibLive() {}

    public static void accept(S2CPatientStatePacket packet) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof PatientHolder holder) holder.bg$setPatient(packet.snapshot());
        else PatientLive.apply(screen, packet.snapshot());
    }

    public static void poll(int patientId) {
        if (patientId == -1) return;
        long now = System.currentTimeMillis();
        if (now - lastPoll < POLL_MS) return;
        lastPoll = now;
        BGNetwork.sendPatientRefresh(patientId);
    }
}
