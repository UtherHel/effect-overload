package dev.utherhel.effectoverload.mixin.client;

import dev.utherhel.effectoverload.client.DoseHud;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The HUD effect icons, one per dose group with a count. */
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Shadow protected int screenWidth;

    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void effectoverload$renderEffects(GuiGraphics graphics, CallbackInfo ci) {
        DoseHud.renderHud((Gui) (Object) this, graphics, screenWidth);
        ci.cancel();
    }
}
