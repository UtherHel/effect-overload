package dev.utherhel.effectoverload.selftest;

import dev.utherhel.effectoverload.stack.HitTracker;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
//? if >=1.21.11 {
/*import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
*///?} else {
import net.minecraft.world.entity.projectile.Snowball;
//?}

/**
 * A snowball that applies an effect when it hits something living, with its shooter as the source, the way splash
 * potions and tipped arrows pass theirs. {@link #strike} runs vanilla's Projectile.onHit for a hit on the target, which
 * calls {@link #onHitEntity}: the whole hit without the flight and the collision search, so no entity in the world and
 * nothing left to chance. Snowball(EntityType, Level), setOwner(Entity), onHit(HitResult) and onHitEntity are the same
 * from 1.20 to 26.3 (checked with javap); the class moved to projectile.throwableitemprojectile in 1.21.11 and its
 * EntityType constant to EntityTypes in 26.2.
 */
final class TestBolt extends Snowball {
    private final MobEffectInstance effect;
    /** HitTracker.isHit for the target and the shooter while the effect was applied. */
    boolean hitSeen;

    TestBolt(Level level, LivingEntity owner, MobEffectInstance effect) {
        //? if >=26.2 {
        /*super(net.minecraft.world.entity.EntityTypes.SNOWBALL, level);
        *///?} else {
        super(net.minecraft.world.entity.EntityType.SNOWBALL, level);
        //?}
        this.effect = effect;
        setOwner(owner);
        setPos(owner.getX(), owner.getY() + 1.0D, owner.getZ());
    }

    void strike(Entity target) {
        onHit(new EntityHitResult(target));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(hit.getEntity() instanceof LivingEntity)) return;
        LivingEntity target = (LivingEntity) hit.getEntity();
        hitSeen = HitTracker.isHit(target, getOwner());
        TestCompat.addEffect(target, effect, getOwner());
    }
}
