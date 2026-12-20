package ru.renat.doomedbgfix.bag;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ru.renat.doomedbgfix.config.BGConfig;

public final class BagTooltip {

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        if (!BGConfig.bagPartialUse() || !BagVolume.isBag(event.getItemStack())) return;
        if (BagVolume.isRinger(event.getItemStack()) && !event.getToolTip().isEmpty()) {
            event.getToolTip().set(0, Component.translatable("doomedbgfix.bag.ringer_name")
                    .withStyle(ChatFormatting.WHITE));
            event.getToolTip().add(1, Component.translatable("doomedbgfix.bag.ringer_hint").withStyle(ChatFormatting.AQUA));
        }
        int cap = BagVolume.capacityMl(event.getItemStack());
        int ml = BagVolume.mlFor(cap, BagVolume.get(event.getItemStack()));
        event.getToolTip().add(Component.translatable("doomedbgfix.bag.volume", ml, cap)
                .withStyle(ml > 0 ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
    }
}
