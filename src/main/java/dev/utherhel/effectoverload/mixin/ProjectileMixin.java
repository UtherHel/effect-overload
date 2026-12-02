package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.stack.HitTracker;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.20.5 {
/*import net.minecraft.world.entity.projectile.ProjectileDeflection;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

/**
 * Marks a projectile's hit for {@code stack_same_source} ({@link HitTracker#enterHit}). Projectile.onHit itself, and
 * from 1.20.5 hitTargetOrDeflectSelf, through which every vanilla projectile reaches onHit: that one also covers what
 * an override of onHit does after its super call (a splash potion's effects). Up to 1.20.4 the splash potion gets its
 * own mixin ({@code ThrownPotionMixin}).
 */
@Mixin(Projectile.class)
public abstract class ProjectileMixin {
    @Inject(method = "onHit", at = @At("HEAD"))
    private void effectoverload$enterHit(HitResult hit, CallbackInfo ci) {
        HitTracker.enterHit((Projectile) (Object) this);
    }

    @Inject(method = "onHit", at = @At("RETURN"))
    private void effectoverload$exitHit(HitResult hit, CallbackInfo ci) {
        HitTracker.exitHit((Projectile) (Object) this);
    }

    //? if >=1.20.5 {
    /*@Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"))
    private void effectoverload$enterHitOrDeflect(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> cir) {
        HitTracker.enterHit((Projectile) (Object) this);
    }

    @Inject(method = "hitTargetOrDeflectSelf", at = @At("RETURN"))
    private void effectoverload$exitHitOrDeflect(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> cir) {
        HitTracker.exitHit((Projectile) (Object) this);
    }
    *///?}
}
