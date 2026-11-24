package dev.utherhel.effectsoverhaul.enchantment;

import dev.utherhel.effectsoverhaul.EffectsOverhaul;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jetbrains.annotations.Nullable;

public final class EffectsOverhaulEnchantments {

    @Nullable private static NegativeEffectProtectionEnchantment negativeEffectProtection;
    private static boolean registered = false;

    private EffectsOverhaulEnchantments() {}

    public static void register() {
        if (registered) return;
        registered = true;

        negativeEffectProtection = Registry.register(
                BuiltInRegistries.ENCHANTMENT,
                new ResourceLocation(EffectsOverhaul.MOD_ID, "negative_effect_protection"),
                new NegativeEffectProtectionEnchantment(Enchantment.Rarity.UNCOMMON));
    }

    public static NegativeEffectProtectionEnchantment negativeEffectProtection() {
        if (negativeEffectProtection == null) {
            throw new IllegalStateException("EffectsOverhaulEnchantments.register() has not run yet");
        }
        return negativeEffectProtection;
    }

    public static boolean isRegistered() {
        return registered;
    }
}
