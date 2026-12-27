package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.client.screen.AedScreen;
import net.mattlives.doomedmatu.client.screen.AmputationScreen;
import net.mattlives.doomedmatu.client.screen.BandageScreen;
import net.mattlives.doomedmatu.client.screen.CprScreen;
import net.mattlives.doomedmatu.client.screen.DefibScreen;
import net.mattlives.doomedmatu.client.screen.JawReductionScreen;
import net.mattlives.doomedmatu.client.screen.ReduceDislocationScreen;
import net.mattlives.doomedmatu.client.screen.SyringeScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.Packets;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

/** Keeps the patient snapshot of an open coop screen fresh: asks the server while it is open. */
@Mod.EventBusSubscriber(modid = DoomedBGFix.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PatientLive {

    private static final long POLL_MS = 700L;

    private record Fields(Field patient, Field patientId, Field takenAt) {}

    private static final Map<Class<?>, Fields> CACHE = new HashMap<>();
    private static final Fields NONE = new Fields(null, null, null);

    private static long lastPoll;

    private PatientLive() {}

    private static boolean supported(Screen screen) {
        return screen instanceof BandageScreen || screen instanceof ReduceDislocationScreen
                || screen instanceof CprScreen || screen instanceof JawReductionScreen
                || screen instanceof SyringeScreen || screen instanceof AmputationScreen
                || screen instanceof DefibScreen || screen instanceof AedScreen;
    }

    private static Field field(Class<?> c, String name) {
        try {
            Field f = c.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Fields fields(Screen screen) {
        return CACHE.computeIfAbsent(screen.getClass(), c -> {
            Field p = field(c, "patient");
            Field id = field(c, "patientId");
            return p == null || id == null ? NONE : new Fields(p, id, field(c, "snapshotAtMs"));
        });
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Screen screen = Minecraft.getInstance().screen;
        if (screen == null || !supported(screen)) return;
        Fields f = fields(screen);
        if (f == NONE) return;
        try {
            long now = System.currentTimeMillis();
            if (f.patient().get(screen) == null || now - lastPoll < POLL_MS) return;
            int patientId = f.patientId().getInt(screen);
            if (patientId == -1) return;
            lastPoll = now;
            BGNetwork.toServer(new Packets.RefreshPatient(patientId));
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }

    public static void accept(Packets.PatientState packet) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen == null || !supported(screen)) return;
        Fields f = fields(screen);
        if (f == NONE) return;
        try {
            f.patient().set(screen, packet.snapshot());
            if (f.takenAt() != null) f.takenAt().setLong(screen, System.currentTimeMillis());
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }
}
