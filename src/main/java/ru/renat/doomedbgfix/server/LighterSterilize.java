package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.item.BloodBagItem;
import net.mattlives.doomedmatu.item.EmptyBloodBagItem;
import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.mattlives.doomedmatu.item.SalineItem;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ru.renat.doomedbgfix.config.BGConfig;

public final class LighterSterilize {

    private static boolean sterilizable(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        boolean needle = item instanceof FluidSyringeItem || item instanceof BloodBagItem
                || item instanceof EmptyBloodBagItem || item instanceof SalineItem;
        return needle && FluidSyringeItem.isContaminated(stack);
    }

    @SubscribeEvent
    public void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!BGConfig.lighterSterilize()) return;
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        InteractionHand hand = event.getHand();
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack used = player.getItemInHand(hand);
        ItemStack partner = player.getItemInHand(other);
        ItemStack lighter;
        ItemStack needle;
        InteractionHand lighterHand;
        if (used.is(DoomedItems.LIGHTER.get()) && sterilizable(partner)) {
            lighter = used; needle = partner; lighterHand = hand;
        } else if (partner.is(DoomedItems.LIGHTER.get()) && sterilizable(used)) {
            lighter = partner; needle = used; lighterHand = other;
        } else {
            return;
        }
        if (player.getCooldowns().isOnCooldown(lighter.getItem())) return;
        FluidSyringeItem.setContaminated(needle, false);
        lighter.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(lighterHand));
        player.getCooldowns().addCooldown(lighter.getItem(), 30);
        player.level().playSound(null, player.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.8f, 1.4f);
        player.displayClientMessage(Component.translatable("message.doomedbgfix.lighter_sterilized"), true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
