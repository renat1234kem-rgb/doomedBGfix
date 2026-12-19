package mezz.jei.api.gui.builder;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/** Compile-time stub of the real JEI interface (same erasure as the real one). NOT shipped in the jar (see build.gradle). */
public interface IIngredientAcceptor<T extends IIngredientAcceptor<T>> {
    T addItemStacks(List<ItemStack> itemStacks);
}
