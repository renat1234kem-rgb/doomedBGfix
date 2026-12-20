package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.ConsentGate;
import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.body.OpioidPolicy;
import net.mattlives.doomedmatu.body.TreatmentKind;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.capability.DoomedDataUtil;
import net.mattlives.doomedmatu.fluid.Purity;
import net.mattlives.doomedmatu.registry.DoomedFluids;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.registry.ChemFluids;
import ru.renat.doomedbgfix.registry.InhalerItem;

import java.util.EnumSet;
import java.util.Set;

public final class Inhalation {

    /** Drugs that make sense to breathe in. Everything else (epinephrine, sedative, creams, IV fluids, ...) is refused. */
    private static final Set<DrugType> INHALABLE = EnumSet.of(
        DrugType.OPIUM, DrugType.MORPHINE, DrugType.FENTANYL, DrugType.HEROIN,
        DrugType.STIMULANT, DrugType.NALOXONE, DrugType.OXYLINE);

    private Inhalation() {}

    public static boolean accepts(FluidStack fluid) {
        if (fluid == null || fluid.isEmpty()) return false;
        if (ChemFluids.isNicotine(fluid)) return true;
        if (ChemFluids.isRedox(fluid)) return false;
        DrugType drug = DoomedFluids.drugFor(fluid.getFluid());
        return drug != null && INHALABLE.contains(drug);
    }

    public static boolean dose(ServerPlayer healer, ServerPlayer patient, ItemStack inhaler) {
        IFluidHandlerItem handler = inhaler.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
        if (handler == null) return false;
        FluidStack inside = handler.getFluidInTank(0);
        if (inside.isEmpty()) {
            say(healer, "message.doomedbgfix.inhaler.empty");
            return false;
        }
        DoomedData data = CutBridge.data(patient);
        if (data == null || !data.isActive()) return false;

        boolean nicotine = ChemFluids.isNicotine(inside);
        DrugType drug = nicotine ? null : DoomedFluids.drugFor(inside.getFluid());
        if (!nicotine && (drug == null || !INHALABLE.contains(drug))) {
            say(healer, "message.doomedbgfix.inhaler.refused");
            return false;
        }
        if (drug != null && OpioidPolicy.blocked(drug)) return false;

        int mb = Math.min(InhalerItem.DOSE, inside.getAmount());
        if (healer != patient && !ConsentGate.clears(healer, patient, TreatmentKind.APPLY_LIMB_MED, BodyPart.THORAX, mb)) {
            return false;
        }

        float purity = Math.max(0, Math.min(100, Purity.get(inside))) / 100.0f;
        FluidStack drained = handler.drain(mb, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) return false;

        if (nicotine) {
            NicotineDose.apply(patient, data, drained.getAmount() * purity);
        } else {
            float ml = drained.getAmount() * purity * BGConfig.inhalerEfficiency();
            if (!DrugReflect.applyDrugEffect(patient, data, BodyPart.THORAX, drug, ml)) {
                say(healer, "message.doomedbgfix.inhaler.refused");
                return false;
            }
        }
        patient.level().playSound(null, patient.getX(), patient.getY() + 1.4, patient.getZ(),
            SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.5f, 1.7f);
        say(healer, "message.doomedbgfix.inhaler.done", drained.getAmount(), handler.getFluidInTank(0).getAmount());
        DoomedDataUtil.sync(patient);
        if (healer != patient) DoomedDataUtil.sync(healer);
        return true;
    }

    private static void say(ServerPlayer sp, String key, Object... args) {
        sp.displayClientMessage(Component.translatable(key, args), true);
    }
}
