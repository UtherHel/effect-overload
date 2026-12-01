package dev.utherhel.effectoverload.mixin.client;

//? if <1.21.2 {
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import dev.utherhel.effectoverload.client.StackHud;
import dev.utherhel.effectoverload.stack.StackView;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The inventory's effect list up to 1.21.1: vanilla draws one row per stack group, with the count in its name; compact
 * icons (and every icon up to 1.17) get it on top, at the position and spacing vanilla's icon pass was given.
 */
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(EffectRenderingInventoryScreen.class)
public abstract class EffectRenderingInventoryScreenMixin {
    @Inject(method = "renderEffects", at = @At("HEAD"))
    private void effectoverload$groupStacks(CallbackInfo ci) {
        StackHud.begin();
    }

    @Inject(method = "renderEffects", at = @At("RETURN"))
    private void effectoverload$done(CallbackInfo ci) {
        StackView.end();
    }

    @Inject(method = "renderIcons", at = @At("RETURN"))
    //? if >=1.20 {
    private void effectoverload$stackCounts(GuiGraphics g, int x, int step, Iterable<MobEffectInstance> effects, boolean wide, CallbackInfo ci) {
        if (wide) return; // the name carries the count
        int iconX = x + 7;
    //?} else if >=1.18 {
    /*private void effectoverload$stackCounts(com.mojang.blaze3d.vertex.PoseStack g, int x, int step, Iterable<MobEffectInstance> effects, boolean wide, CallbackInfo ci) {
        if (wide) return; // the name carries the count
        int iconX = x + 7;
    *///?} else if >=1.16 {
    /*private void effectoverload$stackCounts(com.mojang.blaze3d.vertex.PoseStack g, int x, int step, Iterable<MobEffectInstance> effects, CallbackInfo ci) {
        int iconX = x + 6;
    *///?} else {
    /*private void effectoverload$stackCounts(int x, int step, Iterable<MobEffectInstance> effects, CallbackInfo ci) {
        Object g = null;
        int iconX = x + 6;
    *///?}
        int top = ((AbstractContainerScreenAccessor) this).effectoverload$topPos();
        StackHud.inventoryIcons(g, effects, iconX, top, step);
    }

    //? if >=1.18 {
    @Inject(method = "getEffectName", at = @At("RETURN"), cancellable = true)
    private void effectoverload$stackName(MobEffectInstance instance, CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(StackHud.withCount(instance, cir.getReturnValue()));
    }
    //?}
}
//?}
