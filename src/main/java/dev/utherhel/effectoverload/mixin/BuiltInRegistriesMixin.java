package dev.utherhel.effectoverload.mixin;

//? if >=1.19.3 {
import dev.utherhel.effectoverload.EffectOverload;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Registers the attributes, effects and enchantment just before vanilla freezes its registries (from 1.19.3; before, they stay open and the loader entry point registers): the attributes have to
 * exist before {@code createLivingAttributes} first runs (vanilla builds every entity's attributes during bootstrap), and
 * the effects refer to the attributes.
 */
@Mixin(BuiltInRegistries.class)
public abstract class BuiltInRegistriesMixin {
    @Inject(method = "bootStrap", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/registries/BuiltInRegistries;freeze()V"))
    private static void effectoverload$register(CallbackInfo ci) {
        EffectOverload.registerContent();
    }
}
//?}
