package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.EnergyHandler;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.server.SleepAid;

/** Sleep: soft blocks count as comfort, sleeping pills beat pain, dozing off restores nothing yet. */
@Mixin(value = EnergyHandler.class, remap = false)
public abstract class EnergyMixin {

    @Unique
    private static final TagKey<Block> BG_SOFT = TagKey.create(Registries.BLOCK, new ResourceLocation("doomedbgfix", "soft_sleep"));

    @Inject(method = "napOnComfort", at = @At("RETURN"), cancellable = true, remap = false)
    private static void bg$softBlocks(ServerPlayer sp, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        // on a carpet the player's own block position is the carpet; a full block is one below
        BlockPos feet = sp.blockPosition();
        if (sp.level().getBlockState(feet).is(BG_SOFT) || sp.level().getBlockState(feet.below()).is(BG_SOFT)) {
            cir.setReturnValue(true);
        }
    }

    @Redirect(method = "shouldWake", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/mattlives/doomedmatu/capability/DoomedData;getPain()F", remap = false))
    private static float bg$pillIgnoresPain(DoomedData data, ServerPlayer sp, DoomedData d, boolean comfort) {
        return SleepAid.active(sp) ? 0.0f : data.getPain();
    }

    /** A nap restores energy only once the player has fully passed out. */
    @Redirect(method = "tick", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/mattlives/doomedmatu/capability/DoomedData;addEnergy(F)V", remap = false))
    private static void bg$noRestWhileDozingOff(DoomedData data, float amount, ServerPlayer sp, DoomedData d) {
        if (amount > 0.0f && data.isNapping() && !sp.isSleeping() && data.getConsciousness() > 10.5f) return;
        data.addEnergy(amount);
    }

    /** Only pain is worth a line: it is why the nap did not happen. */
    @Inject(method = "shouldWake", at = @At("RETURN"), remap = false)
    private static void bg$sayPain(ServerPlayer sp, DoomedData data, boolean comfort, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && data.getEnergy() < (comfort ? 90.0f : 75.0f)
                && data.getPain() > 40.0f && !SleepAid.active(sp)) {
            sp.displayClientMessage(Component.translatable("doomedbgfix.nap.pain", Math.round(data.getPain())), true);
        }
    }
}
