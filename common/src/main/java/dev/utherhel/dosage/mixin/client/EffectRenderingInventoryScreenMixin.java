package dev.utherhel.dosage.mixin.client;

import dev.utherhel.dosage.client.DoseHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The inventory's effect list, one row per dose group with a count. */
@Mixin(EffectRenderingInventoryScreen.class)
public abstract class EffectRenderingInventoryScreenMixin {
    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void dosage$renderEffects(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        EffectRenderingInventoryScreen<?> self = (EffectRenderingInventoryScreen<?>) (Object) this;
        AbstractContainerScreenAccessor layout = (AbstractContainerScreenAccessor) self;
        DoseHud.renderInventory(self, graphics, mouseX, mouseY, layout.dosage$leftPos(), layout.dosage$imageWidth(),
            layout.dosage$topPos());
        ci.cancel();
    }
}
