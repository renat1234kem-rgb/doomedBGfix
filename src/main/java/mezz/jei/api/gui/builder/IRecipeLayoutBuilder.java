package mezz.jei.api.gui.builder;

import mezz.jei.api.recipe.RecipeIngredientRole;

/** Compile-time stub of the real JEI interface. NOT shipped in the jar (see build.gradle). */
public interface IRecipeLayoutBuilder {
    IRecipeSlotBuilder addSlot(RecipeIngredientRole role, int x, int y);
}
