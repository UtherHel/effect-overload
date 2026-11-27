package dev.utherhel.effectoverload.mixin.client;

//? if <1.21.2 {
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import dev.utherhel.effectoverload.client.StackHud;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The inventory's effect list up to 1.21.1: vanilla draws one row per stack group, with the count in its name. */
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(EffectRenderingInventoryScreen.class)
public abstract class EffectRenderingInventoryScreenMixin {
    @Inject(method = "renderEffects", at = @At("HEAD"))
    private void effectoverload$groupStacks(CallbackInfo ci) {
        StackHud.begin();
    }

    @Inject(method = "renderEffects", at = @At("RETURN"))
    //? if >=1.20 {
    private void effectoverload$stackCounts(GuiGraphics g, int mouseX, int mouseY, CallbackInfo ci) {
    //?} else if >=1.18 {
    /*private void effectoverload$stackCounts(com.mojang.blaze3d.vertex.PoseStack g, int mouseX, int mouseY, CallbackInfo ci) {
    *///?} else if >=1.16 {
    /*private void effectoverload$stackCounts(com.mojang.blaze3d.vertex.PoseStack g, CallbackInfo ci) {
    *///?} else {
    /*private void effectoverload$stackCounts(CallbackInfo ci) {
        Object g = null;
    *///?}
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        AbstractContainerScreenAccessor layout = (AbstractContainerScreenAccessor) self;
        StackHud.endInventory(g, self, layout.effectoverload$leftPos(), layout.effectoverload$imageWidth(), layout.effectoverload$topPos());
    }

    //? if >=1.18 {
    @Inject(method = "getEffectName", at = @At("RETURN"), cancellable = true)
    private void effectoverload$stackName(MobEffectInstance instance, CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(StackHud.withCount(instance, cir.getReturnValue()));
    }
    //?}
}
//?}
