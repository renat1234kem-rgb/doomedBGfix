package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.block.entity.FluidBarrelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import ru.renat.doomedbgfix.registry.SprayerItem;

/** Right click on a fluid barrel with the sprayer draws an external medicine from it. */
public final class SprayerFill {

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || event.getLevel().isClientSide) return;
        ItemStack held = event.getItemStack();
        if (!(held.getItem() instanceof SprayerItem) || !(event.getEntity() instanceof ServerPlayer sp)) return;
        BlockPos pos = event.getPos();
        if (!(event.getLevel().getBlockEntity(pos) instanceof FluidBarrelBlockEntity barrel)) return;

        event.setUseBlock(Event.Result.DENY);
        event.setUseItem(Event.Result.DENY);
        event.setCanceled(true);

        FluidStack offered = barrel.tank().drain(SprayerItem.CAPACITY, IFluidHandler.FluidAction.SIMULATE);
        int moved = offered.isEmpty() ? 0 : Sprayer.fill(held, offered);
        if (moved <= 0) {
            sp.displayClientMessage(Component.translatable("message.doomedbgfix.sprayer.refused"), true);
            return;
        }
        barrel.tank().drain(moved, IFluidHandler.FluidAction.EXECUTE);
        barrel.setChanged();
        BlockState state = event.getLevel().getBlockState(pos);
        event.getLevel().sendBlockUpdated(pos, state, state, 3);
        sp.displayClientMessage(Component.translatable("message.doomedbgfix.sprayer.filled", moved), true);
    }
}
