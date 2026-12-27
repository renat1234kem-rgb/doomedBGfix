package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.registry.ChemFluids;

/** Syringes may hold the nicotine fluids (for the inhaler filler) and never an external medicine; flame cleaning is quiet. */
@Mixin(value = FluidSyringeItem.class, remap = false)
public abstract class SyringeCompatMixin {

    /** The sizzle says the needle is clean; no line of text on top of it. */
    @Redirect(method = "finishSterilizing", remap = false, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/entity/player/Player;displayClientMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private static void bg$quietSterilize(Player player, Component message, boolean actionBar) {
    }

    @Inject(method = "canContain(Lnet/minecraftforge/fluids/FluidStack;)Z", at = @At("RETURN"), cancellable = true, remap = false)
    private static void bg$filter(FluidStack fluid, CallbackInfoReturnable<Boolean> cir) {
        if (ChemFluids.isTopical(fluid)) cir.setReturnValue(false);
        else if (ChemFluids.isNicotine(fluid) || (fluid != null && !fluid.isEmpty() && ChemFluids.isNicotineSolution(fluid.getFluid()))) {
            cir.setReturnValue(true);
        }
    }
}
