package ru.renat.doomedbgfix.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.eye.EyeImplantItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class BGItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, DoomedBGFix.MODID);

    private static final ResourceLocation CHEM_TAB = new ResourceLocation("doomedmatu", "doomed_chem");
    /** Shown in Doomed's chemistry tab, in this order. */
    private static final List<RegistryObject<Item>> CHEM = new ArrayList<>();

    static {
        for (String name : new String[] {
                "organ_extract", "serum_concentrate", "peptide_isolate", "sedative_base", "sedative_pure",
                "stimulant_base", "stimulant_pure", "nitro_complex", "amio_precursor", "amio_precursor_pure",
                "adrenaline_base", "adrenaline_pure", "peptide_crude", "sedative_dry", "stimulant_dry",
                "nitro_dry", "amio_dry", "adrenaline_dry", "flesh_culture", "flesh_matrix"}) {
            chem(name, () -> new ChemItem(name, new Item.Properties().stacksTo(64)));
        }
    }

    public static final RegistryObject<Item> ANALYZER = chem("analyzer", AnalyzerItem::new);
    public static final RegistryObject<Item> SPRAYER = chem("sprayer", SprayerItem::new);
    public static final RegistryObject<Item> INHALER = chem("inhaler", InhalerItem::new);
    public static final RegistryObject<Item> RINGER_BAG = chem("ringer_bag", RingerBagItem::new);

    static {
        for (String name : new String[] {
                "copper_wire", "lens_blank", "lens", "carbon_filament", "light_bulb",
                "battery_paste", "battery_core", "fat_lamp", "raw_rubber", "rubber",
                "rubber_tube", "buckle", "strap", "waxed_canvas", "coil",
                "motor", "circuit_blank", "circuit_board", "capacitor_roll", "capacitor",
                "paddle", "electrode_pad", "iron_filings", "soda_lime", "scrubber",
                "gas_cylinder", "bone_cement", "smelling_salt", "mash_bottle"}) {
            chem(name, () -> new Item(new Item.Properties()));
        }
    }

    public static final RegistryObject<Item> EYE_IMPLANT = ITEMS.register("eye_implant",
            () -> new EyeImplantItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> EMPTY_EYE_IMPLANT = ITEMS.register("empty_eye_implant",
            () -> new Item(new Item.Properties().stacksTo(16)));

    private BGItems() {}

    private static RegistryObject<Item> chem(String name, Supplier<Item> factory) {
        RegistryObject<Item> item = ITEMS.register(name, factory);
        CHEM.add(item);
        return item;
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(BGItems::addToCreativeTab);
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().location().equals(CHEM_TAB)) {
            for (RegistryObject<Item> item : CHEM) event.accept(item.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(EMPTY_EYE_IMPLANT.get());
            event.accept(EYE_IMPLANT.get());
        }
    }
}
