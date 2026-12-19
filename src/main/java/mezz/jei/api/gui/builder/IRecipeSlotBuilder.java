package mezz.jei.api.gui.builder;

import mezz.jei.api.gui.drawable.IDrawable;

/** Compile-time stub of the real JEI interface. NOT shipped in the jar (see build.gradle). */
public interface IRecipeSlotBuilder extends IIngredientAcceptor<IRecipeSlotBuilder> {
    IRecipeSlotBuilder setBackground(IDrawable background, int xOffset, int yOffset);
}
