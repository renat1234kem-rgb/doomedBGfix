package ru.renat.doomedbgfix.compat;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.registry.ChemItems;

/** JEI information pages: how the saline bag and the Ringer's bag are made, and what the inhaler is. */
@JeiPlugin
public class JeiHints implements IModPlugin {

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(DoomedBGFix.MODID, "hints");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(DoomedItems.SALINE.get(), Component.translatable("doomedbgfix.jei.saline"));
        registration.addIngredientInfo(ChemItems.RINGER_BAG.get(), Component.translatable("doomedbgfix.jei.ringer"));
        registration.addIngredientInfo(ChemItems.INHALER.get(), Component.translatable("doomedbgfix.jei.inhaler"));
    }
}
