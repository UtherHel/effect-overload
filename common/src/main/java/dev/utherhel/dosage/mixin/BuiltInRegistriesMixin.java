package dev.utherhel.dosage.mixin;

import dev.utherhel.dosage.Dosage;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Registers the attributes, effects and enchantment just before vanilla freezes its registries: the attributes have to
 * exist before {@code createLivingAttributes} first runs (vanilla builds every entity's attributes during bootstrap), and
 * the effects refer to the attributes.
 */
@Mixin(BuiltInRegistries.class)
public abstract class BuiltInRegistriesMixin {
    @Inject(method = "bootStrap", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/registries/BuiltInRegistries;freeze()V"))
    private static void dosage$register(CallbackInfo ci) {
        Dosage.registerContent();
    }
}
