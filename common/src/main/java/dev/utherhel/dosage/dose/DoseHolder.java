package dev.utherhel.dosage.dose;

import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Mixed into {@link LivingEntity}; use {@link #of(LivingEntity)}. */
public interface DoseHolder {
    Doses dosage$doses();

    /**
     * Adds a dose keyed by {@code source} (null = the ambient dose): a new dose, or a vanilla-style refresh of the dose
     * this source already has. Runs the avoidance roll and the duration attributes unless {@code force}.
     */
    boolean dosage$apply(MobEffectInstance instance, @Nullable UUID source, @Nullable Entity sourceEntity, boolean force);

    /** Removes the doses matching {@code filter} with the remove callbacks (Forge: each may be vetoed by an event). */
    boolean dosage$removeIf(Predicate<MobEffectInstance> filter);

    /** Client: a dose arrived from the server (new or updated). */
    void dosage$receive(Dose dose);

    /** Client: the server removed a dose. */
    void dosage$forget(UUID doseId);

    /** Client: the full set of doses arrived from the server. */
    void dosage$receiveAll(Iterable<Dose> doses);

    static DoseHolder of(LivingEntity entity) {
        return (DoseHolder) entity;
    }
}
