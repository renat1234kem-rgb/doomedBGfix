package ru.renat.doomedbgfix.registry;

import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.fluid.DrugFluidType;
import net.mattlives.doomedmatu.registry.DoomedFluids;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import ru.renat.doomedbgfix.DoomedBGFix;

import java.util.function.Supplier;

/** The add-on's own fluids. They reuse Doomed's DrugFluidType, so tint and tooltips behave like Doomed drugs. */
public final class ChemFluids {

    public static final DeferredRegister<FluidType> TYPES =
        DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, DoomedBGFix.MODID);
    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(ForgeRegistries.FLUIDS, DoomedBGFix.MODID);

    private static final RegistryObject<ForgeFlowingFluid>[] NICOTINE = register("nicotine", 0xA9ADB2);
    private static final RegistryObject<ForgeFlowingFluid>[] REDOX = register("ethylredoxrazine", 0x1E5C30);

    private static final RegistryObject<ForgeFlowingFluid>[] NICOTINE_SOLUTION = register("nicotine_solution", 0xC9B57A);
    private static final RegistryObject<ForgeFlowingFluid>[] CHLORHEXIDINE = register("chlorhexidine", 0x7FC8E8);
    private static final RegistryObject<ForgeFlowingFluid>[] SYNTHFLESH = register("synthflesh", 0xE0707A);

    private ChemFluids() {}

    @SuppressWarnings("unchecked")
    private static RegistryObject<ForgeFlowingFluid>[] register(String name, int rgb) {
        RegistryObject<FluidType> type = TYPES.register(name, () -> new DrugFluidType(name, rgb));
        RegistryObject<ForgeFlowingFluid>[] pair = new RegistryObject[2];
        ForgeFlowingFluid.Properties props = new ForgeFlowingFluid.Properties(
            (Supplier<? extends FluidType>) type, () -> pair[0].get(), () -> pair[1].get());
        pair[0] = FLUIDS.register(name, () -> new ForgeFlowingFluid.Source(props));
        pair[1] = FLUIDS.register("flowing_" + name, () -> new ForgeFlowingFluid.Flowing(props));
        return pair;
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }

    private static boolean is(RegistryObject<ForgeFlowingFluid>[] pair, Fluid f) {
        return f != null && (f == pair[0].get() || f == pair[1].get());
    }

    public static boolean isNicotine(Fluid f) { return is(NICOTINE, f); }

    public static boolean isRedox(Fluid f) { return is(REDOX, f); }

    public static boolean isNicotine(FluidStack s) { return s != null && !s.isEmpty() && isNicotine(s.getFluid()); }

    public static boolean isRedox(FluidStack s) { return s != null && !s.isEmpty() && isRedox(s.getFluid()); }

    public static boolean isNicotineSolution(Fluid f) { return is(NICOTINE_SOLUTION, f); }

    public static boolean isChlorhexidine(Fluid f) { return is(CHLORHEXIDINE, f); }

    public static boolean isSynthflesh(Fluid f) { return is(SYNTHFLESH, f); }

    /** External medicines: they go into the sprayer and never into a syringe. */
    public static boolean isTopical(Fluid f) {
        if (f == null) return false;
        if (isChlorhexidine(f) || isSynthflesh(f)) return true;
        DrugType drug = DoomedFluids.drugFor(f);
        return drug == DrugType.RELIEFCREAM || drug == DrugType.WOUNDGLUE;
    }

    public static boolean isTopical(FluidStack s) { return s != null && !s.isEmpty() && isTopical(s.getFluid()); }

    public static boolean isOurs(Fluid f) {
        return isNicotine(f) || isRedox(f) || isNicotineSolution(f) || isChlorhexidine(f) || isSynthflesh(f);
    }
}
