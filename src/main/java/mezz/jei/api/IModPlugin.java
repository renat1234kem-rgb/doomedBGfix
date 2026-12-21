package mezz.jei.api;

import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;

/** Compile-time stub of the real JEI interface. NOT shipped in the jar (see build.gradle). */
public interface IModPlugin {
    ResourceLocation getPluginUid();

    default void registerRecipes(IRecipeRegistration registration) {
    }
}
