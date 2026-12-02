package dev.utherhel.effectoverload.mixin;

//? if <1.20.5 {
import dev.utherhel.effectoverload.stack.HitTracker;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Up to 1.20.4 (no hitTargetOrDeflectSelf yet): a splash potion applies its effects in its own onHit, after the super
// call that ProjectileMixin marks, so the whole override is marked as the potion's hit for stack_same_source.
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionMixin {
    @Inject(method = "onHit", at = @At("HEAD"))
    private void effectoverload$enterHit(HitResult hit, CallbackInfo ci) {
        HitTracker.enterHit((Projectile) (Object) this);
    }

    @Inject(method = "onHit", at = @At("RETURN"))
    private void effectoverload$exitHit(HitResult hit, CallbackInfo ci) {
        HitTracker.exitHit((Projectile) (Object) this);
    }
}
//?}
