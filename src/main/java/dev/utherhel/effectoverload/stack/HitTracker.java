package dev.utherhel.effectoverload.stack;

import dev.utherhel.effectoverload.Compat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Server side: whether an application of an effect comes with a hit, for {@code stack_same_source}
 * ({@link StackRules#key}). Three signals, all by the owner of the source ({@link StackRules#owner}) and only for the
 * current server tick:
 *
 * <ul>
 *   <li>the owner hurt the entity ({@link #recordHurt}, after {@code hurt} / {@code hurtServer} returned true): a cave
 *   spider's bite, a wither skeleton's blow, a tipped arrow, a wither skull;</li>
 *   <li>the owner is hurting the entity right now ({@link #enterHurt} / {@link #exitHurt} around {@code Player.hurt} /
 *   {@code Player.hurtServer} and {@code LivingEntity.hurt} / {@code LivingEntity.hurtServer}; a player's Forge
 *   {@code LivingAttackEvent} fires in {@code Player.hurt} before its super call): effects applied from inside the
 *   damage call, by the loaders' damage events (Forge
 *   {@code LivingAttackEvent} / {@code LivingHurtEvent} / {@code LivingDamageEvent}, NeoForge
 *   {@code LivingIncomingDamageEvent} / {@code LivingDamageEvent}, Fabric {@code ServerLivingEntityEvents}) or by other
 *   mods' mixins, whether the damage is dealt in the end or not;</li>
 *   <li>one of the owner's projectiles is hitting something right now ({@link #enterHit} / {@link #exitHit} around
 *   {@code Projectile.onHit}, from 1.20.5 also around {@code hitTargetOrDeflectSelf}, up to 1.20.4 around the splash
 *   potion's own {@code onHit}): splash potions, which hurt nothing.</li>
 * </ul>
 *
 * A hit counts once per (owner, effect) and target in a tick ({@link #claimHit}): one projectile hit is one entry, also
 * when its onHit runs inside hitTargetOrDeflectSelf or a splash potion's own onHit. The first application of an effect
 * with the hit starts a new stack, a second one of the same effect in that tick (an aura on the tick of the blow, the
 * same effect twice in one arrow or splash potion) refreshes the owner's latest stack instead. A projectile's hit keeps
 * its own claims, so two projectiles of one owner hitting in the same tick are two hits.
 *
 * <p>The tick is the server's tick counter (it also runs while {@code /tick freeze} stops the game time). A damage call
 * or a projectile hit that never reaches its end (an exception, or another mod cancelling {@code hurt} after its
 * start) leaves its entry behind: it only counts in the tick it started in, and the end of an enclosing call removes it.
 * Known limit: when another mod cancels {@code hurt} / {@code hurtServer} with an injection after our HEAD, the
 * attacker keeps counting as hitting the entity until the end of that tick.
 */
public final class HitTracker {
    /** The projectile hits under way on this thread, innermost first. */
    private static final ThreadLocal<ArrayDeque<ProjectileHit>> HITS = ThreadLocal.withInitial(ArrayDeque::new);
    /** The damage calls with an attacker under way on this thread, innermost first. */
    private static final ThreadLocal<ArrayDeque<Hurting>> HURTING = ThreadLocal.withInitial(ArrayDeque::new);

    private HitTracker() {
    }

    /** Mixed into {@link LivingEntity}: who hurt it in the last tick it was hurt in. */
    public interface Holder {
        Hits effectoverload$hits();
    }

    /** The owners that hurt one entity in one tick (usually one), and the effects each has claimed a new stack of. */
    public static final class Hits {
        private int tick = -1;
        private final List<UUID> owners = new ArrayList<>(2);
        private final Map<UUID, Set<MobEffect>> claimed = new HashMap<>(2);

        public Hits() {
        }

        private void at(int now) {
            if (tick == now) return;
            tick = now;
            owners.clear();
            claimed.clear();
        }

        private boolean claim(UUID owner, MobEffect effect) {
            return claimed.computeIfAbsent(owner, k -> new HashSet<>(2)).add(effect);
        }
    }

    private static final class ProjectileHit {
        final Projectile projectile;
        final UUID owner;
        final int tick;
        /** How many nested starts of the same hit share this entry (onHit inside hitTargetOrDeflectSelf). */
        int depth;
        /** The effects that started a new stack on each target during this hit (a splash potion hits several). */
        final Map<LivingEntity, Set<MobEffect>> claimed = new IdentityHashMap<>(2);

        ProjectileHit(Projectile projectile, UUID owner, int tick) {
            this.projectile = projectile;
            this.owner = owner;
            this.tick = tick;
        }
    }

    private static final class Hurting {
        final LivingEntity target;
        /** The damage source of the call, by identity: Player.hurt and the LivingEntity.hurt it calls share it. */
        final DamageSource source;
        final UUID owner;
        final int tick;

        Hurting(LivingEntity target, DamageSource source, UUID owner, int tick) {
            this.target = target;
            this.source = source;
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
        hits.at(now);
        UUID owner = StackRules.owner(attacker).getUUID();
        if (!hits.owners.contains(owner)) hits.owners.add(owner);
    }

    /**
     * The entity of {@code source} (none: nothing to mark) starts hurting {@code target}: called at the start of
     * {@code hurt} / {@code hurtServer} of Player and LivingEntity, pair with {@link #exitHurt}. Player.hurt calling
     * LivingEntity.hurt makes two entries; each end removes its own.
     */
    public static void enterHurt(LivingEntity target, DamageSource source) {
        Entity attacker = source.getEntity();
        if (attacker == null) return;
        int now = tick(target);
        if (now < 0) return;
        ArrayDeque<Hurting> calls = HURTING.get();
        dropStale(calls, h -> h.tick != now);
        calls.push(new Hurting(target, source, StackRules.owner(attacker).getUUID(), now));
    }

    /**
     * The damage call {@link #enterHurt} started is over: its entry (the innermost one with this target and this very
     * damage source) goes, with any entry above it that a call nested in it left behind. Nothing happens when there is
     * no entry for it (no attacker, or the start was skipped).
     */
    public static void exitHurt(LivingEntity target, DamageSource source) {
        if (source.getEntity() == null || tick(target) < 0) return;
        popThrough(HURTING.get(), h -> h.target == target && h.source == source);
    }

    /**
     * A projectile starts hitting something; pair with {@link #exitHit}. A start nested in the same projectile's hit
     * (onHit inside hitTargetOrDeflectSelf, Projectile.onHit inside a splash potion's onHit) joins that hit's entry.
     */
    public static void enterHit(Projectile projectile) {
        int now = tick(projectile);
        if (now < 0) return;
        ArrayDeque<ProjectileHit> hits = HITS.get();
        dropStale(hits, h -> h.tick != now);
        ProjectileHit top = hits.peekFirst();
        if (top != null && top.projectile == projectile) {
            top.depth++;
            return;
        }
        hits.push(new ProjectileHit(projectile, StackRules.owner(projectile).getUUID(), now));
    }

    /**
     * The hit {@link #enterHit} started for {@code projectile} is over: the entries above its own that a hit nested in
     * it left behind (an exception) go, and its own entry goes at the end of its outermost start. Nothing happens when
     * the projectile has no entry.
     */
    public static void exitHit(Projectile projectile) {
        if (tick(projectile) < 0) return;
        ArrayDeque<ProjectileHit> hits = HITS.get();
        for (ProjectileHit h : hits) {
            if (h.projectile != projectile) continue;
            while (hits.peekFirst() != h) hits.pop();
            if (h.depth > 0) h.depth--;
            else hits.pop();
            return;
        }
    }

    /**
     * Whether whoever is behind {@code source} hurt {@code target} in this tick, is hurting it now, or one of its
     * projectiles is hitting something now. Always false on the client and without a source. Claims nothing: see
     * {@link #claimHit}.
     */
    public static boolean isHit(LivingEntity target, @Nullable Entity source) {
        if (source == null) return false;
        int now = tick(target);
        if (now < 0) return false;
        UUID owner = StackRules.owner(source).getUUID();
        return hurt(target, owner, now) || projectileHit(owner, now) != null;
    }

    /**
     * {@link #isHit}, once per (owner, effect) and target: true only for the first {@code effect} the hit of
     * {@code source}'s owner brings to {@code target} in this tick, the application that starts a new stack. Later calls
     * for the same effect in the tick get false (the application refreshes the owner's latest stack). A damage hit has
     * one claim per target and tick whatever signal it comes from (inside {@code hurt}, after it, or a projectile that
     * hurt); a projectile that hurts nothing has its own claim per target.
     *
     * <p>The claim is spent when this is asked, before the stack is applied: if the application then fails (the effect
     * is avoided, the entity cannot be affected, a loader event vetoes it), a second application of that effect in the
     * same tick still only refreshes.
     */
    public static boolean claimHit(LivingEntity target, @Nullable Entity source, MobEffect effect) {
        if (source == null) return false;
        int now = tick(target);
        if (now < 0) return false;
        UUID owner = StackRules.owner(source).getUUID();
        if (hurt(target, owner, now)) {
            Hits hits = ((Holder) target).effectoverload$hits();
            hits.at(now);
            return hits.claim(owner, effect);
        }
        ProjectileHit p = projectileHit(owner, now);
        return p != null && p.claimed.computeIfAbsent(target, k -> new HashSet<>(2)).add(effect);
    }

    // the owner hurt the target in this tick (hurt returned true), or is inside a damage call on it
    private static boolean hurt(LivingEntity target, UUID owner, int now) {
        Hits hits = ((Holder) target).effectoverload$hits();
        if (hits.tick == now && hits.owners.contains(owner)) return true;
        for (Hurting h : HURTING.get()) {
            if (h.tick == now && h.target == target && h.owner.equals(owner)) return true;
        }
        return false;
    }

    // the innermost hit of this tick by one of the owner's projectiles, or null
    @Nullable
    private static ProjectileHit projectileHit(UUID owner, int now) {
        for (ProjectileHit h : HITS.get()) {
            if (h.tick == now && h.owner.equals(owner)) return h;
        }
        return null;
    }

    // entries of an earlier tick were left by calls that never ended: they are the oldest ones, at the bottom
    private static <T> void dropStale(ArrayDeque<T> deque, Predicate<T> stale) {
        while (!deque.isEmpty() && stale.test(deque.peekLast())) deque.pollLast();
    }

    // pops entries down to the innermost one that is the caller's, that one included; nothing if there is none
    private static <T> void popThrough(ArrayDeque<T> deque, Predicate<T> mine) {
        for (T e : deque) {
            if (mine.test(e)) {
                while (!mine.test(deque.pop())) {
                    // an entry a nested call left behind
                }
                return;
            }
        }
    }

    /** The server's tick counter, or -1 on the client. */
    private static int tick(Entity entity) {
        Level level = Compat.level(entity);
        return level instanceof ServerLevel ? ((ServerLevel) level).getServer().getTickCount() : -1;
    }
}
