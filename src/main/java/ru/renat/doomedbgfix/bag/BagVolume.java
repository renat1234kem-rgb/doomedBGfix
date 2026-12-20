package ru.renat.doomedbgfix.bag;

import net.mattlives.doomedmatu.body.ContagionHandler;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.item.BloodBagItem;
import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class BagVolume {

    public static final String TAG = "BGFixBagMl";
    public static final int FULL = 100;

    private static final float BLOOD_LITRES = 0.75f;
    private static final float SALINE_LITRES = 0.5f;

    private BagVolume() {}

    public static boolean isBlood(ItemStack s) {
        return !s.isEmpty() && s.getItem() instanceof BloodBagItem;
    }

    public static boolean isSaline(ItemStack s) {
        return !s.isEmpty() && s.is(DoomedItems.SALINE.get());
    }

    /** A saline bag that was filled from a Ringer's solution barrel (the bag stores the fluid it was filled with). */
    public static boolean isRinger(ItemStack s) {
        if (!isSaline(s) || !s.hasTag()) return false;
        String name = s.getTag().getCompound("Fluid").getString("FluidName");
        if (name.isEmpty()) return false;
        net.minecraft.world.level.material.Fluid f =
            net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(new net.minecraft.resources.ResourceLocation(name));
        return f != null && !ru.renat.doomedbgfix.registry.ChemFluids.isOurs(f)
            && net.mattlives.doomedmatu.registry.DoomedFluids.drugFor(f) == net.mattlives.doomedmatu.body.DrugType.RINGERSOLUTION;
    }

    public static boolean isBag(ItemStack s) {
        return isBlood(s) || isSaline(s);
    }

    public static int get(ItemStack s) {
        CompoundTag tag = s.getTag();
        if (tag == null || !tag.contains(TAG)) return FULL;
        return Math.max(0, Math.min(FULL, tag.getInt(TAG)));
    }

    public static void set(ItemStack s, int units) {
        int v = Math.max(0, Math.min(FULL, units));
        if (v == FULL) s.removeTagKey(TAG);
        else s.getOrCreateTag().putInt(TAG, v);
    }

    public static int capacityMl(ItemStack s) {
        return Math.round((isBlood(s) ? BLOOD_LITRES : SALINE_LITRES) * 1000f);
    }

    public static int mlFor(int capacityMl, int units) {
        return Math.round(capacityMl * units / (float) FULL);
    }

    public static int consume(ServerPlayer player, DoomedData patient, ItemStack stack, int use) {
        int left = Math.max(0, get(stack) - use);
        boolean blood = isBlood(stack);
        int mask = blood ? FluidSyringeItem.bloodPathogenMask(stack) | ContagionHandler.bloodPathogenMask(patient) : 0;

        ItemStack bag = stack.getCount() > 1 ? stack.split(1) : stack;
        if (left > 0) {
            set(bag, left);
            if (bag != stack) give(player, bag);
            return left;
        }
        if (bag == stack) stack.shrink(1);
        give(player, emptied(blood, mask));
        return 0;
    }

    public static void sweep(ServerPlayer player) {
        if (player.tickCount % 20 != 0) return;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty() || !isBag(s) || get(s) != 0) continue;
            boolean blood = isBlood(s);
            ItemStack empty = emptied(blood, blood ? FluidSyringeItem.bloodPathogenMask(s) : 0);
            empty.setCount(s.getCount());
            inv.setItem(i, empty);
        }
    }

    private static ItemStack emptied(boolean blood, int mask) {
        ItemStack empty = new ItemStack(DoomedItems.EMPTY_BLOOD_BAG.get());
        FluidSyringeItem.setContaminated(empty, blood);
        if (blood) FluidSyringeItem.addBloodPathogens(empty, mask);
        return empty;
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}
