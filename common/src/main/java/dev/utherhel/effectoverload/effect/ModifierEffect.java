package dev.utherhel.effectoverload.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * An effect that only carries attribute modifiers. Vanilla scales a modifier linearly with the level
 * ({@code amount * (level)}), which for a duration multiplier of -50% means level II is -100%: every dose dropped. A
 * {@code MULTIPLY_TOTAL} modifier here scales geometrically instead, so each level multiplies once more: x0.5, x0.25,
 * x0.125 ... and x1.5, x2.25 ... {@code ADDITION} stays linear.
 */
public class ModifierEffect extends MobEffect {
    public ModifierEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public double getAttributeModifierValue(int amplifier, AttributeModifier modifier) {
        if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL) {
            return Math.pow(1.0D + modifier.getAmount(), amplifier + 1) - 1.0D;
        }
        return super.getAttributeModifierValue(amplifier, modifier);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return false;
    }
}
