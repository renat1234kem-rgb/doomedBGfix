package ru.renat.doomedbgfix.bag;

import net.mattlives.doomedmatu.body.BloodType;
import net.mattlives.doomedmatu.body.ContagionHandler;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.capability.DoomedDataUtil;
import net.mattlives.doomedmatu.item.BloodBagItem;
import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.mattlives.doomedmatu.registry.DoomedSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.server.CutBridge;

import java.util.Locale;

public final class EmptyBagRefill {

    /**
     * Only the use-item event: a right click on a chest or a machine must still open it, and a click on any other block
     * ends up here anyway.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (draw(event.getEntity() instanceof ServerPlayer sp ? sp : null, event.getHand(), event.getItemStack())) {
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
        d.setBloodType(type);
        d.removeWholeBlood(litres);

        ItemStack full = BloodBagItem.typed(DoomedItems.BLOOD_BAG_HUMAN.get(), type);
        BloodBagItem.initializeFresh(full, sp.level());
        BagVolume.set(full, BagVolume.FULL);
        // the donor's pathogens always go into the bag; what an earlier use left behind only if refills are not cleaned
        int pathogens = ContagionHandler.bloodPathogenMask(d);
        if (!BGConfig.cleanRefilledBag()) {
            pathogens |= FluidSyringeItem.bloodPathogenMask(stack);
            if (FluidSyringeItem.isPhysicallyContaminated(stack)) FluidSyringeItem.setContaminated(full, true);
        }
        FluidSyringeItem.addBloodPathogens(full, pathogens);

        if (!sp.isCreative()) stack.shrink(1);
        BagVolume.give(sp, full);

        sp.level().playSound(null, sp.blockPosition(), DoomedSounds.SYRINGE.get(), SoundSource.PLAYERS, 0.6f, 0.7f);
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
