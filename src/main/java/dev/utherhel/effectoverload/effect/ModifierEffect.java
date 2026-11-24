package dev.utherhel.effectoverload.effect;

import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
//? if <1.20.2 {
import net.minecraft.world.entity.LivingEntity;
//?}

/**
 * An effect that only moves one attribute. It adds its modifier itself instead of through vanilla's modifier templates
 * (which change shape in almost every version), and scales it per level: vanilla's linear {@code amount * level} would
 * make level II of a -50% duration multiplier -100%, dropping every dose. {@code MULTIPLY_TOTAL} scales geometrically
 * (x0.5, x0.25, x0.125 ... and x1.5, x2.25 ...), {@code ADDITION} stays linear. Doses get their own modifier ids through
 * {@code DoseContext} like every other effect.
 */
public class ModifierEffect extends MobEffect {
    private final Attribute attribute;
    private final UUID id;
    private final double amount;
    private final AttributeModifier.Operation operation;

    public ModifierEffect(MobEffectCategory category, int color, Attribute attribute, String id, double amount,
                          AttributeModifier.Operation operation) {
        super(category, color);
        this.attribute = attribute;
        this.id = UUID.fromString(id);
        this.amount = amount;
        this.operation = operation;
    }

    public double value(int amplifier) {
        if (operation == AttributeModifier.Operation.MULTIPLY_TOTAL) return Math.pow(1.0D + amount, amplifier + 1) - 1.0D;
        return amount * (amplifier + 1);
    }

    private void add(AttributeMap attributes, int amplifier) {
        AttributeInstance instance = attributes.getInstance(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        instance.addPermanentModifier(new AttributeModifier(id, getDescriptionId() + " " + amplifier, value(amplifier), operation));
    }

    private void remove(AttributeMap attributes) {
        AttributeInstance instance = attributes.getInstance(attribute);
        if (instance != null) instance.removeModifier(id);
    }

    //? if <1.20.2 {
    @Override
    public void addAttributeModifiers(LivingEntity entity, AttributeMap attributes, int amplifier) {
        add(attributes, amplifier);
    }

    @Override
    public void removeAttributeModifiers(LivingEntity entity, AttributeMap attributes, int amplifier) {
        remove(attributes);
    }
    //?} else {
    /*@Override
    public void addAttributeModifiers(AttributeMap attributes, int amplifier) {
        add(attributes, amplifier);
    }

    @Override
    public void removeAttributeModifiers(AttributeMap attributes) {
        remove(attributes);
    }
    *///?}
}
