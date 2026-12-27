package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.capability.DoomedDataUtil;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.renat.doomedbgfix.DoomedBGFix;

@Mod.EventBusSubscriber(modid = DoomedBGFix.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SleepAid {

    private static final String KEY = "bgfix_pill_until";
    private static final float ENERGY_COST = 50.0f;
    private static final long BUFF_TICKS = 2400L;

    private SleepAid() {}

    public static int ticksLeft(ServerPlayer sp) {
        return (int) Math.max(0L, sp.getPersistentData().getLong(KEY) - sp.level().getGameTime());
    }

    public static boolean active(ServerPlayer sp) {
        return ticksLeft(sp) > 0;
    }

    @SubscribeEvent
    public static void onFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer sp) || !event.getItem().is(DoomedItems.SLEEPINGPILLS.get())) return;
        DoomedData data = CutBridge.data(sp);
        if (data == null || !data.isActive()) return;
        data.addEnergy(-ENERGY_COST);
        sp.getPersistentData().putLong(KEY, sp.level().getGameTime() + BUFF_TICKS);
        DoomedDataUtil.sync(sp);
    }
}
