package dev.utherhel.effectsoverhaul.effect;

import com.google.common.collect.ImmutableList;
import dev.utherhel.effectsoverhaul.EffectsOverhaul;
import dev.utherhel.effectsoverhaul.attribute.EffectsOverhaulAttributes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Registers the mod's mob effects. Each effect's {@link MobEffect#getAttributeModifiers()}
 * mirrors a slice of the avoidance / duration attribute system.
 *
 * <p>The avoidance attributes use {@code [1.0 .. 2.0]} where {@code +x ADDITION} means
 * "+x×100% chance to avoid". The duration attributes are multipliers (default {@code 1.0}).
 *
 * <p>Each effect amplifier (level) scales the modifier value linearly via
 * {@link AttributeBackedMobEffect#getAttributeModifierValue(int, AttributeModifier)}.
 */
public final class EffectsOverhaulEffects {

    @Nullable private static MobEffect effectResistance;
    @Nullable private static MobEffect effectImmunity;
    @Nullable private static MobEffect effectVulnerability;
    @Nullable private static MobEffect empoweredBuffs;
    @Nullable private static MobEffect weakenedBuffs;

    private static boolean registered = false;

    private EffectsOverhaulEffects() {}

    public static void register() {
        if (registered) return;
        registered = true;

        // Beneficial: each level grants +25% chance to avoid HARMFUL effects (cap 100% at level IV).
        effectResistance = registerEffect("effect_resistance", MobEffectCategory.BENEFICIAL, 0x6BC97B,
                List.of(new AttributeBinding(EffectsOverhaulAttributes.chanceToAvoidEffects(MobEffectCategory.HARMFUL),
                        "f1d2cb09-9b3f-46f1-9d5e-6c0c8e2d9d33", 0.25D, AttributeModifier.Operation.ADDITION)));

        // Beneficial: each level grants +25% chance to avoid ANY incoming effect.
        effectImmunity = registerEffect("effect_immunity", MobEffectCategory.BENEFICIAL, 0xFFFFFFFF,
                List.of(new AttributeBinding(EffectsOverhaulAttributes.chanceToAvoidEffects(),
                        "8a4b3a18-7e3f-4a66-a118-30d5c6f3a27c", 0.25D, AttributeModifier.Operation.ADDITION)));

        // Harmful: each level multiplies HARMFUL effect duration by ×1.5 (and stacks with itself).
        effectVulnerability = registerEffect("effect_vulnerability", MobEffectCategory.HARMFUL, 0xC83C2A,
                List.of(new AttributeBinding(EffectsOverhaulAttributes.effectsDuration(MobEffectCategory.HARMFUL),
                        "6e8b7d50-1e9b-4e3d-9c44-9a37df7d8a2a", 0.5D, AttributeModifier.Operation.MULTIPLY_TOTAL)));

        // Beneficial: each level multiplies BENEFICIAL effect duration by ×1.5.
        empoweredBuffs = registerEffect("empowered_buffs", MobEffectCategory.BENEFICIAL, 0xFFD86B,
                List.of(new AttributeBinding(EffectsOverhaulAttributes.effectsDuration(MobEffectCategory.BENEFICIAL),
                        "27a4f1de-30e0-4d2d-93f7-1f1a9d4b6f5b", 0.5D, AttributeModifier.Operation.MULTIPLY_TOTAL)));

        // Harmful: each level multiplies BENEFICIAL effect duration by ×0.5 (i.e. shorter buffs).
        weakenedBuffs = registerEffect("weakened_buffs", MobEffectCategory.HARMFUL, 0x8B5A8A,
                List.of(new AttributeBinding(EffectsOverhaulAttributes.effectsDuration(MobEffectCategory.BENEFICIAL),
                        "9b2c8c71-4f5d-4d9e-87fb-0a14e8c3e8d1", -0.5D, AttributeModifier.Operation.MULTIPLY_TOTAL)));
    }

    private static MobEffect registerEffect(String path, MobEffectCategory category, int color, List<AttributeBinding> bindings) {
        ResourceLocation id = new ResourceLocation(EffectsOverhaul.MOD_ID, path);
        AttributeBackedMobEffect effect = new AttributeBackedMobEffect(category, color, ImmutableList.copyOf(bindings));
        for (AttributeBinding binding : bindings) {
            effect.addAttributeModifier(binding.attribute, binding.uuid, binding.amount, binding.operation);
        }
        return Registry.register(BuiltInRegistries.MOB_EFFECT, id, effect);
    }

    public static MobEffect effectResistance()    { return require(effectResistance); }
    public static MobEffect effectImmunity()      { return require(effectImmunity); }
    public static MobEffect effectVulnerability() { return require(effectVulnerability); }
    public static MobEffect empoweredBuffs()      { return require(empoweredBuffs); }
    public static MobEffect weakenedBuffs()       { return require(weakenedBuffs); }

    private static <T> T require(@Nullable T value) {
        if (value == null) {
            throw new IllegalStateException("EffectsOverhaulEffects.register() has not run yet");
        }
        return value;
    }

    /** Lightweight tuple describing an attribute modifier baked into an effect. */
    public record AttributeBinding(Attribute attribute, String uuid, double amount, AttributeModifier.Operation operation) {}
}
