package dev.utherhel.effectoverload.selftest;

import dev.utherhel.effectoverload.stack.HitTracker;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * An effect applied from inside a damage call, the way the loaders' damage events (Forge LivingHurtEvent, NeoForge
 * LivingIncomingDamageEvent, Fabric ALLOW_DAMAGE) and other mods' mixins apply theirs: {@code SelfTestHurtMixin} calls
 * {@link #run} in hurt / hurtServer just before actuallyHurt, and once {@link #arm}ed for a target it applies the effect
 * there, with the attacker as the source. Applied in self-test runs only (the mixin plugin skips SelfTest* mixins).
 */
public final class InsideHurt {
    private static LivingEntity target;
    private static Entity attacker;
    private static MobEffectInstance effect;
    /** The armed effect was applied; HitTracker.isHit as seen while it was. */
    static boolean ran, hitSeen;

    private InsideHurt() {
    }

    static void arm(LivingEntity t, Entity a, MobEffectInstance e) {
        target = t;
        attacker = a;
        effect = e;
        ran = false;
        hitSeen = false;
    }

    public static void run(LivingEntity self) {
        if (effect == null || self != target) return;
        MobEffectInstance e = effect;
        Entity a = attacker;
        effect = null;
        target = null;
        attacker = null;
        ran = true;
        hitSeen = HitTracker.isHit(self, a);
        TestCompat.addEffect(self, e, a);
    }
}
