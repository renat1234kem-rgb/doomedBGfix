package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.EnergyHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EnergyHandler.class, remap = false)
public abstract class SoftBedMixin {

    @Unique
    private static final TagKey<Block> BG_SOFT = TagKey.create(Registries.BLOCK, new ResourceLocation("doomedbgfix", "soft_sleep"));

    @Inject(method = "napOnComfort", at = @At("RETURN"), cancellable = true, remap = false)
    private static void bg$softBlocks(ServerPlayer sp, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        BlockState below = sp.level().getBlockState(sp.blockPosition().below());
        if (below.is(BG_SOFT)) cir.setReturnValue(true);
    }
}
