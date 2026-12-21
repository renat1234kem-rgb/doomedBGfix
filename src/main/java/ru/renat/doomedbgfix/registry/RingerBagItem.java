package ru.renat.doomedbgfix.registry;

import net.mattlives.doomedmatu.item.SalineItem;
import net.minecraft.world.item.Item;

/**
 * A bag of Ringer's solution. It is a saline bag for everything Doomed does with bags (the identity checks are
 * widened by ItemStackMixin and the held-item routing mixins), but it is its own item with its own sprites.
 */
public final class RingerBagItem extends SalineItem {

    public RingerBagItem() {
        super(new Item.Properties().stacksTo(8));
    }
}
