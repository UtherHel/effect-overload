package dev.utherhel.effectsoverhaul.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * A simple {@link MobEffect} that exists solely to host attribute modifiers — its
 * {@code applyEffectTick} is a no-op because the effect's effect on the world is
 * mediated entirely through the modifiers it adds to a living entity's attribute map.
 */
public class AttributeBackedMobEffect extends MobEffect {

    public AttributeBackedMobEffect(MobEffectCategory category, int color, java.util.List<EffectsOverhaulEffects.AttributeBinding> bindings) {
        super(category, color);
    }

    @Override
    public void applyEffectTick(LivingEntity livingEntity, int amplifier) {
        // No periodic action; attribute modifiers carry the whole effect.
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return false;
    }
}
