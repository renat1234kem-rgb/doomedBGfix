package mezz.jei.api.registration;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ItemLike;

/** Compile-time stub of the real JEI interface. NOT shipped in the jar (see build.gradle). */
public interface IRecipeRegistration {
    void addIngredientInfo(ItemLike ingredient, Component... descriptionComponents);
}
