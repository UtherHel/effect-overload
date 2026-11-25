package dev.utherhel.effectoverload.dose;

import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Which dose an application of an effect belongs to. */
public final class DoseRules {
    private DoseRules() {
    }

    /**
     * The dose key for {@code effect} applied to {@code target} by {@code source}: the source's UUID, or null for the
     * ambient dose (no source, or an effect in {@code #effect_overload:single_dose}).
     */
    @Nullable
    public static UUID key(LivingEntity target, MobEffect effect, @Nullable Entity source) {
        if (source == null || EffectOverloadSettings.of(target).singleDose(effect)) return null;
        return source.getUUID();
    }
}
