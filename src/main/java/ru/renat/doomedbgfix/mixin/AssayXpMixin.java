package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.capability.DoomedDataUtil;
import net.mattlives.doomedmatu.crafting.ChemXp;
import net.mattlives.doomedmatu.crafting.ChemistryEquipmentState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An assay teaches: a little Intelligence experience, less each time, in machines and with the analyzer alike. */
@Mixin(value = ChemistryEquipmentState.class, remap = false)
public abstract class AssayXpMixin {

    @Inject(method = "assay", at = @At("TAIL"), remap = false)
    private void bg$learn(ServerPlayer player, int purity, int contamination, RandomSource random, CallbackInfo ci) {
        DoomedDataUtil.get(player).ifPresent(data -> {
            ChemXp.award(player, data, "bgfix:assay", 4.0f);
            DoomedDataUtil.sync(player);
        });
    }
}
