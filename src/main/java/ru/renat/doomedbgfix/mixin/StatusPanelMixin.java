package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.CoopTreatmentType;
import net.mattlives.doomedmatu.body.EyeFunctionService;
import net.mattlives.doomedmatu.body.TreatmentKind;
import net.mattlives.doomedmatu.client.ClientDoomedData;
import net.mattlives.doomedmatu.client.screen.DirectPressureScreen;
import net.mattlives.doomedmatu.client.screen.DoomedScreen;
import net.mattlives.doomedmatu.client.screen.StatusPanelScreen;
import net.mattlives.doomedmatu.network.DoomedNetwork;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.renat.doomedbgfix.client.LimbMenu;
import ru.renat.doomedbgfix.client.MedicineBar;
import ru.renat.doomedbgfix.client.Reticle;
import ru.renat.doomedbgfix.client.StatusIcons;
import ru.renat.doomedbgfix.config.BGConfig;
import ru.renat.doomedbgfix.eye.EyeTools;
import ru.renat.doomedbgfix.net.BGNetwork;
import ru.renat.doomedbgfix.net.Packets;
import ru.renat.doomedbgfix.registry.RingerBagItem;
import ru.renat.doomedbgfix.registry.SprayerItem;
import ru.renat.doomedbgfix.server.Sprayer;

import java.util.List;

/** The health panel: right click menu, medicine bar, effect icons and what the held item does to a limb. */
@Mixin(value = StatusPanelScreen.class, remap = false)
public abstract class StatusPanelMixin {

    @Shadow(remap = false)
    private BodyPart selectedPart;

    @Shadow(remap = false)
    private BodyPart hitTest(double hx, double hy) {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    private void note(String text) {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    private void commitTreatment(BodyPart part, TreatmentKind kind, float amount) {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    private void openOverlay(DoomedScreen screen) {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    private static boolean isSpinalRegion(BodyPart part) {
        throw new AssertionError();
    }

    protected boolean showHand() {
        return !BGConfig.hideHandInStatusPanel();
    }

    protected boolean showCursor() {
        return !BGConfig.hideHandInStatusPanel();
    }

    @Unique
    private LimbMenu bg$menu;

    @Unique
    private MedicineBar bg$bar;

    @Inject(method = "doMouseClicked", at = @At("HEAD"), cancellable = true, remap = false)
    private void bg$click(double hx, double hy, int button, CallbackInfoReturnable<Boolean> cir) {
        int w = ((DoomedScreen) (Object) this).width;
        int h = ((DoomedScreen) (Object) this).height;

        if (bg$menu != null) {
            LimbMenu menu = bg$menu;
            bg$menu = null;
            if (menu.contains(hx, hy)) {
                LimbMenu.Entry entry = menu.at(hx, hy);
                if (button == 0 && entry != null && entry.enabled()) bg$run(menu.part, entry.action());
                cir.setReturnValue(true);
                return;
            }
            if (button == 1) {
                cir.setReturnValue(true);
                return;
            }
        }

        if (BGConfig.medicineBarEnabled() && button == 0) {
            if (bg$bar == null) bg$bar = new MedicineBar();
            if (bg$bar.click(hx, hy, w, h)) {
                cir.setReturnValue(true);
                return;
            }
        }

        if (button == 1) {
            BodyPart part = hitTest(hx, hy);
            if (part == null) return;
            selectedPart = part;
            List<LimbMenu.Entry> entries = LimbMenu.entriesFor(part, isSpinalRegion(part));
            if (entries.isEmpty()) {
                note(Component.translatable("doomedbgfix.menu.nothing").getString());
            } else {
                bg$menu = LimbMenu.open(part, entries, hx, hy, w, h);
            }
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "routeHeldTreatment", at = @At("HEAD"), cancellable = true, remap = false)
    private void bg$heldItem(BodyPart part, ItemStack held, CallbackInfoReturnable<Boolean> cir) {
        if (EyeFunctionService.isEye(part) && !ClientDoomedData.isLimbDismembered(part) && EyeTools.isEyeCutTool(held)) {
            DoomedNetwork.sendBeginTreatment(CoopTreatmentType.AMPUTATE, part);
        } else if (held.getItem() instanceof SprayerItem) {
            if (SprayerItem.contents(held).isEmpty()) {
                note(Component.translatable("message.doomedbgfix.sprayer.empty").getString());
            } else {
                BGNetwork.toServer(new Packets.Spray(part));
            }
        } else if (Sprayer.isTopicalSyringe(held)) {
            note(Component.translatable("message.doomedbgfix.topical_only").getString());
        } else {
            return;
        }
        cir.setReturnValue(true);
    }

    /** routeHeldTreatment compares held.getItem() with the saline item (8th getItem call); a Ringer bag counts as saline. */
    @Redirect(method = "routeHeldTreatment(Lnet/mattlives/doomedmatu/body/BodyPart;Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", ordinal = 7, remap = true),
            remap = false)
    private Item bg$ringerAsSaline(ItemStack held) {
        Item item = held.getItem();
        return item instanceof RingerBagItem ? DoomedItems.SALINE.get() : item;
    }

    @Inject(method = "renderDoomed", at = @At("RETURN"), remap = false)
    private void bg$draw(GuiGraphics gg, float hx, float hy, float partialTick, CallbackInfo ci) {
        if (Minecraft.getInstance().screen != (Object) this) return;
        int w = ((DoomedScreen) (Object) this).width;
        int h = ((DoomedScreen) (Object) this).height;
        if (BGConfig.medicineBarEnabled()) {
            if (bg$bar == null) bg$bar = new MedicineBar();
            bg$bar.render(gg, w, h, hx, hy);
        }
        StatusIcons.render(gg, Minecraft.getInstance().font, hx, hy);
        if (bg$menu != null) bg$menu.render(gg, hx, hy);
        if (BGConfig.hideHandInStatusPanel()) Reticle.draw(gg, Math.round(hx), Math.round(hy));
    }

    /** An if chain on purpose: a switch would add a synthetic class inside the mixin. */
    @Unique
    private void bg$run(BodyPart part, LimbMenu.Action action) {
        if (action == LimbMenu.Action.REMOVE_TOURNIQUET) {
            commitTreatment(part, TreatmentKind.REMOVE_TOURNIQUET, 1.0f);
        } else if (action == LimbMenu.Action.REMOVE_SPLINT) {
            commitTreatment(part, TreatmentKind.REMOVE_SPLINT, 1.0f);
        } else if (action == LimbMenu.Action.REDUCE) {
            DoomedNetwork.sendBeginTreatment(CoopTreatmentType.DISLOC_BARE, part);
        } else if (action == LimbMenu.Action.ARROW) {
            DoomedNetwork.sendBeginTreatment(CoopTreatmentType.EXTRACT_ARROW, part);
        } else if (action == LimbMenu.Action.SHRAPNEL) {
            DoomedNetwork.sendBeginTreatment(CoopTreatmentType.REMOVE_SHRAPNEL, part);
        } else if (action == LimbMenu.Action.PRESSURE) {
            openOverlay(new DirectPressureScreen(part));
        } else if (action == LimbMenu.Action.SPRAY) {
            BGNetwork.toServer(new Packets.Spray(part));
        }
    }
}
