package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.screen.SeveredExaminationScreen;
import net.mattlives.doomedmatu.client.screen.StatusPanelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import ru.renat.doomedbgfix.net.Packets;

/** Opens the surgery screens and passes server state to the one that is open. */
public final class SurgeryClient {
    private static SurgeryScreen current;

    private SurgeryClient() {}

    public static void open(Packets.OpenCut packet) {
        show(new CutScreen(packet), packet.patientId(), packet.forceInteractive());
    }

    public static void open(Packets.OpenEyeCut packet) {
        show(new EyeCutScreen(packet), packet.patientId(), packet.forceInteractive());
    }

    public static void accept(Packets.CutState packet) {
        if (current instanceof CutScreen screen) screen.accept(packet);
    }

    public static void accept(Packets.EyeCutState packet) {
        if (current instanceof EyeCutScreen screen) screen.accept(packet);
    }

    static void clear(SurgeryScreen screen) {
        if (current == screen) current = null;
    }

    private static void show(SurgeryScreen screen, int patientId, boolean forceInteractive) {
        current = screen;
        Screen open = Minecraft.getInstance().screen;
        if (patientId == -1 && open instanceof StatusPanelScreen panel) {
            panel.openAuthorizedTreatment(screen, forceInteractive);
        } else if (patientId == -1 && open instanceof SeveredExaminationScreen exam) {
            exam.openAuthorizedTreatment(screen, forceInteractive);
        } else {
            Minecraft.getInstance().setScreen(screen);
        }
    }
}
