package dev.utherhel.effectoverload.mixin.client;

//? if >=1.21.2 <1.21.11 {
/*import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import dev.utherhel.effectoverload.client.StackHud;
import dev.utherhel.effectoverload.stack.StackView;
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

// The inventory's effect list 1.21.2 - 1.21.10 (renderEffects in each, public from 1.21.6 with the tooltip split off into
// renderTooltip): vanilla draws one row per stack group, with the count in its name; compact icons get it on top.
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
    @Shadow @Final private AbstractContainerScreen<?> screen;

    @Inject(method = "renderEffects", at = @At("HEAD"))
    private void effectoverload$groupStacks(CallbackInfo ci) {
        StackHud.begin();
    }

    @Inject(method = "renderEffects", at = @At("RETURN"))
    private void effectoverload$done(CallbackInfo ci) {
        StackView.end();
    }

    @Inject(method = "renderIcons", at = @At("RETURN"))
    private void effectoverload$stackCounts(GuiGraphics g, int x, int step, Iterable<MobEffectInstance> effects, boolean wide, CallbackInfo ci) {
        if (wide) return; // the name carries the count
        StackHud.inventoryIcons(g, effects, x + 7, ((AbstractContainerScreenAccessor) screen).effectoverload$topPos(), step);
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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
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

// The inventory's effect list from 1.21.11 (render / renderEffects, extractRenderState / extractEffects from 26.1):
// vanilla draws one row per stack group, with the count in its name; rows too narrow for a name get it on the icon.
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
    @Shadow @Final private AbstractContainerScreen<?> screen;

    @Inject(method = {"render", "extractRenderState"}, at = @At("HEAD"))
    private void effectoverload$groupStacks(CallbackInfo ci) {
        StackHud.begin();
    }

    @Inject(method = {"render", "extractRenderState"}, at = @At("RETURN"))
    private void effectoverload$done(CallbackInfo ci) {
        StackView.end();
    }

    // the list, x and row step vanilla settled on (after the loader's RenderInventoryMobEffects event); the row is
    // width wide, and vanilla draws no text in it unless width - 32 - 7 > 0
    @Inject(method = {"renderEffects", "extractEffects"}, at = @At("RETURN"))
    private void effectoverload$stackCounts(GuiGraphics g, Collection<MobEffectInstance> effects, int x, int step, int mouseX, int mouseY, int width, CallbackInfo ci) {
        if (width > 32 + 7) return; // the name carries the count
        List<MobEffectInstance> drawn = new ArrayList<>(effects);
        drawn.sort(Comparator.naturalOrder()); // vanilla's Ordering.natural().sortedCopy
        StackHud.inventoryIcons(g, drawn, x + 7, ((AbstractContainerScreenAccessor) screen).effectoverload$topPos(), step);
    }

    @Inject(method = "getEffectName", at = @At("RETURN"), cancellable = true)
    private void effectoverload$stackName(MobEffectInstance instance, CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(StackHud.withCount(instance, cir.getReturnValue()));
    }
}
*///?}
