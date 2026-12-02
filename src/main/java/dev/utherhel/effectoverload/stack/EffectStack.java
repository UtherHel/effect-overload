package dev.utherhel.effectoverload.stack;

import dev.utherhel.effectoverload.Compat;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.Nullable;

/**
 * One stack of an effect on one entity: a real vanilla {@link MobEffectInstance} (so its ticking, hidden weaker effects,
 * factor data and, on Forge, curative items behave exactly as in vanilla) plus who applied it.
 *
 * <p>{@code source} is the stack's key: an opaque UUID, or {@code null} for the "ambient" stack (potions you drink,
 * beacons, blocks, commands from the console, every effect that has no source). There is at most one stack per
 * (effect, key), so an application under a key a stack already has refreshes that stack like vanilla does. Normally the
 * key is the UUID of whoever is behind the source ({@link StackRules#owner}); {@code stack_same_source} gives every hit
 * a new random key and an area effect cloud its own UUID; {@link dev.utherhel.effectoverload.EffectOverloadApi#addStack}
 * and {@code /effect give ... <stacks>} use the keys they are given (the mode does not change those).
 *
 * <p>{@code owner} is who applied the stack through {@code addEffect}: the UUID of the entity behind the source (a
 * projectile's or a cloud's owner, see {@link StackRules#owner}), or {@code null}: the ambient stack, a stack added
 * under an explicit key ({@link dev.utherhel.effectoverload.EffectOverloadApi#addStack}, {@code /effect give ...
 * <stacks>}), or a stack saved before the field existed. It is not part of the key; {@code stack_same_source} refreshes
 * only stacks with an owner ({@link EffectStacks#latestBy}), so an ownerless stack is never refreshed by a hit or an
 * aura.
 */
public final class EffectStack {
    /** The NBT key of {@link #owner()}; the server keeps it to itself (the stack packets leave it out). */
    public static final String OWNER_TAG = "effect_overload:owner";
    private final UUID id;
    @Nullable private final UUID source;
    @Nullable private final UUID owner;
    private MobEffectInstance instance;

    public EffectStack(UUID id, @Nullable UUID source, @Nullable UUID owner, MobEffectInstance instance) {
        this.id = id;
        this.source = source;
        this.owner = owner;
        this.instance = instance;
    }

    public UUID id() {
        return id;
    }

    @Nullable
    public UUID source() {
        return source;
    }

    /** Who applied the stack (the entity behind its source), or null; see the class notes. Always null on the client. */
    @Nullable
    public UUID owner() {
        return owner;
    }

    /** The ambient stack keeps vanilla's attribute modifier ids, so a single stack is exactly vanilla. */
    public boolean ambient() {
        return source == null;
    }

    public MobEffectInstance instance() {
        return instance;
    }

    void replace(MobEffectInstance with) {
        this.instance = with;
    }

    public MobEffect effect() {
        return Compat.effect(instance);
    }

    /** Higher amplifier first, then the longer (infinite longest) duration. */
    public static int compareStrength(MobEffectInstance a, MobEffectInstance b) {
        int c = Integer.compare(level(a), level(b));
        if (c != 0) return c;
        if (Compat.infinite(a) || Compat.infinite(b)) {
            return Boolean.compare(Compat.infinite(a), Compat.infinite(b));
        }
        return Integer.compare(a.getDuration(), b.getDuration());
    }

    /**
     * The amplifier as the order of strength. Up to 1.20.4 it is saved as a signed byte, so level 200 reads back as -56:
     * compared unsigned, the order of the stacks does not change across a save and a load. From 1.20.5 the codec keeps
     * 0..255 as they are.
     */
    private static int level(MobEffectInstance i) {
        //? if <1.20.5 {
        return i.getAmplifier() & 0xFF;
        //?} else {
        /*return i.getAmplifier();
        *///?}
    }

    /**
     * The id of a stack saved without one (imported or hand-written NBT): derived from the effect and the source, so
     * every load gives the same id and the attribute modifiers derived from it are found again.
     */
    public static UUID fallbackId(MobEffect effect, @Nullable UUID source) {
        return UUID.nameUUIDFromBytes(("effect_overload:stack|" + Compat.key(effect) + "|" + source)
            .getBytes(StandardCharsets.UTF_8));
    }

    /** The instance's own NBT plus the stack ids. */
    public CompoundTag save() {
        CompoundTag tag = Compat.save(instance);
        Compat.putUuid(tag, "effect_overload:id", id);
        if (source != null) Compat.putUuid(tag, "effect_overload:source", source);
        if (owner != null) Compat.putUuid(tag, OWNER_TAG, owner);
        return tag;
    }

    @Nullable
    public static EffectStack load(CompoundTag tag) {
        MobEffectInstance instance = Compat.load(tag);
        if (instance == null) return null; // the mod that added the effect is gone
        UUID id = Compat.uuid(tag, "effect_overload:id");
        UUID source = Compat.uuid(tag, "effect_overload:source");
        UUID owner = Compat.uuid(tag, OWNER_TAG);
        return new EffectStack(id == null ? fallbackId(Compat.effect(instance), source) : id, source, owner, instance);
    }
}
