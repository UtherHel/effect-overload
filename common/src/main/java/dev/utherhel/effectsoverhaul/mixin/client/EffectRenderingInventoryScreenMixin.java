package dev.utherhel.effectsoverhaul.mixin.client;

import dev.utherhel.effectsoverhaul.client.ParallelEffectRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cancels the vanilla inventory-side effect rendering and substitutes our parallel renderer.
 * Layout fields ({@code leftPos}, {@code topPos}, {@code imageWidth}) live on
 * {@code AbstractContainerScreen}, so they are read through an accessor mixin.
 */
@Mixin(EffectRenderingInventoryScreen.class)
public abstract class EffectRenderingInventoryScreenMixin {

    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void effectsoverhaul$replaceInventoryEffectRendering(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        EffectRenderingInventoryScreen<?> self = (EffectRenderingInventoryScreen<?>) (Object) this;
        Screen screen = self;
        AbstractContainerScreenAccessor layout = (AbstractContainerScreenAccessor) self;
        ParallelEffectRenderer.renderInventorySidebar(
                self, graphics, mouseX, mouseY,
                layout.effectsoverhaul$leftPos(),
                layout.effectsoverhaul$imageWidth(),
                layout.effectsoverhaul$topPos(),
                screen.width,
                Minecraft.getInstance().font);
        ci.cancel();
    }
}
