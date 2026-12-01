package dev.utherhel.effectoverload.stack;

import java.nio.ByteBuffer;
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
 *
 * <p>The derivation is one-way and idempotent: a derived id is recognised as such (a marker in the UUID, the
 * {@code /stack_<id>} suffix from 1.21) and passes unchanged, so vanilla methods that delegate to each other, or a
 * derived modifier reaching an attribute again under another stack, never derive twice or turn back into vanilla's id.
 *
 * <p>Saves from before this scheme: up to 1.20.6 a stack's id was {@code vanilla XOR stack}, from 1.21 the suffix could
 * be doubled. Those ids are still in the attributes' NBT, so removing a stack's modifier also removes its legacy id
 * ({@code legacyModifierId}, see {@code AttributeInstanceMixin}).
 */
public final class StackContext {
    private static final ThreadLocal<EffectStack> CURRENT = new ThreadLocal<>();

    private StackContext() {
    }

    public static void run(EffectStack stack, Runnable action) {
        EffectStack previous = CURRENT.get();
        CURRENT.set(stack.ambient() ? null : stack);
        try {
            action.run();
        } finally {
            CURRENT.set(previous);
        }
    }

    /** Leaves the current stack until {@link #resume}: the attribute calls in between use the ids they are given. */
    @Nullable
    public static EffectStack suspend() {
        EffectStack previous = CURRENT.get();
        CURRENT.set(null);
        return previous;
    }

    public static void resume(@Nullable EffectStack previous) {
        CURRENT.set(previous);
    }

    //? if >=1.21 {
    /*private static final String SUFFIX = "/stack_";

    // whether the id ends in /stack_<uuid>
    public static boolean isDerived(ResourceLocation id) {
        String path = id.getPath();
        int at = path.lastIndexOf(SUFFIX);
        return at >= 0 && path.length() - at - SUFFIX.length() == 36;
    }

    public static ResourceLocation modifierId(ResourceLocation vanilla) {
        EffectStack stack = CURRENT.get();
        if (stack == null || isDerived(vanilla)) return vanilla;
        return ResourceLocation.fromNamespaceAndPath(vanilla.getNamespace(), vanilla.getPath() + SUFFIX + stack.id());
    }

    // the doubled suffix older versions could write; null outside a sourced stack
    @Nullable
    public static ResourceLocation legacyModifierId(ResourceLocation vanilla) {
        EffectStack stack = CURRENT.get();
        if (stack == null || isDerived(vanilla)) return null;
        String suffix = SUFFIX + stack.id();
        return ResourceLocation.fromNamespaceAndPath(vanilla.getNamespace(), vanilla.getPath() + suffix + suffix);
    }

    public static AttributeModifier remap(AttributeModifier m) {
        ResourceLocation id = modifierId(m.id());
        return id.equals(m.id()) ? m : new AttributeModifier(id, m.amount(), m.operation());
    }
    *///?} else {
    // version 8 (RFC 9562, custom) and a 12-bit tag in the low 16 bits of the high word mark a derived UUID
    private static final long MARK = 0x8E0FL;

    public static boolean isDerived(UUID id) {
        return (id.getMostSignificantBits() & 0xFFFFL) == MARK && id.variant() == 2;
    }

    // a name-based hash of (vanilla id, stack id) with the marker: deterministic, not reversible, never vanilla's
    static UUID derive(UUID vanilla, UUID stack) {
        ByteBuffer b = ByteBuffer.allocate(32);
        b.putLong(vanilla.getMostSignificantBits()).putLong(vanilla.getLeastSignificantBits());
        b.putLong(stack.getMostSignificantBits()).putLong(stack.getLeastSignificantBits());
        UUID h = UUID.nameUUIDFromBytes(b.array());
        return new UUID((h.getMostSignificantBits() & ~0xFFFFL) | MARK, h.getLeastSignificantBits());
    }

    public static UUID modifierId(UUID vanilla) {
        EffectStack stack = CURRENT.get();
        if (stack == null || isDerived(vanilla)) return vanilla;
        return derive(vanilla, stack.id());
    }

    // the id the previous versions gave the stack's modifier (vanilla XOR stack); null outside a sourced stack
    @Nullable
    public static UUID legacyModifierId(UUID vanilla) {
        EffectStack stack = CURRENT.get();
        if (stack == null || isDerived(vanilla)) return null;
        UUID d = stack.id();
        return new UUID(vanilla.getMostSignificantBits() ^ d.getMostSignificantBits(),
            vanilla.getLeastSignificantBits() ^ d.getLeastSignificantBits());
    }

    public static AttributeModifier remap(AttributeModifier m) {
        UUID vanilla = idOf(m);
        UUID id = modifierId(vanilla);
        return id.equals(vanilla) ? m : withId(m, id);
    }

    // m under its legacy id, for removing it from an attribute; null outside a sourced stack
    @Nullable
    public static AttributeModifier legacyRemap(AttributeModifier m) {
        UUID id = legacyModifierId(idOf(m));
        return id == null ? null : withId(m, id);
    }

    private static UUID idOf(AttributeModifier m) {
        //? if >=1.20.5 {
        /*return m.id();
        *///?} else {
        return m.getId();
        //?}
    }

    private static AttributeModifier withId(AttributeModifier m, UUID id) {
        //? if >=1.20.5 {
        /*return new AttributeModifier(id, "effect_overload stack", m.amount(), m.operation());
        *///?} else {
        return new AttributeModifier(id, "effect_overload stack", m.getAmount(), m.getOperation());
        //?}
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
