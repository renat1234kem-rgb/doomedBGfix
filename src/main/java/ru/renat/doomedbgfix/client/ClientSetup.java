package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.bag.BagVolume;
import ru.renat.doomedbgfix.registry.BGItems;

@Mod.EventBusSubscriber(modid = DoomedBGFix.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    public static final ResourceLocation BAG_USED = new ResourceLocation(DoomedBGFix.MODID, "bag_used");

    private ClientSetup() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Item bag : new Item[]{DoomedItems.BLOOD_BAG_HUMAN.get(), DoomedItems.SALINE.get(), BGItems.RINGER_BAG.get()}) {
                ItemProperties.register(bag, BAG_USED, (stack, level, entity, seed) -> 1f - BagVolume.get(stack) / 100f);
            }
        });
    }

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) rm -> CyberEyeSprites.clear());
    }
}
