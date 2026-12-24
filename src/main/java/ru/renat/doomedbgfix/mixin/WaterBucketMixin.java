package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.crafting.ItemRequirementPlan;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** A water bucket used as a machine ingredient leaves the empty bucket in its slot. */
@Mixin(value = ItemRequirementPlan.class, remap = false)
public abstract class WaterBucketMixin {

    @Shadow(remap = false)
    @Final
    private int[] physicalSlots;

    @Shadow(remap = false)
    @Final
    private int[] reservedPerSlot;

    @Unique
    private int bg$buckets;

    @Inject(method = "consume", at = @At("HEAD"), remap = false)
    private void bg$remember(List<ItemStack> stacks, CallbackInfoReturnable<Boolean> cir) {
        bg$buckets = 0;
        for (int i = 0; i < physicalSlots.length; i++) {
            int slot = physicalSlots[i];
            if (reservedPerSlot[i] > 0 && slot >= 0 && slot < stacks.size() && stacks.get(slot).is(Items.WATER_BUCKET)) {
                bg$buckets |= 1 << i;
            }
        }
    }

    @Inject(method = "consume", at = @At("RETURN"), remap = false)
    private void bg$returnBuckets(List<ItemStack> stacks, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;
        for (int i = 0; i < physicalSlots.length; i++) {
            if ((bg$buckets & 1 << i) != 0 && stacks.get(physicalSlots[i]).isEmpty()) {
                stacks.set(physicalSlots[i], new ItemStack(Items.BUCKET));
            }
        }
    }
}
