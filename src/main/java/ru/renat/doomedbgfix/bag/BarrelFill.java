package ru.renat.doomedbgfix.bag;

import net.mattlives.doomedmatu.block.entity.FluidBarrelBlockEntity;
import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.crafting.AssayData;
import net.mattlives.doomedmatu.registry.DoomedFluids;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.Packets;
import ru.renat.doomedbgfix.registry.BGItems;
import ru.renat.doomedbgfix.registry.ChemFluids;
import ru.renat.doomedbgfix.registry.RingerBagItem;

public final class BarrelFill {

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!BGConfig.barrelFill()) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Level level = event.getLevel();
        if (level.isClientSide) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;

        ItemStack held = event.getItemStack();
        boolean empty = held.is(DoomedItems.EMPTY_BLOOD_BAG.get());
        boolean heldRinger = held.getItem() instanceof RingerBagItem;
        boolean saline = heldRinger || held.getItem() == DoomedItems.SALINE.get();
        if (!empty && !saline) return;

        int missing = empty ? BagVolume.FULL : BagVolume.FULL - BagVolume.get(held);
        if (missing <= 0) return;

        BlockPos pos = event.getPos();
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof FluidBarrelBlockEntity barrel)) return;

        FluidStack in = barrel.tank().getFluid();
        if (in.isEmpty()) return;
        DrugType kind = DoomedFluids.drugFor(in.getFluid());
        if (kind != DrugType.SALINE && kind != DrugType.RINGERSOLUTION) return;
        if (ChemFluids.isOurs(in.getFluid())) return;
        boolean ringerBarrel = kind == DrugType.RINGERSOLUTION;
        if (saline && heldRinger != ringerBarrel) return;

        int perBag = BGConfig.barrelMbPerBag();
        int want = Math.max(1, Math.round(perBag * missing / (float) BagVolume.FULL));
        FluidStack drained = barrel.tank().drain(want, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) return;

        be.setChanged();
        BlockState state = level.getBlockState(pos);
        level.sendBlockUpdated(pos, state, state, 3);

        int units = Math.max(1, Math.round(BagVolume.FULL * drained.getAmount() / (float) perBag));

        if (empty) {
            ItemStack full = new ItemStack(ringerBarrel ? BGItems.RINGER_BAG.get() : DoomedItems.SALINE.get());
            CompoundTag fluid = new CompoundTag();
            fluid.putInt("Amount", drained.getAmount());
            fluid.putString("FluidName", String.valueOf(ForgeRegistries.FLUIDS.getKey(drained.getFluid())));
            if (drained.getTag() != null) fluid.put("Tag", drained.getTag().copy());
            full.getOrCreateTag().put("Fluid", fluid);
            BagVolume.set(full, units);
            if (!sp.isCreative()) held.shrink(1);
            BagVolume.give(sp, full);
        } else {
            BagVolume.set(held, BagVolume.get(held) + units);
        }

        event.setUseBlock(Event.Result.DENY);
        event.setUseItem(Event.Result.DENY);
        event.setCanceled(true);
    }

    /** Answers the client's shift-look at a barrel. */
    public static void report(ServerPlayer sp, BlockPos pos) {
        if (sp.distanceToSqr(pos.getCenter()) > 64.0 || !sp.level().isLoaded(pos)) return;
        if (!(sp.level().getBlockEntity(pos) instanceof FluidBarrelBlockEntity barrel)) return;
        FluidStack fluid = barrel.tank().getFluid().copy();
        boolean assayed = !fluid.isEmpty() && AssayData.has(fluid);
        BGNetwork.send(sp, new Packets.BarrelInfo(pos, fluid, assayed ? AssayData.value(fluid) : -1,
                assayed ? Math.max(0, AssayData.uncertainty(fluid)) : 0));
    }
}
