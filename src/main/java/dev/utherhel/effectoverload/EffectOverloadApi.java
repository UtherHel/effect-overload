package dev.utherhel.effectoverload;

import dev.utherhel.effectoverload.stack.EffectStack;
import dev.utherhel.effectoverload.stack.StackHolder;
import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import java.util.List;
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
 */
public final class EffectOverloadApi {
    private EffectOverloadApi() {
    }

    /** Every stack on the entity (both sides; the client mirrors the server). */
    public static List<EffectStack> stacks(LivingEntity entity) {
        return StackHolder.of(entity).effectoverload$stacks().all();
    }

    public static int count(LivingEntity entity, MobEffect effect) {
        return StackHolder.of(entity).effectoverload$stacks().count(effect);
    }

    /**
     * Adds a stack under an explicit key, e.g. one stack per spell cast instead of one per caster. Two calls with the
     * same key refresh one stack; a null key is the ambient stack. Single-stack effects (and effects without a data file) always use the
     * ambient stack. Server side only.
     */
    public static boolean addStack(LivingEntity entity, MobEffectInstance instance, @Nullable UUID key,
                                  @Nullable Entity sourceEntity) {
        if (Compat.clientSide(entity) || !entity.canBeAffected(instance)) return false;
        UUID k = key == null || EffectOverloadSettings.of(entity).singleStack(Compat.effect(instance)) ? null : key;
        return StackHolder.of(entity).effectoverload$apply(instance, k, sourceEntity, false);
    }
}
