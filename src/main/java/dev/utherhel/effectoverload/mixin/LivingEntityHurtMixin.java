package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.stack.HitTracker;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.21.2 {
/*import net.minecraft.server.level.ServerLevel;
*///?}

/**
 * Remembers who hurt the entity in this tick, for {@code stack_same_source} ({@link HitTracker}). Only damage that was
 * dealt counts: {@code hurt} (up to 1.21.1; the client's returns false) or {@code hurtServer} (from 1.21.2) returning
 * true. Players and mobs that override them call these through {@code super}.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityHurtMixin implements HitTracker.Holder {
    @Unique private HitTracker.Hits effectoverload$hits;

    @Override
    public HitTracker.Hits effectoverload$hits() {
        if (effectoverload$hits == null) effectoverload$hits = new HitTracker.Hits();
        return effectoverload$hits;
    }

    //? if >=1.21.2 {
    /*@Inject(method = "hurtServer", at = @At("RETURN"))
    private void effectoverload$hurt(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    *///?} else {
    @Inject(method = "hurt", at = @At("RETURN"))
    private void effectoverload$hurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?}
        if (cir.getReturnValueZ()) HitTracker.recordHurt((LivingEntity) (Object) this, source.getEntity());
    }
}
