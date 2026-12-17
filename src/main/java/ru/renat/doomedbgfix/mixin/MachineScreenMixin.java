package ru.renat.doomedbgfix.mixin;

import net.mattlives.doomedmatu.client.screen.MachineScreen;
import net.mattlives.doomedmatu.inventory.MachineMenu;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.renat.doomedbgfix.client.ChemPanel;

@Mixin(value = MachineScreen.class, remap = false)
public abstract class MachineScreenMixin {

    @Inject(method = "renderMachineTooltip", at = @At("HEAD"), remap = false)
    private void bg$chemPanel(GuiGraphics g, int mouseX, int mouseY, CallbackInfo ci) {
        MachineScreen screen = (MachineScreen) (Object) this;
        MachineMenu menu = screen.getMenu();
        ChemPanel.render(g, menu, screen.getGuiLeft(), screen.getGuiTop());
    }
}
