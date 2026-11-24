package dev.utherhel.effectoverload.dose;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;
//? if >=1.21 {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/**
 * Which dose the effect callbacks currently run for. Vanilla gives an effect's attribute modifiers one fixed id per
 * effect, so two doses of Speed would overwrite each other's modifier; while a sourced dose's {@code onEffectAdded /
 * Updated / Removed} runs, {@code AttributeInstanceMixin} swaps every modifier id that reaches an attribute for one
 * derived from the dose. The ambient dose keeps vanilla's id. Working on the attribute side instead of in
 * {@code MobEffect} makes this independent of how each Minecraft version builds the modifiers, and covers effects that
 * add their own (Absorption, Health Boost, modded ones), whose side effects then run once per dose too.
 */
public final class DoseContext {
    private static final ThreadLocal<Frame> CURRENT = new ThreadLocal<>();

    /** The dose, and the ids already derived in this frame (vanilla's own methods delegate to each other). */
    private static final class Frame {
        final Dose dose;
        final Set<Object> derived = new HashSet<>();

        Frame(Dose dose) {
            this.dose = dose;
        }
    }

    private DoseContext() {
    }

    public static void run(Dose dose, Runnable action) {
        Frame previous = CURRENT.get();
        CURRENT.set(dose.ambient() ? null : new Frame(dose));
        try {
            action.run();
        } finally {
            CURRENT.set(previous);
        }
    }

    //? if >=1.21 {
    /*public static ResourceLocation modifierId(ResourceLocation vanilla) {
        Frame f = CURRENT.get();
        if (f == null || f.derived.contains(vanilla)) return vanilla;
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(vanilla.getNamespace(),
            vanilla.getPath() + "/dose_" + f.dose.id());
        f.derived.add(id);
        return id;
    }

    public static AttributeModifier remap(AttributeModifier m) {
        ResourceLocation id = modifierId(m.id());
        return id.equals(m.id()) ? m : new AttributeModifier(id, m.amount(), m.operation());
    }
    *///?} else if >=1.20.5 {
    /*public static UUID modifierId(UUID vanilla) {
        Frame f = CURRENT.get();
        if (f == null || f.derived.contains(vanilla)) return vanilla;
        UUID d = f.dose.id();
        UUID id = new UUID(vanilla.getMostSignificantBits() ^ d.getMostSignificantBits(),
            vanilla.getLeastSignificantBits() ^ d.getLeastSignificantBits());
        f.derived.add(id);
        return id;
    }

    public static AttributeModifier remap(AttributeModifier m) {
        UUID id = modifierId(m.id());
        return id.equals(m.id()) ? m : new AttributeModifier(id, "effect_overload dose", m.amount(), m.operation());
    }
    *///?} else {
    public static UUID modifierId(UUID vanilla) {
        Frame f = CURRENT.get();
        if (f == null || f.derived.contains(vanilla)) return vanilla;
        UUID d = f.dose.id();
        UUID id = new UUID(vanilla.getMostSignificantBits() ^ d.getMostSignificantBits(),
            vanilla.getLeastSignificantBits() ^ d.getLeastSignificantBits());
        f.derived.add(id);
        return id;
    }

    public static AttributeModifier remap(AttributeModifier m) {
        UUID id = modifierId(m.getId());
        return id.equals(m.getId()) ? m : new AttributeModifier(id, "effect_overload dose", m.getAmount(), m.getOperation());
    }
    //?}

    /** For tests: the id a sourced dose gives vanilla's modifier {@code vanilla}. */
    @Nullable
    public static Object idFor(Dose dose, Object vanilla) {
        Object[] out = new Object[1];
        run(dose, () -> {
            //? if >=1.21 {
            /*out[0] = modifierId((ResourceLocation) vanilla);
            *///?} else {
            out[0] = modifierId((UUID) vanilla);
            //?}
        });
        return out[0];
    }
}
