package dev.utherhel.effectoverload.mixin.client;

//? if <1.21.2 {
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import dev.utherhel.effectoverload.client.DoseHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The inventory's effect list up to 1.21.1: vanilla draws one row per dose group, with the count in its name. */
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(EffectRenderingInventoryScreen.class)
public abstract class EffectRenderingInventoryScreenMixin {
    @Inject(method = "renderEffects", at = @At("HEAD"))
    private void effectoverload$groupDoses(CallbackInfo ci) {
        DoseHud.begin();
    }

    @Inject(method = "renderEffects", at = @At("RETURN"))
    private void effectoverload$doseCounts(GuiGraphics g, int mouseX, int mouseY, CallbackInfo ci) {
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        AbstractContainerScreenAccessor layout = (AbstractContainerScreenAccessor) self;
        DoseHud.endInventory(g, self, layout.effectoverload$leftPos(), layout.effectoverload$imageWidth(), layout.effectoverload$topPos());
    }

    @Inject(method = "getEffectName", at = @At("RETURN"), cancellable = true)
    private void effectoverload$doseName(MobEffectInstance instance, CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(DoseHud.withCount(instance, cir.getReturnValue()));
    }
}
//?}
