package dev.utherhel.effectoverload.stack;

import dev.utherhel.effectoverload.config.EffectOverloadSettings;
import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
//? if >=1.16 {
import net.minecraft.world.entity.projectile.Projectile;
//?} else {
/*import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
*///?}

/** Which stack an application of an effect belongs to. */
public final class StackRules {
    /** Owners followed at most (an arrow shot by a projectile...), against owner loops. */
    private static final int MAX_OWNERS = 4;

    private StackRules() {
    }

    /**
     * The stack key for {@code effect} applied to {@code target} by {@code source}: the UUID of whoever is behind the
     * source (the owner of a projectile or an area effect cloud, see {@link #owner}), or null for the ambient stack (no
     * source, or a single-stack effect: set so in its data file, or without a file at all).
     */
    @Nullable
    public static UUID key(LivingEntity target, MobEffect effect, @Nullable Entity source) {
        if (source == null || EffectOverloadSettings.of(target).singleStack(effect)) return null;
        return owner(source).getUUID();
    }

    /**
     * The entity behind {@code source}: a projectile's or an area effect cloud's owner (followed through owners that are
     * themselves such objects), or {@code source} itself when it has none (or its owner is not loaded). Vanilla already
     * passes the shooter for arrows and potions, but a lingering cloud applies its effects as itself, so without this
     * every cloud thrown by one player would be a stack of its own.
     */
    public static Entity owner(Entity source) {
        Entity e = source;
        for (int n = 0; n < MAX_OWNERS; n++) {
            Entity o = null;
            //? if >=1.16 {
            if (e instanceof Projectile) o = ((Projectile) e).getOwner();
            //?} else {
            /*if (e instanceof AbstractArrow) o = ((AbstractArrow) e).getOwner();
            else if (e instanceof ThrowableProjectile) o = ((ThrowableProjectile) e).getOwner();
            else if (e instanceof AbstractHurtingProjectile) o = ((AbstractHurtingProjectile) e).owner;
            *///?}
            else if (e instanceof AreaEffectCloud) o = ((AreaEffectCloud) e).getOwner();
            if (o == null || o == e) return e;
            e = o;
        }
        return e;
    }
}
