package dev.utherhel.effectoverload.dose;

import dev.utherhel.effectoverload.Compat;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.Nullable;

/**
 * One dose of an effect on one entity: a real vanilla {@link MobEffectInstance} (so its ticking, hidden weaker effects,
 * factor data and, on Forge, curative items behave exactly as in vanilla) plus who applied it.
 *
 * <p>{@code source} is the UUID of the entity that applied the dose, or {@code null} for the "ambient" dose: potions you
 * drink, beacons, blocks, commands from the console, every effect that has no source. There is at most one dose per
 * (effect, source), so a source re-applying its effect refreshes its dose like vanilla does.
 */
public final class Dose {
    private final UUID id;
    @Nullable private final UUID source;
    private MobEffectInstance instance;

    public Dose(UUID id, @Nullable UUID source, MobEffectInstance instance) {
        this.id = id;
        this.source = source;
        this.instance = instance;
    }

    public UUID id() {
        return id;
    }

    @Nullable
    public UUID source() {
        return source;
    }

    /** The ambient dose keeps vanilla's attribute modifier ids, so a single dose is exactly vanilla. */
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
        int c = Integer.compare(a.getAmplifier(), b.getAmplifier());
        if (c != 0) return c;
        if (a.isInfiniteDuration() || b.isInfiniteDuration()) {
            return Boolean.compare(a.isInfiniteDuration(), b.isInfiniteDuration());
        }
        return Integer.compare(a.getDuration(), b.getDuration());
    }

    /** The instance's own NBT plus the dose ids. */
    public CompoundTag save() {
        CompoundTag tag = Compat.save(instance);
        Compat.putUuid(tag, "effect_overload:id", id);
        if (source != null) Compat.putUuid(tag, "effect_overload:source", source);
        return tag;
    }

    @Nullable
    public static Dose load(CompoundTag tag) {
        MobEffectInstance instance = Compat.load(tag);
        if (instance == null) return null; // the mod that added the effect is gone
        UUID id = Compat.uuid(tag, "effect_overload:id");
        return new Dose(id == null ? UUID.randomUUID() : id, Compat.uuid(tag, "effect_overload:source"), instance);
    }
}
