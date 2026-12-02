package dev.utherhel.effectoverload;

import dev.utherhel.effectoverload.stack.EffectStack;
import dev.utherhel.effectoverload.stack.StackHolder;
import dev.utherhel.effectoverload.stack.StackRules;
import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * For other mods and scripts. Plain vanilla calls already work with stacks: {@code addEffect(instance, source)} adds or
 * refreshes the source's stack, {@code getActiveEffects()} lists every stack, {@code getEffect} returns the strongest,
 * {@code removeEffect} removes every stack of the effect.
 *
 * <p>There is one stack per (effect, key) ({@link EffectStack#source()} is the key, null for the ambient stack); each
 * stack also records its {@link EffectStack#owner() owner}, who applied it. The {@code stack_same_source} setting only
 * changes the keys that {@code addEffect} picks; the explicit keys of {@link #addStack} are used as they are.
 */
public final class EffectOverloadApi {
    private EffectOverloadApi() {
    }

    /**
     * Every stack on the entity (both sides; the client mirrors the server), in the order they were added. The list is
     * an unmodifiable snapshot: it does not follow later changes, and changing the stacks goes through
     * {@link #addStack} and the vanilla calls. The {@link EffectStack#instance() instances} in it are the live ones;
     * treat them as read-only.
     */
    public static List<EffectStack> stacks(LivingEntity entity) {
        Objects.requireNonNull(entity, "entity");
        return StackHolder.of(entity).effectoverload$stacks().all();
    }

    /** How many stacks of {@code effect} the entity has (0 without the effect). */
    public static int count(LivingEntity entity, MobEffect effect) {
        Objects.requireNonNull(entity, "entity");
        Objects.requireNonNull(effect, "effect");
        return StackHolder.of(entity).effectoverload$stacks().count(effect);
    }

    /**
     * Adds a stack under an explicit key, e.g. one stack per spell cast instead of one per caster. Two calls with the
     * same key refresh one stack (the way vanilla refreshes an effect: only a stronger or longer instance changes it);
     * a null key is the ambient stack. Single-stack effects (and effects without a data file) always use the ambient
     * stack. It is handled like {@code addEffect}: the entity must accept the effect, a new stack can be avoided
     * ({@code effect_overload} avoidance attributes), the duration attributes scale it, and once the effect has
     * {@code max_stacks} stacks a new key refreshes the stack that ends first instead of adding one. Server side only.
     *
     * @param key the stack key, or null for the ambient stack; {@code stack_same_source} does not change it
     * @param sourceEntity the entity passed to the effect callbacks and loader events (not the key), may be null; the
     *     entity behind it ({@link StackRules#owner}) becomes the new stack's {@link EffectStack#owner() owner}
     * @return true if a stack was added or refreshed; false on the client, when the entity cannot be affected, when the
     *     stack was avoided or scaled away, or when an existing stack did not change
     */
    public static boolean addStack(LivingEntity entity, MobEffectInstance instance, @Nullable UUID key,
                                  @Nullable Entity sourceEntity) {
        Objects.requireNonNull(entity, "entity");
        Objects.requireNonNull(instance, "instance");
        if (Compat.clientSide(entity) || !entity.canBeAffected(instance)) return false;
        UUID k = key == null || EffectOverloadSettings.of(entity).singleStack(Compat.effect(instance)) ? null : key;
        UUID owner = k == null || sourceEntity == null ? null : StackRules.owner(sourceEntity).getUUID();
        return StackHolder.of(entity).effectoverload$apply(instance, k, owner, sourceEntity, false);
    }
}
