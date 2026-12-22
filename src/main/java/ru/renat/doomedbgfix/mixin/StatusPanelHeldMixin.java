package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.client.screen.StatusPanelScreen;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.renat.doomedbgfix.registry.RingerBagItem;

/** routeHeldTreatment compares held.getItem() with the saline item (the 8th getItem call); a Ringer bag counts as saline there. */
@Mixin(value = StatusPanelScreen.class, remap = false)
public abstract class StatusPanelHeldMixin {

    @Redirect(method = "routeHeldTreatment(Lnet/mattlives/doomedmatu/body/BodyPart;Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", ordinal = 7, remap = true),
            remap = false)
    private Item bg$ringerAsSaline(ItemStack held) {
        Item item = held.getItem();
        return item instanceof RingerBagItem ? DoomedItems.SALINE.get() : item;
    }
}
