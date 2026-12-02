package dev.utherhel.effectoverload.stack;

import dev.utherhel.effectoverload.Compat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Server side: whether an application of an effect comes with a hit, for {@code stack_same_source}
 * ({@link StackRules#key}). Two signals, both by the owner of the source ({@link StackRules#owner}) and only for the
 * current server tick:
 *
 * <ul>
 *   <li>the owner hurt the entity ({@link #recordHurt}, after {@code hurt} / {@code hurtServer} returned true): a cave
 *   spider's bite, a wither skeleton's blow, a tipped arrow, a wither skull;</li>
 *   <li>one of the owner's projectiles is hitting something right now ({@link #enterHit} / {@link #exitHit} around
 *   {@code Projectile.onHit}, from 1.20.5 also around {@code hitTargetOrDeflectSelf}, up to 1.20.4 around the splash
 *   potion's own {@code onHit}): splash potions, which hurt nothing.</li>
 * </ul>
 *
 * The tick is the server's tick counter (it also runs while {@code /tick freeze} stops the game time). A projectile hit
 * that ends in an exception leaves its entry behind: it only counts in the tick it started in.
 */
public final class HitTracker {
    /** The projectile hits under way on this thread, innermost first. */
    private static final ThreadLocal<ArrayDeque<ProjectileHit>> HITS = ThreadLocal.withInitial(ArrayDeque::new);

    private HitTracker() {
    }

    /** Mixed into {@link LivingEntity}: who hurt it in the last tick it was hurt in. */
    public interface Holder {
        Hits effectoverload$hits();
    }

    /** The owners that hurt one entity in one tick (usually one). */
    public static final class Hits {
        private int tick = -1;
        private final List<UUID> owners = new ArrayList<>(2);

        public Hits() {
        }
    }

    private static final class ProjectileHit {
        final UUID owner;
        final int tick;

        ProjectileHit(UUID owner, int tick) {
            this.owner = owner;
            this.tick = tick;
        }
    }

    /** {@code target} took damage from {@code attacker} (the damage source's entity; null: none). */
    public static void recordHurt(LivingEntity target, @Nullable Entity attacker) {
        if (attacker == null) return;
        int now = tick(target);
        if (now < 0) return;
        Hits hits = ((Holder) target).effectoverload$hits();
        if (hits.tick != now) {
            hits.tick = now;
            hits.owners.clear();
        }
        UUID owner = StackRules.owner(attacker).getUUID();
        if (!hits.owners.contains(owner)) hits.owners.add(owner);
    }

    /** A projectile starts hitting something; pair with {@link #exitHit}. */
    public static void enterHit(Projectile projectile) {
        int now = tick(projectile);
        if (now < 0) return;
        ArrayDeque<ProjectileHit> hits = HITS.get();
        // entries of an earlier tick were left by a hit that threw: they are the oldest ones
        while (!hits.isEmpty() && hits.peekLast().tick != now) hits.pollLast();
        hits.push(new ProjectileHit(StackRules.owner(projectile).getUUID(), now));
    }

    /** The hit {@link #enterHit} started for {@code projectile} is over. */
    public static void exitHit(Projectile projectile) {
        if (tick(projectile) < 0) return;
        HITS.get().poll();
    }

    /**
     * Whether whoever is behind {@code source} hurt {@code target} in this tick, or one of its projectiles is hitting
     * something now. Always false on the client and without a source.
     */
    public static boolean isHit(LivingEntity target, @Nullable Entity source) {
        if (source == null) return false;
        int now = tick(target);
        if (now < 0) return false;
        UUID owner = StackRules.owner(source).getUUID();
        Hits hits = ((Holder) target).effectoverload$hits();
        if (hits.tick == now && hits.owners.contains(owner)) return true;
        for (ProjectileHit h : HITS.get()) {
            if (h.tick == now && h.owner.equals(owner)) return true;
        }
        return false;
    }

    /** The server's tick counter, or -1 on the client. */
    private static int tick(Entity entity) {
        Level level = Compat.level(entity);
        return level instanceof ServerLevel ? ((ServerLevel) level).getServer().getTickCount() : -1;
    }
}
