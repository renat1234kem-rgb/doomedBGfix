package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ru.renat.doomedbgfix.config.BGConfig;

/** The lighter lights things exactly like flint and steel (it wears like one: 1 durability per use). */
public final class LighterIgnite {

    @SubscribeEvent
    public void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!BGConfig.lighterIgnites()) return;
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || !stack.is(DoomedItems.LIGHTER.get())) return;
        InteractionHand other = event.getHand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (LighterSterilize.isNeedleItem(player.getItemInHand(other))) return;
        InteractionResult result = Items.FLINT_AND_STEEL.useOn(new UseOnContext(player, event.getHand(), event.getHitVec()));
        if (result.consumesAction()) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }
}
