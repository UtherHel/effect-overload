package dev.utherhel.effectoverload.stack;

import dev.utherhel.effectoverload.Compat;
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
     * The stack key for {@code effect} applied to {@code target} by {@code source} through {@code addEffect}: null for
     * the ambient stack (no source, or a single-stack effect: set so in its data file, or without a file at all), else
     * {@link #ownerKey} unless {@code stack_same_source} is on for the effect. With it on (server side only):
     *
     * <ul>
     *   <li>an area effect cloud keys its own stack (its UUID): each cloud refreshes the stack it gave, and that stack has
     *   no owner ({@link #stackOwner}), so nothing else its thrower does refreshes it;</li>
     *   <li>a hit gets a new random key, so a new stack: the source's owner hurt {@code target} in this tick, is hurting
     *   it right now, or one of its projectiles is hitting now; once per (owner, effect) and tick
     *   ({@link HitTracker#claimHit}), a second application of the effect with the same hit refreshes like the next case;</li>
     *   <li>anything else (auras, armour sets, spells) gets the key of the latest stack of the effect with the same owner
     *   ({@link EffectStacks#latestBy}), which it refreshes, or the owner's UUID when there is none (the key the mode off
     *   gives: repeated applications without a hit keep refreshing that one stack).</li>
     * </ul>
     */
    @Nullable
    public static UUID key(LivingEntity target, MobEffect effect, @Nullable Entity source) {
        if (source == null) return null;
        EffectOverloadSettings settings = EffectOverloadSettings.of(target);
        if (settings.singleStack(effect)) return null;
        Entity owner = owner(source);
        if (Compat.clientSide(target) || !settings.stackSameSource(effect)) return owner.getUUID();
        if (source instanceof AreaEffectCloud) return source.getUUID();
        if (HitTracker.claimHit(target, source, effect)) return UUID.randomUUID();
        EffectStack latest = StackHolder.of(target).effectoverload$stacks().latestBy(effect, owner.getUUID());
        return latest != null && latest.source() != null ? latest.source() : owner.getUUID();
    }

    /**
     * The key without {@code stack_same_source}: the UUID of whoever is behind the source (the owner of a projectile or
     * an area effect cloud, see {@link #owner}), or null for the ambient stack (no source, or a single-stack effect).
     * {@code forceAddEffect} always uses it, on the server too: the mode is not applied there, the key is always the
     * owner's.
     */
    @Nullable
    public static UUID ownerKey(LivingEntity target, MobEffect effect, @Nullable Entity source) {
        if (source == null || EffectOverloadSettings.of(target).singleStack(effect)) return null;
        return owner(source).getUUID();
    }

    /**
     * The {@link EffectStack#owner() owner} a new stack under {@code key} from {@code source} gets: null for the ambient
     * stack and for the stack an area effect cloud keys by its own UUID ({@code stack_same_source}: only that cloud
     * refreshes it, not an aura or a hit of its thrower), else the UUID of the entity behind the source ({@link #owner}).
     */
    @Nullable
    public static UUID stackOwner(@Nullable Entity source, @Nullable UUID key) {
        if (source == null || key == null) return null;
        if (source instanceof AreaEffectCloud && key.equals(source.getUUID())) return null;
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
