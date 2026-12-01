package dev.utherhel.effectoverload.attribute;

import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
//? if >=1.16 {
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
//?} else {
/*import net.minecraft.world.entity.ai.attributes.BaseAttributeMap;
*///?}
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

/**
 * Every living entity gets these attributes.
 *
 * <ul>
 *   <li>{@code effect_overload:effect_avoidance} and {@code effect_overload:<harmful|beneficial|neutral>_effect_avoidance}: the chance
 *   (0..1, default 0) to shrug off a new stack. The general and the category chance are independent rolls:
 *   {@code 1 - (1 - general) * (1 - category)}. Refreshing a stack you already have is never avoided, so a beacon's
 *   effect does not flicker.</li>
 *   <li>{@code effect_overload:effect_duration} and {@code effect_overload:<category>_effect_duration}: duration multipliers (0..64,
 *   default 1) applied to every stack when it is added or refreshed, multiplied together. 0 drops the stack.</li>
 * </ul>
 * Only effects whose data file sets {@code avoidable} / {@code duration_scaling} are touched (see EffectOverloadSettings).
 */
public final class EffectOverloadAttributes {
    public static Attribute effectAvoidance;
    public static Attribute effectDuration;
    private static final Map<MobEffectCategory, Attribute> AVOIDANCE = new EnumMap<>(MobEffectCategory.class);
    private static final Map<MobEffectCategory, Attribute> DURATION = new EnumMap<>(MobEffectCategory.class);

    private EffectOverloadAttributes() {
    }

    /**
     * Idempotent. Runs from whichever comes first: vanilla's bootstrap building every entity's default attributes
     * ({@code createLivingAttributes}, before the registries are frozen) or {@code BuiltInRegistriesMixin}.
     */
    public static synchronized void register() {
        if (effectAvoidance != null) return;
        effectAvoidance = register("effect_avoidance", 0.0D, 0.0D, 1.0D);
        effectDuration = register("effect_duration", 1.0D, 0.0D, 64.0D);
        for (MobEffectCategory c : MobEffectCategory.values()) {
            String name = c.name().toLowerCase(java.util.Locale.ROOT);
            AVOIDANCE.put(c, register(name + "_effect_avoidance", 0.0D, 0.0D, 1.0D));
            DURATION.put(c, register(name + "_effect_duration", 1.0D, 0.0D, 64.0D));
        }
    }

    //? if >=1.16 {
    private static Attribute register(String path, double base, double min, double max) {
        Attribute a = new RangedAttribute("attribute.name." + EffectOverload.MOD_ID + "." + path, base, min, max).setSyncable(true);
        return Compat.register(Compat.ATTRIBUTES, EffectOverload.id(path), a);
    }

    public static void addTo(AttributeSupplier.Builder builder) {
        // the first call comes from vanilla's bootstrap (default attributes): register everything there, like vanilla
        // content (up to 1.19.2 the registries are not frozen afterwards, but Forge locks them once mods load)
        EffectOverload.registerContent();
        builder.add(Compat.ref(effectAvoidance)).add(Compat.ref(effectDuration));
        for (MobEffectCategory c : MobEffectCategory.values()) builder.add(Compat.ref(AVOIDANCE.get(c))).add(Compat.ref(DURATION.get(c)));
    }
    //?} else {
    /*// up to 1.15 attributes have no registry: they are known by name and each entity registers its own
    private static Attribute register(String path, double base, double min, double max) {
        return new RangedAttribute(null, EffectOverload.MOD_ID + "." + path, base, min, max).setSyncable(true);
    }

    public static void addTo(BaseAttributeMap attributes) {
        register();
        attributes.registerAttribute(effectAvoidance);
        attributes.registerAttribute(effectDuration);
        for (MobEffectCategory c : MobEffectCategory.values()) {
            attributes.registerAttribute(AVOIDANCE.get(c));
            attributes.registerAttribute(DURATION.get(c));
        }
    }
    *///?}

    public static Attribute avoidance(MobEffectCategory category) {
        return AVOIDANCE.get(category);
    }

    public static Attribute duration(MobEffectCategory category) {
        return DURATION.get(category);
    }

    public static double avoidChance(LivingEntity entity, MobEffect effect) {
        double general = Mth.clamp(value(entity, effectAvoidance, 0.0D), 0.0D, 1.0D);
        double category = Mth.clamp(value(entity, avoidance(category(effect)), 0.0D), 0.0D, 1.0D);
        return 1.0D - (1.0D - general) * (1.0D - category);
    }

    /** Effects not set as {@code avoidable} in their data file are never avoided. */
    public static boolean rollAvoid(LivingEntity entity, MobEffect effect) {
        if (EffectOverloadSettings.of(entity).unavoidable(effect)) return false;
        double chance = avoidChance(entity, effect);
        return chance > 0.0D && (chance >= 1.0D || entity.getRandom().nextDouble() < chance);
    }

    /** 1 for effects without {@code duration_scaling} in their data file. */
    public static double durationMultiplier(LivingEntity entity, MobEffect effect) {
        if (EffectOverloadSettings.of(entity).fixedDuration(effect)) return 1.0D;
        return Math.max(0.0D, value(entity, effectDuration, 1.0D) * value(entity, duration(category(effect)), 1.0D));
    }

    /** A mod's effect may have no category: it counts as neutral. */
    private static MobEffectCategory category(MobEffect effect) {
        MobEffectCategory c = Compat.category(effect);
        return c == null ? MobEffectCategory.NEUTRAL : c;
    }

    /** The attribute value, or {@code fallback} for an entity built without it (a mod's own attribute supplier). */
    private static double value(LivingEntity entity, Attribute attribute, double fallback) {
        if (attribute == null) return fallback;
        AttributeInstance instance = entity.getAttribute(Compat.ref(attribute));
        return instance == null ? fallback : instance.getValue();
    }
}
