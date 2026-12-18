package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.body.PatientSnapshot;
import net.mattlives.doomedmatu.client.screen.AmputationScreen;
import net.mattlives.doomedmatu.client.screen.BandageScreen;
import net.mattlives.doomedmatu.client.screen.CprScreen;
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

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DoomedBGFix.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PatientLive {

    private record Fields(Field patient, Field patientId, Field takenAt) {}

    private static final Map<Class<?>, Fields> CACHE = new HashMap<>();
    private static final Fields NONE = new Fields(null, null, null);

    private PatientLive() {}

    private static boolean supported(Screen screen) {
        return screen instanceof BandageScreen || screen instanceof ReduceDislocationScreen
                || screen instanceof CprScreen || screen instanceof JawReductionScreen
                || screen instanceof SyringeScreen || screen instanceof AmputationScreen;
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
            if (f.patient().get(screen) == null) return;
            DefibLive.poll(f.patientId().getInt(screen));
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }

    public static boolean apply(Screen screen, PatientSnapshot snapshot) {
        if (screen == null || !supported(screen)) return false;
        Fields f = fields(screen);
        if (f == NONE) return false;
        try {
            f.patient().set(screen, snapshot);
            if (f.takenAt() != null) f.takenAt().setLong(screen, System.currentTimeMillis());
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }
}
