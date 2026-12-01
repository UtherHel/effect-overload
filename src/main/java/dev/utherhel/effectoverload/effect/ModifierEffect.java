package dev.utherhel.effectoverload.effect;

import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
//? if >=1.16 {
import net.minecraft.world.entity.ai.attributes.AttributeMap;
//?} else {
/*import net.minecraft.world.entity.ai.attributes.BaseAttributeMap;
*///?}
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
//? if >=1.21 {
/*import dev.utherhel.effectoverload.EffectOverload;
import net.minecraft.resources.ResourceLocation;
*///?} else {
import java.util.UUID;
//?}
//? if <1.20.2 {
import net.minecraft.world.entity.LivingEntity;
//?}

/**
 * An effect that only moves one attribute. It adds its modifier itself instead of through vanilla's modifier templates
 * (which change shape in almost every version), and scales it per level: vanilla's linear {@code amount * level} would
 * make level II of a -50% duration multiplier -100%, dropping every stack. {@code MULTIPLY_TOTAL} scales geometrically
 * (x0.5, x0.25, x0.125 ... and x1.5, x2.25 ...), {@code ADDITION} stays linear. Stacks get their own modifier ids through
 * {@code StackContext} like every other effect.
 */
public class ModifierEffect extends MobEffect {
    private final Attribute attribute;
    //? if >=1.21 {
    /*private final ResourceLocation id;
    *///?} else {
    private final UUID id;
    //?}
    /** The default change per level; {@code strength} in the effect's data file overrides it. */
    private final double amount;
    private final String key;
    private final AttributeModifier.Operation operation;

    /** {@code name} gives the modifier id from 1.21 ({@code effect_overload:effect.<name>}), {@code uuid} before. */
    public ModifierEffect(MobEffectCategory category, int color, Attribute attribute, String name, String uuid, double amount,
                          AttributeModifier.Operation operation) {
        super(category, color);
        this.attribute = attribute;
        //? if >=1.21 {
        /*this.id = EffectOverload.id("effect." + name);
        *///?} else {
        this.id = UUID.fromString(uuid);
        //?}
        this.amount = amount;
        this.key = "effect_overload:" + name;
        this.operation = operation;
    }

    /** The factor a {@code MULTIPLY_TOTAL} effect may reach at most: the duration attributes stop at 64 anyway. */
    private static final double MAX_FACTOR = 64.0D;

    public double value(int amplifier) {
        double amount = EffectOverloadSettings.get().effectStrength(key, this.amount);
        if (!Double.isFinite(amount)) return 0.0D;
        if (operation == AttributeModifier.Operation.MULTIPLY_TOTAL) {
            // (1 + s)^(level) grows exponentially (/effect ... 255): keep the factor in [0, MAX_FACTOR], never negative or NaN
            double factor = Math.pow(Math.max(0.0D, 1.0D + amount), amplifier + 1);
            if (!(factor <= MAX_FACTOR)) factor = MAX_FACTOR; // also catches NaN and infinity
            return factor - 1.0D;
        }
        return amount * (amplifier + 1);
    }

    //? if >=1.16 {
    private void add(AttributeMap attributes, int amplifier) {
        AttributeInstance instance = attributes.getInstance(Compat.ref(attribute));
        if (instance == null) return;
        instance.removeModifier(id);
        //? if >=1.21 {
        /*Compat.addModifier(instance, new AttributeModifier(id, value(amplifier), operation));
        *///?} else {
        Compat.addModifier(instance, new AttributeModifier(id, getDescriptionId() + " " + amplifier, value(amplifier), operation));
        //?}
    }

    private void remove(AttributeMap attributes) {
        AttributeInstance instance = attributes.getInstance(Compat.ref(attribute));
        if (instance != null) instance.removeModifier(id);
    }
    //?}

    //? if <1.16 {
    /*private void add(BaseAttributeMap attributes, int amplifier) {
        AttributeInstance instance = attributes.getInstance(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        instance.addModifier(new AttributeModifier(id, getDescriptionId() + " " + amplifier, value(amplifier), operation));
    }

    @Override
    public void addAttributeModifiers(LivingEntity entity, BaseAttributeMap attributes, int amplifier) {
        add(attributes, amplifier);
    }

    @Override
    public void removeAttributeModifiers(LivingEntity entity, BaseAttributeMap attributes, int amplifier) {
        AttributeInstance instance = attributes.getInstance(attribute);
        if (instance != null) instance.removeModifier(id);
    }
    *///?} else if <1.20.2 {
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
