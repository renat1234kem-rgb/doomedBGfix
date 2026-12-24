package ru.renat.doomedbgfix.registry;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import ru.renat.doomedbgfix.server.Sprayer;

import javax.annotation.Nullable;
import java.util.List;

public final class SprayerItem extends Item {

    public static final int CAPACITY = 150;
    public static final int DOSE = 10;
    private static final String KEY = "Fluid";

    public SprayerItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public static FluidStack contents(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(KEY) ? FluidStack.EMPTY : FluidStack.loadFluidStackFromNBT(tag.getCompound(KEY));
    }

    public static void setContents(ItemStack stack, FluidStack fluid) {
        if (fluid.isEmpty()) stack.removeTagKey(KEY);
        else stack.getOrCreateTag().put(KEY, fluid.writeToNBT(new CompoundTag()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer sp) {
            if (sp.isShiftKeyDown()) Sprayer.empty(sp, stack);
            else Sprayer.pourOffhand(sp, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !contents(stack).isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * Math.min(CAPACITY, contents(stack).getAmount()) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x6FC3E8;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        FluidStack f = contents(stack);
        if (f.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.doomedbgfix.sprayer.empty").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.doomedbgfix.inhaler.contents", f.getDisplayName(), f.getAmount(), CAPACITY)
                    .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.doomedbgfix.sprayer.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
