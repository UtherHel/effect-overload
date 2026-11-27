package dev.utherhel.effectoverload.stack;

import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Mixed into {@link LivingEntity}; use {@link #of(LivingEntity)}. */
public interface StackHolder {
    EffectStacks effectoverload$stacks();

    /**
     * Adds a stack keyed by {@code source} (null = the ambient stack): a new stack, or a vanilla-style refresh of the stack
     * this source already has. Runs the avoidance roll and the duration attributes unless {@code force}.
     */
    boolean effectoverload$apply(MobEffectInstance instance, @Nullable UUID source, @Nullable Entity sourceEntity, boolean force);

    /** Removes the stacks matching {@code filter} with the remove callbacks (Forge: each may be vetoed by an event). */
    boolean effectoverload$removeIf(Predicate<MobEffectInstance> filter);

    /** Like {@link #effectoverload$removeIf} but without asking the loader; the filter does that itself (cures). */
    boolean effectoverload$removeMatching(Predicate<MobEffectInstance> filter);

    /** Client: a stack arrived from the server (new or updated). */
    void effectoverload$receive(EffectStack stack);

    /** Client: the server removed a stack. */
    void effectoverload$forget(UUID stackId);

    /** Client: the full set of stacks arrived from the server. */
    void effectoverload$receiveAll(Iterable<EffectStack> stacks);

    static StackHolder of(LivingEntity entity) {
        return (StackHolder) entity;
    }
}
