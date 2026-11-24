package dev.utherhel.effectsoverhaul.attribute;

import dev.utherhel.effectsoverhaul.EffectsOverhaul;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.jetbrains.annotations.Nullable;

/**
 * Attributes added by Effects Overhaul.
 *
 * <h3>Avoidance attributes ({@code chance_to_avoid_effects.*})</h3>
 * Range {@code [1.0 .. 2.0]}. {@code 1.0} = 0% chance to avoid (default), {@code 2.0} = 100%.
 * Multiple modifiers stack additively. The generic and category-specific values combine
 * as <em>independent</em> probability events (1 − (1 − a) × (1 − b)). For HARMFUL effects
 * the {@code negative_effect_protection} enchantment on equipped armor adds an extra
 * independent term.
 *
 * <h3>Duration attributes ({@code effects_duration.*})</h3>
 * Multipliers applied to the incoming effect's duration when it is first added.
 * Range {@code [0.0 .. 256.0]}, default {@code 1.0}. Final multiplier is
 * {@code generic × category} (multiplicative across the two scopes). A multiplier of
 * {@code 0} drops the effect entirely (we treat it as a save).
 *
 * <p>{@link #register()} must be called while {@link BuiltInRegistries#ATTRIBUTE} is
 * still mutable — done via {@code BuiltInRegistriesMixin}.
 */
public final class EffectsOverhaulAttributes {

    @Nullable private static Attribute chanceToAvoidEffects;
    @Nullable private static Attribute chanceToAvoidEffectsHarmful;
    @Nullable private static Attribute chanceToAvoidEffectsBeneficial;
    @Nullable private static Attribute chanceToAvoidEffectsNeutral;

    @Nullable private static Attribute effectsDuration;
    @Nullable private static Attribute effectsDurationHarmful;
    @Nullable private static Attribute effectsDurationBeneficial;
    @Nullable private static Attribute effectsDurationNeutral;

    private static boolean registered = false;

    private EffectsOverhaulAttributes() {}

    public static void register() {
        if (registered) return;
        registered = true;

        chanceToAvoidEffects           = registerChance("chance_to_avoid_effects");
        chanceToAvoidEffectsHarmful    = registerChance("chance_to_avoid_effects.harmful");
        chanceToAvoidEffectsBeneficial = registerChance("chance_to_avoid_effects.beneficial");
        chanceToAvoidEffectsNeutral    = registerChance("chance_to_avoid_effects.neutral");

        effectsDuration                = registerDuration("effects_duration");
        effectsDurationHarmful         = registerDuration("effects_duration.harmful");
        effectsDurationBeneficial      = registerDuration("effects_duration.beneficial");
        effectsDurationNeutral         = registerDuration("effects_duration.neutral");
    }

    private static Attribute registerChance(String path) {
        return registerOne(path, 1.0D, 1.0D, 2.0D);
    }

    private static Attribute registerDuration(String path) {
        return registerOne(path, 1.0D, 0.0D, 256.0D);
    }

    private static Attribute registerOne(String path, double defaultValue, double min, double max) {
        ResourceLocation id = new ResourceLocation(EffectsOverhaul.MOD_ID, path);
        String descriptionId = "attribute.name." + EffectsOverhaul.MOD_ID + "." + path;
        Attribute attribute = new RangedAttribute(descriptionId, defaultValue, min, max).setSyncable(true);
        return Registry.register(BuiltInRegistries.ATTRIBUTE, id, attribute);
    }

    /* --------------------------------------------------------------------- */
    /*  Avoidance                                                            */
    /* --------------------------------------------------------------------- */

    public static Attribute chanceToAvoidEffects() {
        return require(chanceToAvoidEffects);
    }

    public static Attribute chanceToAvoidEffects(MobEffectCategory category) {
        return switch (category) {
            case HARMFUL    -> require(chanceToAvoidEffectsHarmful);
            case BENEFICIAL -> require(chanceToAvoidEffectsBeneficial);
            case NEUTRAL    -> require(chanceToAvoidEffectsNeutral);
        };
    }

    /** @return raw chance in {@code [0..1]} expressed by an avoidance attribute value in {@code [1..2]}. */
    public static double chanceFromAttributeValue(double attributeValue) {
        return Mth.clamp(attributeValue - 1.0D, 0.0D, 1.0D);
    }

    /**
     * Combines the generic and category-specific avoidance chances as independent
     * probability events: {@code 1 - (1 - generic) * (1 - specific)}.
     */
    public static double computeAvoidChance(LivingEntity entity, MobEffect effect) {
        if (!registered) return 0.0D;
        double generic  = chanceFromAttributeValue(entity.getAttributeValue(chanceToAvoidEffects()));
        double specific = chanceFromAttributeValue(entity.getAttributeValue(chanceToAvoidEffects(effect.getCategory())));
        return Mth.clamp(1.0D - (1.0D - generic) * (1.0D - specific), 0.0D, 1.0D);
    }

    /** Rolls a save against the combined avoidance chance. */
    public static boolean shouldAvoid(LivingEntity entity, MobEffect effect, RandomSource random) {
        double chance = computeAvoidChance(entity, effect);
        if (chance <= 0.0D) return false;
        if (chance >= 1.0D) return true;
        return random.nextDouble() < chance;
    }

    /* --------------------------------------------------------------------- */
    /*  Duration                                                             */
    /* --------------------------------------------------------------------- */

    public static Attribute effectsDuration() {
        return require(effectsDuration);
    }

    public static Attribute effectsDuration(MobEffectCategory category) {
        return switch (category) {
            case HARMFUL    -> require(effectsDurationHarmful);
            case BENEFICIAL -> require(effectsDurationBeneficial);
            case NEUTRAL    -> require(effectsDurationNeutral);
        };
    }

    /** Multiplicative duration multiplier from generic and category-specific attributes. */
    public static double computeDurationMultiplier(LivingEntity entity, MobEffect effect) {
        if (!registered) return 1.0D;
        double generic  = entity.getAttributeValue(effectsDuration());
        double specific = entity.getAttributeValue(effectsDuration(effect.getCategory()));
        return Math.max(0.0D, generic * specific);
    }

    private static Attribute require(@Nullable Attribute attribute) {
        if (attribute == null) {
            throw new IllegalStateException("EffectsOverhaulAttributes.register() has not run yet");
        }
        return attribute;
    }
}
