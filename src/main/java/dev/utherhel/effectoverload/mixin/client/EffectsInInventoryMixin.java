package dev.utherhel.effectoverload.mixin.client;

//? if >=1.21.2 <1.21.11 {
/*import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import dev.utherhel.effectoverload.client.StackHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// The inventory's effect list from 1.21.2: vanilla draws one row per stack group, with the count in its name.
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
    @Shadow @Final private AbstractContainerScreen<?> screen;

    @Inject(method = "renderEffects", at = @At("HEAD"))
    private void effectoverload$groupStacks(CallbackInfo ci) {
        StackHud.begin();
    }

    @Inject(method = "renderEffects", at = @At("RETURN"))
    private void effectoverload$stackCounts(GuiGraphics g, int mouseX, int mouseY, CallbackInfo ci) {
        AbstractContainerScreenAccessor layout = (AbstractContainerScreenAccessor) screen;
        StackHud.endInventory(g, screen, layout.effectoverload$leftPos(), layout.effectoverload$imageWidth(), layout.effectoverload$topPos());
    }

    @Inject(method = "getEffectName", at = @At("RETURN"), cancellable = true)
    private void effectoverload$stackName(MobEffectInstance instance, CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(StackHud.withCount(instance, cir.getReturnValue()));
    }
}
*///?}

//? if >=1.21.11 {
/*import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import dev.utherhel.effectoverload.client.StackHud;
import dev.utherhel.effectoverload.stack.StackView;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// The inventory's effect list from 1.21.11 (render, extractRenderState from 26.1): vanilla draws one row per stack group, with the count in its name.
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
    @Inject(method = {"render", "extractRenderState"}, at = @At("HEAD"))
    private void effectoverload$groupStacks(CallbackInfo ci) {
        StackHud.begin();
    }

    @Inject(method = {"render", "extractRenderState"}, at = @At("RETURN"))
    private void effectoverload$done(CallbackInfo ci) {
        StackView.end();
    }

    @Inject(method = "getEffectName", at = @At("RETURN"), cancellable = true)
    private void effectoverload$stackName(MobEffectInstance instance, CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(StackHud.withCount(instance, cir.getReturnValue()));
    }
}
*///?}
