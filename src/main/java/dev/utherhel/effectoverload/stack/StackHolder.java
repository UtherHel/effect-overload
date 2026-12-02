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
     * that already has this key (one stack per (effect, key)). When the effect already has {@code max_stacks} stacks, a
     * new key refreshes the stack that ends first instead (that stack keeps its own key and owner). The key is used as it
     * is: {@code stack_same_source} is applied by the caller ({@link StackRules#key}).
     *
     * @param owner who applies the stack ({@link EffectStack#owner()}), kept by a new stack only, may be null
     * @param sourceEntity the entity passed to the effect callbacks and loader events, may be null
     * @param force {@code false} for {@code addEffect}: on the server the avoidance roll (new stacks only) and the
     *     duration attributes apply, and an existing stack is only refreshed if vanilla's {@code update} accepts the new
     *     instance (stronger or longer); {@code true} for {@code forceAddEffect}: no roll, no scaling, an existing stack
     *     is replaced as it is
     * @return whether a stack was added or changed
     */
    boolean effectoverload$apply(MobEffectInstance instance, @Nullable UUID source, @Nullable UUID owner, @Nullable Entity sourceEntity,
                                 boolean force);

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
