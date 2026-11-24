package dev.utherhel.effectoverload.dose;

import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Mixed into {@link LivingEntity}; use {@link #of(LivingEntity)}. */
public interface DoseHolder {
    Doses effectoverload$doses();

    /**
     * Adds a dose keyed by {@code source} (null = the ambient dose): a new dose, or a vanilla-style refresh of the dose
     * this source already has. Runs the avoidance roll and the duration attributes unless {@code force}.
     */
    boolean effectoverload$apply(MobEffectInstance instance, @Nullable UUID source, @Nullable Entity sourceEntity, boolean force);

    /** Removes the doses matching {@code filter} with the remove callbacks (Forge: each may be vetoed by an event). */
    boolean effectoverload$removeIf(Predicate<MobEffectInstance> filter);

    /** Like {@link #effectoverload$removeIf} but without asking the loader; the filter does that itself (cures). */
    boolean effectoverload$removeMatching(Predicate<MobEffectInstance> filter);

    /** Client: a dose arrived from the server (new or updated). */
    void effectoverload$receive(Dose dose);

    /** Client: the server removed a dose. */
    void effectoverload$forget(UUID doseId);

    /** Client: the full set of doses arrived from the server. */
    void effectoverload$receiveAll(Iterable<Dose> doses);

    static DoseHolder of(LivingEntity entity) {
        return (DoseHolder) entity;
    }
}
