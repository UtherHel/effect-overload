package dev.utherhel.dosage;

import dev.utherhel.dosage.dose.Dose;
import dev.utherhel.dosage.dose.DoseHolder;
import dev.utherhel.dosage.dose.DoseRules;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * For other mods and scripts. Plain vanilla calls already work with doses: {@code addEffect(instance, source)} adds or
 * refreshes the source's dose, {@code getActiveEffects()} lists every dose, {@code getEffect} returns the strongest,
 * {@code removeEffect} removes every dose of the effect.
 */
public final class DosageApi {
    private DosageApi() {
    }

    /** Every dose on the entity (both sides; the client mirrors the server). */
    public static List<Dose> doses(LivingEntity entity) {
        return DoseHolder.of(entity).dosage$doses().all();
    }

    public static int count(LivingEntity entity, MobEffect effect) {
        return DoseHolder.of(entity).dosage$doses().count(effect);
    }

    /**
     * Adds a dose under an explicit key, e.g. one dose per spell cast instead of one per caster. Two calls with the
     * same key refresh one dose; a null key is the ambient dose. Effects tagged {@code #dosage:single_dose} always use the
     * ambient dose. Server side only.
     */
    public static boolean addDose(LivingEntity entity, MobEffectInstance instance, @Nullable UUID key,
                                  @Nullable Entity sourceEntity) {
        if (entity.level().isClientSide || !entity.canBeAffected(instance)) return false;
        UUID k = key == null || DoseRules.singleDose(instance.getEffect()) ? null : key;
        return DoseHolder.of(entity).dosage$apply(instance, k, sourceEntity, false);
    }
}
