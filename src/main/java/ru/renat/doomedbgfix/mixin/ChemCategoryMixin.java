package ru.renat.doomedbgfix.mixin;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.mattlives.doomedmatu.compat.jei.ChemCategory;
import net.mattlives.doomedmatu.crafting.ChemJeiRecipe;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Doomed's JEI category only draws two input slots, but the Chemical Reactor loads (and needs) up to three.
 * The third ingredient gets a slot between the fluid tank and the arrow.
 */
@Mixin(value = ChemCategory.class, remap = false)
public abstract class ChemCategoryMixin {

    @Shadow(remap = false) @Final
    private IDrawable slot;

    @Inject(method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lnet/mattlives/doomedmatu/crafting/ChemJeiRecipe;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At("TAIL"), remap = false)
    private void bg$thirdInput(IRecipeLayoutBuilder builder, ChemJeiRecipe recipe, IFocusGroup focuses, CallbackInfo ci) {
        if (recipe.itemsIn().size() > 2) {
            builder.addSlot(RecipeIngredientRole.INPUT, 51, 3)
                    .setBackground(this.slot, -1, -1)
                    .addItemStacks(recipe.itemInputs(2));
        }
    }
}
