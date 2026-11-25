package dev.utherhel.effectoverload.stack;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;
//? if >=1.21 {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/**
 * Which stack the effect callbacks currently run for. Vanilla gives an effect's attribute modifiers one fixed id per
 * effect, so two stacks of Speed would overwrite each other's modifier; while a sourced stack's {@code onEffectAdded /
 * Updated / Removed} runs, {@code AttributeInstanceMixin} swaps every modifier id that reaches an attribute for one
 * derived from the stack. The ambient stack keeps vanilla's id. Working on the attribute side instead of in
 * {@code MobEffect} makes this independent of how each Minecraft version builds the modifiers, and covers effects that
 * add their own (Absorption, Health Boost, modded ones), whose side effects then run once per stack too.
 */
public final class StackContext {
    private static final ThreadLocal<Frame> CURRENT = new ThreadLocal<>();

    /** The stack, and the ids already derived in this frame (vanilla's own methods delegate to each other). */
    private static final class Frame {
        final EffectStack stack;
        final Set<Object> derived = new HashSet<>();

        Frame(EffectStack stack) {
            this.stack = stack;
        }
    }

    private StackContext() {
    }

    public static void run(EffectStack stack, Runnable action) {
        Frame previous = CURRENT.get();
        CURRENT.set(stack.ambient() ? null : new Frame(stack));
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
            vanilla.getPath() + "/stack_" + f.stack.id());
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
        UUID d = f.stack.id();
        UUID id = new UUID(vanilla.getMostSignificantBits() ^ d.getMostSignificantBits(),
            vanilla.getLeastSignificantBits() ^ d.getLeastSignificantBits());
        f.derived.add(id);
        return id;
    }

    public static AttributeModifier remap(AttributeModifier m) {
        UUID id = modifierId(m.id());
        return id.equals(m.id()) ? m : new AttributeModifier(id, "effect_overload stack", m.amount(), m.operation());
    }
    *///?} else {
    public static UUID modifierId(UUID vanilla) {
        Frame f = CURRENT.get();
        if (f == null || f.derived.contains(vanilla)) return vanilla;
        UUID d = f.stack.id();
        UUID id = new UUID(vanilla.getMostSignificantBits() ^ d.getMostSignificantBits(),
            vanilla.getLeastSignificantBits() ^ d.getLeastSignificantBits());
        f.derived.add(id);
        return id;
    }

    public static AttributeModifier remap(AttributeModifier m) {
        UUID id = modifierId(m.getId());
        return id.equals(m.getId()) ? m : new AttributeModifier(id, "effect_overload stack", m.getAmount(), m.getOperation());
    }
    //?}

    /** For tests: the id a sourced stack gives vanilla's modifier {@code vanilla}. */
    @Nullable
    public static Object idFor(EffectStack stack, Object vanilla) {
        Object[] out = new Object[1];
        run(stack, () -> {
            //? if >=1.21 {
            /*out[0] = modifierId((ResourceLocation) vanilla);
            *///?} else {
            out[0] = modifierId((UUID) vanilla);
            //?}
        });
        return out[0];
    }
}
