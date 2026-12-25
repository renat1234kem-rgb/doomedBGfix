package ru.renat.doomedbgfix;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import ru.renat.doomedbgfix.bag.BagTooltip;
import ru.renat.doomedbgfix.bag.BarrelFill;
import ru.renat.doomedbgfix.bag.EmptyBagRefill;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.cut.CutCapability;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.registry.ChemFluids;
import ru.renat.doomedbgfix.registry.ChemItems;
import ru.renat.doomedbgfix.registry.EyeItems;
import ru.renat.doomedbgfix.server.CutTicker;
import ru.renat.doomedbgfix.server.LighterIgnite;
import ru.renat.doomedbgfix.server.LighterSterilize;
import ru.renat.doomedbgfix.server.MortarReuse;
import ru.renat.doomedbgfix.server.SprayerFill;
import ru.renat.doomedbgfix.server.Analyzer;

@Mod(DoomedBGFix.MODID)
public final class DoomedBGFix {
    public static final String MODID = "doomedbgfix";

    public DoomedBGFix() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, BGConfig.SPEC, "doomedbgfix-common.toml");
        CutCapability.register(modBus);
        EyeItems.register(modBus);
        ChemItems.register(modBus);
        ChemFluids.register(modBus);
        BGNetwork.register();
        MinecraftForge.EVENT_BUS.register(new CutTicker());
        MinecraftForge.EVENT_BUS.register(new LighterSterilize());
        MinecraftForge.EVENT_BUS.register(new LighterIgnite());
        MinecraftForge.EVENT_BUS.register(new MortarReuse());
        MinecraftForge.EVENT_BUS.register(new BarrelFill());
        MinecraftForge.EVENT_BUS.register(new BagTooltip());
        MinecraftForge.EVENT_BUS.register(new EmptyBagRefill());
        MinecraftForge.EVENT_BUS.register(new SprayerFill());
        MinecraftForge.EVENT_BUS.register(new Analyzer());
    }
}
