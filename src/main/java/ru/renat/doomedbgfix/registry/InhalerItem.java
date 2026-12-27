package ru.renat.doomedbgfix.registry;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import ru.renat.doomedbgfix.server.Inhalation;

import javax.annotation.Nullable;
import java.util.List;

public final class InhalerItem extends Item {

    public static final int CAPACITY = 15;
    public static final int DOSE = 5;
    public static final int COOLDOWN_TICKS = 200;
    private static final int USE_TICKS = 32;

    public InhalerItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Nullable
    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable net.minecraft.nbt.CompoundTag nbt) {
        return new FluidHandlerItemStack(stack, CAPACITY) {
            @Override
            public boolean canFillFluidType(FluidStack fluid) {
                return Inhalation.accepts(fluid);
            }

            @Override
            public boolean isFluidValid(int tank, FluidStack fluid) {
                return Inhalation.accepts(fluid);
            }
        };
    }

    public static FluidStack contents(ItemStack stack) {
        return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).map(h -> h.getFluidInTank(0)).orElse(FluidStack.EMPTY);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (contents(stack).isEmpty()) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.doomedbgfix.inhaler.empty"), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return USE_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer sp) {
            if (!sp.getCooldowns().isOnCooldown(this) && Inhalation.dose(sp, sp, stack)) {
                sp.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            }
        }
        return stack;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return target instanceof Player ? InteractionResult.SUCCESS : InteractionResult.PASS;
        if (!(player instanceof ServerPlayer healer) || !(target instanceof ServerPlayer patient)) return InteractionResult.PASS;
        if (healer.getCooldowns().isOnCooldown(this)) return InteractionResult.FAIL;
        if (Inhalation.dose(healer, patient, stack)) healer.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResult.SUCCESS;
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
            tooltip.add(Component.translatable("tooltip.doomedbgfix.inhaler.empty").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.doomedbgfix.inhaler.contents", f.getDisplayName(), f.getAmount(), CAPACITY)
                .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.doomedbgfix.inhaler.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
