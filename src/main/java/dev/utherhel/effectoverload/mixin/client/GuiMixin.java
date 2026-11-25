package dev.utherhel.effectoverload.mixin.client;

import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import dev.utherhel.effectoverload.client.StackHud;
//? if >=26.2 {
/*import net.minecraft.client.gui.Hud;
*///?} else {
import net.minecraft.client.gui.Gui;
//?}
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The HUD effect icons (Gui, from 26.2 Hud): vanilla draws one per stack group, then the counts go on top. */
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
//? if >=26.2 {
/*@Mixin(Hud.class)
*///?} else {
@Mixin(Gui.class)
//?}
public abstract class GuiMixin {
    //? if >=26.1 {
    /*private static final String EFFECTS = "extractEffects";
    *///?} else {
    private static final String EFFECTS = "renderEffects";
    //?}

    @Inject(method = EFFECTS, at = @At("HEAD"))
    private void effectoverload$groupStacks(CallbackInfo ci) {
        StackHud.begin();
    }

    //? if >=1.21 {
    /*@Inject(method = EFFECTS, at = @At("RETURN"))
    private void effectoverload$stackCounts(GuiGraphics g, net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        StackHud.endHud(g);
    }
    *///?} else if >=1.20.5 {
    /*@Inject(method = EFFECTS, at = @At("RETURN"))
    private void effectoverload$stackCounts(GuiGraphics g, float partialTick, CallbackInfo ci) {
        StackHud.endHud(g);
    }
    *///?} else if >=1.20 {
    @Inject(method = EFFECTS, at = @At("RETURN"))
    private void effectoverload$stackCounts(GuiGraphics g, CallbackInfo ci) {
        StackHud.endHud(g);
    }
    //?} else if >=1.16 {
    /*@Inject(method = EFFECTS, at = @At("RETURN"))
    private void effectoverload$stackCounts(com.mojang.blaze3d.vertex.PoseStack pose, CallbackInfo ci) {
        StackHud.endHud(pose);
    }
    *///?} else {
    /*@Inject(method = EFFECTS, at = @At("RETURN"))
    private void effectoverload$stackCounts(CallbackInfo ci) {
        StackHud.endHud(null);
    }
    *///?}
}
