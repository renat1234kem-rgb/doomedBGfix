package ru.renat.doomedbgfix.medicine;

import net.mattlives.doomedmatu.item.BloodBagItem;
import net.mattlives.doomedmatu.item.DressingItem;
import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.mattlives.doomedmatu.item.ItemInfo;
import net.mattlives.doomedmatu.item.LimbMedItem;
import net.mattlives.doomedmatu.item.SalineItem;
import net.mattlives.doomedmatu.item.SyringeItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class MedicineFilter {

    private static final TagKey<Item> EXTRA = TagKey.create(Registries.ITEM, new ResourceLocation("doomedbgfix", "medicine"));

    private MedicineFilter() {}

    public static boolean isMedical(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item instanceof LimbMedItem || item instanceof ru.renat.doomedbgfix.registry.SprayerItem || item instanceof DressingItem || item instanceof SyringeItem
                || item instanceof FluidSyringeItem || item instanceof BloodBagItem || item instanceof SalineItem
                || ItemInfo.hasTag(stack, "medical") || stack.is(EXTRA);
    }
}
