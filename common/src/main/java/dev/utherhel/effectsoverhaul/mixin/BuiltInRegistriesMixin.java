package dev.utherhel.effectsoverhaul.mixin;

import dev.utherhel.effectsoverhaul.attribute.EffectsOverhaulAttributes;
import dev.utherhel.effectsoverhaul.effect.EffectsOverhaulEffects;
import dev.utherhel.effectsoverhaul.enchantment.EffectsOverhaulEnchantments;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Registers all Effects Overhaul content into vanilla {@link BuiltInRegistries} just
 * before vanilla freezes them. Order matters — attributes must be registered before
 * the effects that reference them.
 */
@Mixin(BuiltInRegistries.class)
public abstract class BuiltInRegistriesMixin {

    @Inject(
            method = "bootStrap",
            at = @At(value = "INVOKE",
                     target = "Lnet/minecraft/core/registries/BuiltInRegistries;freeze()V",
                     shift = At.Shift.BEFORE)
    )
    private static void effectsoverhaul$registerContent(CallbackInfo ci) {
        EffectsOverhaulAttributes.register();
        EffectsOverhaulEffects.register();
        EffectsOverhaulEnchantments.register();
    }
}
