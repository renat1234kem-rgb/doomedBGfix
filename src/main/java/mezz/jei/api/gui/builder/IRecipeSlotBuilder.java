package mezz.jei.api.gui.builder;

import java.util.List;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.world.item.ItemStack;

/** Compile-time stub of the real JEI interface. NOT shipped in the jar (see build.gradle). */
public interface IRecipeSlotBuilder {
    IRecipeSlotBuilder setBackground(IDrawable background, int xOffset, int yOffset);

    IRecipeSlotBuilder addItemStacks(List<ItemStack> itemStacks);
}
