package dev.utherhel.effectoverload.dose;

import dev.utherhel.effectoverload.EffectOverload;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/** Which dose an application of an effect belongs to. */
public final class DoseRules {
    /**
     * Effects that never take more than one dose: every source refreshes the same dose, as in vanilla. For effects whose
     * level is all that matters (Night Vision, Invisibility, Water Breathing, ...) and the raid/village markers.
     */
    public static final TagKey<MobEffect> SINGLE_DOSE = TagKey.create(Registries.MOB_EFFECT, EffectOverload.id("single_dose"));

    private DoseRules() {
    }

    /** The dose key for {@code effect} applied by {@code source}: the source's UUID, or null for the ambient dose. */
    @Nullable
    public static UUID key(MobEffect effect, @Nullable Entity source) {
        if (source == null || singleDose(effect)) return null;
        return source.getUUID();
    }

    public static boolean singleDose(MobEffect effect) {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect).is(SINGLE_DOSE);
    }
}
