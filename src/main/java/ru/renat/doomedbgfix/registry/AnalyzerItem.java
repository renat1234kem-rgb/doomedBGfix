package ru.renat.doomedbgfix.registry;

import net.mattlives.doomedmatu.crafting.ChemistryEquipmentState;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** A hand-held assay for barrels. It keeps its own calibration, stored like a machine's. */
public final class AnalyzerItem extends Item {

    private static final String KEY = "Equipment";

    public AnalyzerItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public static ChemistryEquipmentState state(ItemStack stack) {
        ChemistryEquipmentState state = new ChemistryEquipmentState();
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(KEY)) state.load(tag.getCompound(KEY));
        return state;
    }

    public static void setCalibration(ItemStack stack, int calibration, float drift) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Calibration", Mth.clamp(calibration, 0, 100));
        tag.putFloat("CalibrationDrift", Mth.clamp(drift, -12.0f, 12.0f));
        stack.getOrCreateTag().put(KEY, tag);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * state(stack).calibration() / 100.0f);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(state(stack).calibration() / 300.0f, 1.0f, 1.0f);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.doomedbgfix.analyzer.calibration", state(stack).calibration())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.doomedbgfix.analyzer.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
