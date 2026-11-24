package dev.utherhel.effectoverload.effect;

import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.attribute.EffectOverloadAttributes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

/** The effects of EffectOverload; each moves one avoidance or duration attribute (see {@link EffectOverloadAttributes}). */
public final class EffectOverloadEffects {
    /** +25% chance per level to avoid harmful effects (level IV: immune). */
    public static MobEffect warding;
    /** +25% chance per level to avoid any effect, good or bad. */
    public static MobEffect immunity;
    /** Harmful effects last x1.5 per level. */
    public static MobEffect vulnerability;
    /** Beneficial effects last x1.5 per level. */
    public static MobEffect potency;
    /** Beneficial effects last x0.5 per level. */
    public static MobEffect dissipation;

    private EffectOverloadEffects() {
    }

    /** Idempotent: Fabric API runs {@code BuiltInRegistries.bootStrap} a second time when the server starts. */
    public static synchronized void register() {
        if (warding != null) return;
        warding = register("warding", MobEffectCategory.BENEFICIAL, 0x6BC97B,
            EffectOverloadAttributes.avoidance(MobEffectCategory.HARMFUL), "f1d2cb09-9b3f-46f1-9d5e-6c0c8e2d9d33", 0.25D, Operation.ADDITION);
        immunity = register("immunity", MobEffectCategory.BENEFICIAL, 0xF2F2E6,
            EffectOverloadAttributes.effectAvoidance, "8a4b3a18-7e3f-4a66-a118-30d5c6f3a27c", 0.25D, Operation.ADDITION);
        vulnerability = register("vulnerability", MobEffectCategory.HARMFUL, 0xC83C2A,
            EffectOverloadAttributes.duration(MobEffectCategory.HARMFUL), "6e8b7d50-1e9b-4e3d-9c44-9a37df7d8a2a", 0.5D, Operation.MULTIPLY_TOTAL);
        potency = register("potency", MobEffectCategory.BENEFICIAL, 0xFFD86B,
            EffectOverloadAttributes.duration(MobEffectCategory.BENEFICIAL), "27a4f1de-30e0-4d2d-93f7-1f1a9d4b6f5b", 0.5D, Operation.MULTIPLY_TOTAL);
        dissipation = register("dissipation", MobEffectCategory.HARMFUL, 0x8B5A8A,
            EffectOverloadAttributes.duration(MobEffectCategory.BENEFICIAL), "9b2c8c71-4f5d-4d9e-87fb-0a14e8c3e8d1", -0.5D, Operation.MULTIPLY_TOTAL);
    }

    private static MobEffect register(String path, MobEffectCategory category, int color, Attribute attribute,
                                      String uuid, double amount, Operation op) {
        MobEffect effect = new ModifierEffect(category, color).addAttributeModifier(attribute, uuid, amount, op);
        return Registry.register(BuiltInRegistries.MOB_EFFECT, EffectOverload.id(path), effect);
    }
}
