package dev.utherhel.effectsoverhaul.effect;

import net.minecraft.world.entity.LivingEntity;

/**
 * Duck interface mixed into {@link LivingEntity} to expose the parallel-effects holder.
 * Acquire via {@link #of(LivingEntity)}.
 */
public interface ParallelEffectsAccess {

    ParallelEffectsHolder effectsoverhaul$getHolder();

    /**
     * Marks the entity's effect data as needing a re-broadcast/re-render.
     * Mirrors {@code LivingEntity.effectsDirty}.
     */
    void effectsoverhaul$setEffectsDirty(boolean dirty);

    static ParallelEffectsAccess of(LivingEntity living) {
        return (ParallelEffectsAccess) living;
    }
}
