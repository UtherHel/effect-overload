package dev.utherhel.effectoverload.selftest;

import java.util.Collections;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
//? if >=1.21.11 {
/*import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
*///?} else if >=1.21.5 {
/*import net.minecraft.world.entity.projectile.ThrownSplashPotion;
*///?} else {
import net.minecraft.world.entity.projectile.ThrownPotion;
//?}
//? if >=1.20.5 {
/*import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.PotionContents;
*///?} else {
import net.minecraft.world.item.alchemy.PotionUtils;
//?}

/**
 * A real splash potion of {@code owner} with one custom effect, thrown at nothing: {@link #strike} runs vanilla's hit on
 * a target, so the potion splashes every living entity within its 4 blocks with the owner as the effect source, the
 * way a thrown one does (keep other entities away). The class is ThrownPotion up to 1.21.4 and ThrownSplashPotion from
 * 1.21.5 (projectile.throwableitemprojectile from 1.21.11); the item stack goes through the constructor from 1.21.2
 * and the effect into PotionUtils up to 1.20.4, the potion_contents component from 1.20.5 (checked with javap).
 * strike calls hitTargetOrDeflectSelf from 1.20.5, as a flying projectile does, and onHit before. With
 * {@link #alsoOnHitEntity} set it also applies that effect to the target from inside Projectile.onHit (onHitEntity),
 * before the splash: one hit applying an effect twice.
 */
//? if >=1.21.5 {
/*final class TestSplash extends ThrownSplashPotion {
*///?} else {
final class TestSplash extends ThrownPotion {
//?}
    /** Applied to the entity hit from onHitEntity, with the owner as the source; null: nothing. */
    MobEffectInstance alsoOnHitEntity;

    TestSplash(LivingEntity owner, MobEffectInstance effect, Entity at) {
        //? if >=1.21.2 {
        /*super(owner.level(), owner, item(effect));
        *///?} else {
        super(owner.level(), owner);
        setItem(item(effect));
        //?}
        setPos(at.getX(), at.getY() + 0.5D, at.getZ());
    }

    private static ItemStack item(MobEffectInstance effect) {
        ItemStack stack = new ItemStack(Items.SPLASH_POTION);
        //? if >=1.20.5 {
        /*stack.set(DataComponents.POTION_CONTENTS, PotionContents.EMPTY.withEffectAdded(effect));
        *///?} else {
        PotionUtils.setCustomEffects(stack, Collections.singletonList(effect));
        //?}
        return stack;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (alsoOnHitEntity != null && hit.getEntity() instanceof LivingEntity) {
            TestCompat.addEffect((LivingEntity) hit.getEntity(), alsoOnHitEntity, getOwner());
        }
    }

    void strike(Entity target) {
        //? if >=1.20.5 {
        /*hitTargetOrDeflectSelf(new EntityHitResult(target));
        *///?} else {
        onHit(new EntityHitResult(target));
        //?}
    }
}
