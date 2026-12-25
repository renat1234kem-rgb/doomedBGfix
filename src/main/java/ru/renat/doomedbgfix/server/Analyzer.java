package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.block.entity.FluidBarrelBlockEntity;
import net.mattlives.doomedmatu.crafting.AssayData;
import net.mattlives.doomedmatu.crafting.ChemistryEquipment;
import net.mattlives.doomedmatu.crafting.ChemistryEquipmentState;
import net.mattlives.doomedmatu.fluid.ChemistryFluidData;
import net.mattlives.doomedmatu.fluid.Purity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import ru.renat.doomedbgfix.registry.AnalyzerItem;

/** Right click with the analyzer: a barrel is assayed, a machine lends its calibration. */
public final class Analyzer {

    private static final int SAMPLE_MB = 10;

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || event.getLevel().isClientSide) return;
        ItemStack held = event.getItemStack();
        if (!(held.getItem() instanceof AnalyzerItem) || !(event.getEntity() instanceof ServerPlayer sp)) return;
        BlockPos pos = event.getPos();
        BlockEntity be = event.getLevel().getBlockEntity(pos);
        if (be instanceof FluidBarrelBlockEntity barrel) {
            analyze(sp, held, barrel, pos);
        } else if (be instanceof ChemistryEquipment machine) {
            calibrate(sp, held, machine.chemistryState(), pos);
        } else {
            return;
        }
        event.setUseBlock(Event.Result.DENY);
        event.setUseItem(Event.Result.DENY);
        event.setCanceled(true);
    }

    private static void calibrate(ServerPlayer sp, ItemStack analyzer, ChemistryEquipmentState machine, BlockPos pos) {
        AnalyzerItem.setCalibration(analyzer, machine.calibration(), machine.calibrationDrift());
        sp.level().playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.4f, 1.6f);
        say(sp, "message.doomedbgfix.analyzer.calibrated", machine.calibration());
    }

    private static void analyze(ServerPlayer sp, ItemStack analyzer, FluidBarrelBlockEntity barrel, BlockPos pos) {
        if (sp.getCooldowns().isOnCooldown(analyzer.getItem())) return;
        FluidStack fluid = barrel.tank().getFluid();
        if (fluid.isEmpty() || fluid.getAmount() < SAMPLE_MB) {
            say(sp, "message.doomedbgfix.analyzer.too_little", SAMPLE_MB);
            return;
        }
        int purity = Purity.inspectionValue(fluid);
        int contamination = Math.max(ChemistryFluidData.chemical(fluid), ChemistryFluidData.microbial(fluid));
        barrel.tank().drain(SAMPLE_MB, IFluidHandler.FluidAction.EXECUTE);

        // Doomed's own formula: the spread depends on Intelligence and calibration.
        ChemistryEquipmentState state = AnalyzerItem.state(analyzer);
        state.assay(sp, purity, contamination, sp.getRandom());
        FluidStack left = barrel.tank().getFluid();
        if (!left.isEmpty()) AssayData.set(left, state);
        barrel.setChanged();
        BlockState block = sp.level().getBlockState(pos);
        sp.level().sendBlockUpdated(pos, block, block, 3);

        // Each sample wears the calibration the way a batch wears a machine's.
        float drift = state.calibrationDrift() + (sp.getRandom().nextFloat() - 0.5f) * 0.7f;
        AnalyzerItem.setCalibration(analyzer, state.calibration() - 1, Mth.clamp(drift, -12.0f, 12.0f));
        sp.getCooldowns().addCooldown(analyzer.getItem(), 20);
        sp.level().playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.6f, 1.5f);
        say(sp, "message.doomedbgfix.analyzer.result", state.assayedPurity(), state.assayPurityUncertainty(),
                state.assayedContamination(), state.assayContaminationUncertainty());
    }

    private static void say(ServerPlayer sp, String key, Object... args) {
        sp.displayClientMessage(Component.translatable(key, args), true);
    }
}
