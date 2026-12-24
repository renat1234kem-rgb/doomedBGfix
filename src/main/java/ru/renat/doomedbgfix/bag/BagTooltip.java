package ru.renat.doomedbgfix.bag;

import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.mattlives.doomedmatu.registry.DoomedFluids;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.registry.ChemFluids;
import ru.renat.doomedbgfix.server.Sprayer;

import java.util.List;

public final class BagTooltip {

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> tip = event.getToolTip();
        if (BagVolume.isRinger(stack) || isRingerSyringe(stack)) addRingerHint(tip);
        if (Bleach.is(stack)) {
            tip.add(Component.translatable("doomedbgfix.bag.volume", Math.round(Bleach.ml(stack)), Bleach.CAPACITY)
                    .withStyle(ChatFormatting.GRAY));
        }
        if (Sprayer.isTopicalSyringe(stack)) {
            tip.add(Component.translatable("tooltip.doomedbgfix.topical").withStyle(ChatFormatting.GOLD));
        }
        if (!BGConfig.bagPartialUse() || !BagVolume.isBag(stack)) return;
        int cap = BagVolume.capacityMl(stack);
        int ml = BagVolume.mlFor(cap, BagVolume.get(stack));
        tip.add(Component.translatable("doomedbgfix.bag.volume", ml, cap)
                .withStyle(ml > 0 ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
    }

    private static boolean isRingerSyringe(ItemStack stack) {
        if (!(stack.getItem() instanceof FluidSyringeItem)) return false;
        FluidStack fluid = FluidSyringeItem.contents(stack);
        return !fluid.isEmpty() && !ChemFluids.isRedox(fluid)
                && DoomedFluids.drugFor(fluid.getFluid()) == DrugType.RINGERSOLUTION;
    }

    private static void addRingerHint(List<Component> tip) {
        if (!Screen.hasShiftDown()) {
            Component hold = Component.translatable("tooltip.doomedmatu.hold_shift")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC);
            if (tip.stream().noneMatch(line -> line.getString().equals(hold.getString()))) tip.add(hold);
            return;
        }
        for (String line : Component.translatable("doomedbgfix.bag.ringer_hint").getString().split("\n")) {
            tip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
    }
}
