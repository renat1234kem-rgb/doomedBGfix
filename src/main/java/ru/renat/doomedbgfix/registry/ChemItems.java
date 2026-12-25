package ru.renat.doomedbgfix.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import ru.renat.doomedbgfix.DoomedBGFix;

import java.util.ArrayList;
import java.util.List;

public final class ChemItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, DoomedBGFix.MODID);

    private static final ResourceLocation CHEM_TAB = new ResourceLocation("doomedmatu", "doomed_chem");
    private static final List<RegistryObject<Item>> ALL = new ArrayList<>();

    public static final RegistryObject<Item> ORGAN_EXTRACT = item("organ_extract");
    public static final RegistryObject<Item> SERUM_CONCENTRATE = item("serum_concentrate");
    public static final RegistryObject<Item> PEPTIDE_ISOLATE = item("peptide_isolate");
    public static final RegistryObject<Item> SEDATIVE_BASE = item("sedative_base");
    public static final RegistryObject<Item> SEDATIVE_PURE = item("sedative_pure");
    public static final RegistryObject<Item> STIMULANT_BASE = item("stimulant_base");
    public static final RegistryObject<Item> STIMULANT_PURE = item("stimulant_pure");
    public static final RegistryObject<Item> NITRO_COMPLEX = item("nitro_complex");
    public static final RegistryObject<Item> AMIO_PRECURSOR = item("amio_precursor");
    public static final RegistryObject<Item> AMIO_PRECURSOR_PURE = item("amio_precursor_pure");
    public static final RegistryObject<Item> ADRENALINE_BASE = item("adrenaline_base");
    public static final RegistryObject<Item> ADRENALINE_PURE = item("adrenaline_pure");
    public static final RegistryObject<Item> PEPTIDE_CRUDE = item("peptide_crude");
    public static final RegistryObject<Item> SEDATIVE_DRY = item("sedative_dry");
    public static final RegistryObject<Item> STIMULANT_DRY = item("stimulant_dry");
    public static final RegistryObject<Item> NITRO_DRY = item("nitro_dry");
    public static final RegistryObject<Item> AMIO_DRY = item("amio_dry");
    public static final RegistryObject<Item> ADRENALINE_DRY = item("adrenaline_dry");

    public static final RegistryObject<Item> FLESH_CULTURE = item("flesh_culture");
    public static final RegistryObject<Item> FLESH_MATRIX = item("flesh_matrix");

    public static final RegistryObject<Item> ANALYZER = custom("analyzer", AnalyzerItem::new);
    public static final RegistryObject<Item> SPRAYER = custom("sprayer", SprayerItem::new);
    public static final RegistryObject<Item> INHALER = custom("inhaler", InhalerItem::new);
    public static final RegistryObject<Item> RINGER_BAG = custom("ringer_bag", RingerBagItem::new);

    private ChemItems() {}

    private static RegistryObject<Item> custom(String name, java.util.function.Supplier<Item> factory) {
        RegistryObject<Item> ro = ITEMS.register(name, factory);
        ALL.add(ro);
        return ro;
    }

    private static RegistryObject<Item> item(String name) {
        RegistryObject<Item> ro = ITEMS.register(name, () -> new ChemItem(name, new Item.Properties().stacksTo(64)));
        ALL.add(ro);
        return ro;
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(ChemItems::addToCreativeTab);
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().location().equals(CHEM_TAB)) return;
        for (RegistryObject<Item> ro : ALL) event.accept(ro.get());
    }
}
