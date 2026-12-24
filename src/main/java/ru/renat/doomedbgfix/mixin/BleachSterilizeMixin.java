package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.crafting.ChemistryEquipment;
import net.mattlives.doomedmatu.network.C2SChemistryActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.renat.doomedbgfix.bag.Bleach;

import java.util.function.Predicate;

/** Sterilising a machine costs 200 mL of bleach instead of a whole bottle. */
@Mixin(value = C2SChemistryActionPacket.class, remap = false)
public abstract class BleachSterilizeMixin {

    @Redirect(method = "sterilize", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/mattlives/doomedmatu/network/C2SChemistryActionPacket;find(Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Predicate;)I"))
    private static int bg$enoughBleach(ServerPlayer player, Predicate<ItemStack> predicate) {
        if (Bleach.total(player) < Bleach.STERILIZE_ML) return -1;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (Bleach.is(player.getInventory().getItem(i))) return i;
        }
        return -1;
    }

    @Redirect(method = "sterilize", remap = false, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private static void bg$pour(ItemStack bottle, int count, ServerPlayer player, ChemistryEquipment equipment) {
        Bleach.take(player, Bleach.STERILIZE_ML);
    }
}
