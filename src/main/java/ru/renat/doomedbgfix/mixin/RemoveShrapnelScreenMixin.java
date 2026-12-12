package ru.renat.doomedbgfix.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.mattlives.doomedmatu.client.screen.PainHand;
import net.mattlives.doomedmatu.client.screen.RemoveShrapnelScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.renat.doomedbgfix.DoomedBGFix;

@Mixin(value = RemoveShrapnelScreen.class, remap = false)
public abstract class RemoveShrapnelScreenMixin {

    private static final ResourceLocation BG_TWEEZERS = new ResourceLocation(DoomedBGFix.MODID, "textures/gui/tweezers.png");
    private static final int TW_W = 58;
    private static final int TW_H = 120;
    private static final int TW_TIP_X = 9;
    private static final int TW_TIP_Y = 5;
    private static final float TW_SCALE = 0.9f;

    @Shadow(remap = false) @Final
    private boolean tweezers;

    @Shadow(remap = false)
    private int grabbed;

    protected boolean showHand() {
        return false;
    }

    protected boolean showCursor() {
        return false;
    }

    @Inject(method = "renderDoomed", at = @At("RETURN"), remap = false)
    private void bg$drawAim(GuiGraphics gg, float hx, float hy, float partialTick, CallbackInfo ci) {
        int x = Math.round(this.grabbed >= 0 ? hx - PainHand.curShakeX() : hx);
        int y = Math.round(this.grabbed >= 0 ? hy - PainHand.curShakeY() : hy);

        RenderSystem.enableBlend();
        if (this.tweezers) {
            gg.blit(BG_TWEEZERS, Math.round(x - TW_TIP_X * TW_SCALE), Math.round(y - TW_TIP_Y * TW_SCALE),
                    Math.round(TW_W * TW_SCALE), Math.round(TW_H * TW_SCALE), 0f, 0f, TW_W, TW_H, TW_W, TW_H);
        }
        arm(gg, x - 8, y, x - 3, y + 1);
        arm(gg, x + 4, y, x + 9, y + 1);
        arm(gg, x, y - 8, x + 1, y - 3);
        arm(gg, x, y + 4, x + 1, y + 9);
        gg.fill(x, y, x + 1, y + 1, 0xFFFF5555);
    }

    private static void arm(GuiGraphics gg, int x0, int y0, int x1, int y1) {
        gg.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xB0000000);
        gg.fill(x0, y0, x1, y1, 0xFFFFFFFF);
    }
}
