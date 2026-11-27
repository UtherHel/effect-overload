package dev.utherhel.effectoverload.stack;

import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Which stack an application of an effect belongs to. */
public final class StackRules {
    private StackRules() {
    }

    /**
     * The stack key for {@code effect} applied to {@code target} by {@code source}: the source's UUID, or null for the
     * ambient stack (no source, or a single-stack effect: set so in its data file, or without a file at all).
     */
    @Nullable
    public static UUID key(LivingEntity target, MobEffect effect, @Nullable Entity source) {
        if (source == null || EffectOverloadSettings.of(target).singleStack(effect)) return null;
        return source.getUUID();
    }
}
