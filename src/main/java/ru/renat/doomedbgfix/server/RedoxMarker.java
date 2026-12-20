package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.mattlives.doomedmatu.registry.DoomedFluids;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import ru.renat.doomedbgfix.registry.ChemFluids;

import java.util.UUID;

/**
 * Ethylredoxrazine is mapped to Doomed's Ringer's solution so the syringe flow accepts it. When an injection starts
 * the marker records whether the syringe actually holds ethylredoxrazine; the effect hook reads it in the same tick.
 */
public final class RedoxMarker {

    private static UUID patient;
    private static long tick;

    private RedoxMarker() {}

    public static void begin(ServerPlayer healer, ServerPlayer target, DrugType drug) {
        patient = null;
        if (drug != DrugType.RINGERSOLUTION) return;
        Boolean verdict = verdict(healer.getMainHandItem());
        if (verdict == null) verdict = verdict(healer.getOffhandItem());
        if (verdict == null) {
            Inventory inv = healer.getInventory();
            for (int i = 0; i < inv.getContainerSize() && verdict == null; i++) verdict = verdict(inv.getItem(i));
        }
        if (verdict != null && verdict) {
            patient = target.getUUID();
            tick = target.level().getGameTime();
        }
    }

    /** True when the stack is a ringer-type syringe: TRUE = ethylredoxrazine, FALSE = real Ringer's, null = unrelated. */
    private static Boolean verdict(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof FluidSyringeItem)) return null;
        FluidStack f = FluidSyringeItem.contents(stack);
        if (f.isEmpty()) return null;
        if (ChemFluids.isRedox(f)) return Boolean.TRUE;
        return DoomedFluids.drugFor(f.getFluid()) == DrugType.RINGERSOLUTION ? Boolean.FALSE : null;
    }

    public static boolean take(ServerPlayer sp) {
        boolean ok = patient != null && patient.equals(sp.getUUID()) && sp.level().getGameTime() - tick <= 2L;
        patient = null;
        return ok;
    }
}
