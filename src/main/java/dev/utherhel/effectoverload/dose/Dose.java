package dev.utherhel.effectoverload.dose;

import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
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

    /** The ambient dose keeps vanilla's attribute modifier UUIDs, so a single dose is exactly vanilla. */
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
        return instance.getEffect();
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

    /** {@link MobEffectInstance#save} plus the dose ids; the effect is also kept by name, numeric ids shift. */
    public CompoundTag save() {
        CompoundTag tag = instance.save(new CompoundTag());
        tag.putString("effect_overload:effect", String.valueOf(BuiltInRegistries.MOB_EFFECT.getKey(instance.getEffect())));
        tag.putUUID("effect_overload:id", id);
        if (source != null) tag.putUUID("effect_overload:source", source);
        return tag;
    }

    @Nullable
    public static Dose load(CompoundTag tag) {
        if (tag.contains("effect_overload:effect", 8)) {
            ResourceLocation name = ResourceLocation.tryParse(tag.getString("effect_overload:effect"));
            MobEffect effect = name == null ? null : BuiltInRegistries.MOB_EFFECT.get(name);
            if (effect == null) return null; // the mod that added it is gone
            tag = tag.copy();
            tag.putInt("Id", BuiltInRegistries.MOB_EFFECT.getId(effect));
        }
        MobEffectInstance instance = MobEffectInstance.load(tag);
        if (instance == null) return null;
        UUID id = tag.hasUUID("effect_overload:id") ? tag.getUUID("effect_overload:id") : UUID.randomUUID();
        UUID source = tag.hasUUID("effect_overload:source") ? tag.getUUID("effect_overload:source") : null;
        return new Dose(id, source, instance);
    }
}
