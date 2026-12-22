package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.renat.doomedbgfix.registry.RingerBagItem;

/** Same as StatusPanelHeldMixin for the router used on severed limbs. */
@Mixin(targets = "net.mattlives.doomedmatu.client.screen.SeveredTreatmentRouter", remap = false)
public abstract class SeveredRouterHeldMixin {

    @Redirect(method = "routeHeldTreatment(Lnet/mattlives/doomedmatu/client/screen/SeveredTreatmentRouter$Host;"
            + "Lnet/mattlives/doomedmatu/body/BodyPart;Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", ordinal = 7, remap = true),
            remap = false)
    private static Item bg$ringerAsSaline(ItemStack held) {
        Item item = held.getItem();
        return item instanceof RingerBagItem ? DoomedItems.SALINE.get() : item;
    }
}
