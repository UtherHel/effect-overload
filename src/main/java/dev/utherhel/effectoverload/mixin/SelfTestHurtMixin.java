package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.selftest.InsideHurt;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.21.2 {
/*import net.minecraft.server.level.ServerLevel;
*///?}

/**
 * Self-test only (the mixin plugin skips SelfTest* mixins in normal play): an effect applied inside hurt / hurtServer,
 * just before actuallyHurt, where the loaders fire their damage events ({@link InsideHurt}, scene same_source).
 */
@Mixin(LivingEntity.class)
public abstract class SelfTestHurtMixin {
    //? if >=1.21.2 {
    /*@Inject(method = "hurtServer", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)V"))
    private void effect_overload$insideHurt(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    *///?} else {
    @Inject(method = "hurt", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;F)V"))
    private void effect_overload$insideHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?}
        InsideHurt.run((LivingEntity) (Object) this);
    }
}
