package ru.renat.doomedbgfix.compat;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.registry.ChemFluids;
import ru.renat.doomedbgfix.registry.ChemItems;

import java.lang.reflect.Method;

/** JEI information pages: how the saline bag and the Ringer's bag are made, and what the inhaler is. */
@JeiPlugin
public class JeiHints implements IModPlugin {

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(DoomedBGFix.MODID, "hints");
    }

    /**
     * Info pages for the external fluids. Done through reflection: the compile-time JEI stubs do not carry the fluid
     * ingredient type, and a wrong stub would crash recipe loading.
     */
    private static void topicalFluids(IRecipeRegistration registration) {
        try {
            Object type = Class.forName("mezz.jei.api.forge.ForgeTypes").getField("FLUID_STACK").get(null);
            Method add = null;
            for (Method m : IRecipeRegistration.class.getMethods()) {
                if (m.getName().equals("addIngredientInfo") && m.getParameterCount() == 3) add = m;
            }
            if (add == null) return;
            for (Fluid fluid : ForgeRegistries.FLUIDS) {
                if (!ChemFluids.isTopical(fluid) || !fluid.isSource(fluid.defaultFluidState())) continue;
                add.invoke(registration, new FluidStack(fluid, 1000), type,
                        new Component[] {Component.translatable("doomedbgfix.jei.topical")});
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // The sprayer's own info page still explains it.
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(DoomedItems.SALINE.get(), Component.translatable("doomedbgfix.jei.saline"));
        registration.addIngredientInfo(ChemItems.RINGER_BAG.get(), Component.translatable("doomedbgfix.jei.ringer"));
        registration.addIngredientInfo(ChemItems.INHALER.get(), Component.translatable("doomedbgfix.jei.inhaler"));
        registration.addIngredientInfo(ChemItems.SPRAYER.get(), Component.translatable("doomedbgfix.jei.sprayer"));
        registration.addIngredientInfo(DoomedItems.RELIEFCREAM_SYRINGE.get(), Component.translatable("doomedbgfix.jei.topical"));
        registration.addIngredientInfo(DoomedItems.WOUNDGLUE_SYRINGE.get(), Component.translatable("doomedbgfix.jei.topical"));
        registration.addIngredientInfo(ChemItems.ANALYZER.get(), Component.translatable("doomedbgfix.jei.analyzer"));
        topicalFluids(registration);
    }
}
