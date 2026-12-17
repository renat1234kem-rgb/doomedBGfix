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
import ru.renat.doomedbgfix.client.Reticle;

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
        Reticle.draw(gg, x, y);
    }
}
