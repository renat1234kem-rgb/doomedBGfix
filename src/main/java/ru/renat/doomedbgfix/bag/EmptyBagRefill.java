package ru.renat.doomedbgfix.bag;

import net.mattlives.doomedmatu.block.entity.FluidBarrelBlockEntity;
import net.mattlives.doomedmatu.body.BloodType;
import net.mattlives.doomedmatu.body.ContagionHandler;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.capability.DoomedDataUtil;
import net.mattlives.doomedmatu.item.BloodBagItem;
import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.server.CutBridge;

import java.util.Locale;

public final class EmptyBagRefill {

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (draw(event.getEntity() instanceof ServerPlayer sp ? sp : null, event.getHand(), event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof FluidBarrelBlockEntity) return;
        if (draw(event.getEntity() instanceof ServerPlayer sp ? sp : null, event.getHand(), event.getItemStack())) {
            event.setUseItem(Event.Result.DENY);
            event.setCanceled(true);
        }
    }

    private static boolean draw(ServerPlayer sp, InteractionHand hand, ItemStack stack) {
        if (!BGConfig.ownBloodDraw() || sp == null || sp.level().isClientSide) return false;
        if (hand != InteractionHand.MAIN_HAND || stack.isEmpty() || !stack.is(DoomedItems.EMPTY_BLOOD_BAG.get())) return false;

        DoomedData d = CutBridge.data(sp);
        if (d == null || !d.isActive()) {
            say(sp, "doomedbgfix.refill.no_effect");
            return true;
        }

        float litres = BGConfig.donateLitres();
        if (d.getBloodVolume() - litres < BGConfig.donateBloodFloor()) {
            say(sp, "doomedbgfix.refill.low_volume", fmt(d.getBloodVolume()), fmt(BGConfig.donateBloodFloor()), fmt(litres));
            return true;
        }
        if (d.getRedCellFraction() < BGConfig.donateRbcMin()) {
            say(sp, "doomedbgfix.refill.thin_blood", Math.round(d.getRedCellFraction() * 100f),
                    Math.round(BGConfig.donateRbcMin() * 100f));
            return true;
        }

        BloodType type = d.getBloodType() == BloodType.UNKNOWN ? BloodType.fromUuid(sp.getUUID()) : d.getBloodType();
        d.removeWholeBlood(litres);

        ItemStack full = BloodBagItem.typed(DoomedItems.BLOOD_BAG_HUMAN.get(), type);
        BagVolume.set(full, BagVolume.FULL);
        FluidSyringeItem.addBloodPathogens(full, ContagionHandler.bloodPathogenMask(d));
        if (BGConfig.cleanRefilledBag()) FluidSyringeItem.setContaminated(full, false);

        if (!sp.isCreative()) stack.shrink(1);
        BagVolume.give(sp, full);

        say(sp, "doomedbgfix.refill.done", type.label(), Math.round(litres * 1000f), fmt(litres));
        DoomedDataUtil.sync(sp);
        return true;
    }

    private static String fmt(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static void say(ServerPlayer sp, String key, Object... args) {
        sp.displayClientMessage(Component.translatable(key, args), true);
    }
}
