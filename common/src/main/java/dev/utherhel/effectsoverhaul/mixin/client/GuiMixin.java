package dev.utherhel.effectsoverhaul.mixin.client;

import dev.utherhel.effectsoverhaul.client.ParallelEffectRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cancels the vanilla HUD effect rendering and substitutes our parallel renderer
 * which can display every parallel instance on its own cell.
 */
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Shadow private int screenWidth;
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void effectsoverhaul$replaceHudEffectRendering(GuiGraphics graphics, CallbackInfo ci) {
        boolean isDemo = this.minecraft != null && this.minecraft.isDemo();
        ParallelEffectRenderer.renderHud(graphics, this.screenWidth, isDemo);
        ci.cancel();
    }
}
