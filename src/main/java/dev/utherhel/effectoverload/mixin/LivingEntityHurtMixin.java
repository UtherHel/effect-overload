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
 * Who is hurting / hurt the entity in this tick, for {@code stack_same_source} ({@link HitTracker}), around
 * {@code hurt} (up to 1.21.1; the client's returns false) or {@code hurtServer} (from 1.21.2): from the start of the
 * call to its end the attacker is hurting the entity (effects the loaders' damage events or other mods apply inside it),
 * and after the call returned true the damage was dealt (effects vanilla applies after it: a cave spider, an arrow).
 * The window "inside hurt" is LivingEntity.hurt / hurtServer and Player.hurt / hurtServer ({@code PlayerHurtMixin}: on
 * Forge a player's LivingAttackEvent fires there before super.hurt); mobs that override them call these through
 * {@code super}. Known limit: when another mod cancels the call with an injection after this HEAD, the attacker keeps
 * counting as hitting the entity until the end of the tick.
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
    /*@Inject(method = "hurtServer", at = @At("HEAD"))
    private void effectoverload$enterHurt(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    *///?} else {
    @Inject(method = "hurt", at = @At("HEAD"))
    private void effectoverload$enterHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?}
        HitTracker.enterHurt((LivingEntity) (Object) this, source);
    }

    //? if >=1.21.2 {
    /*@Inject(method = "hurtServer", at = @At("RETURN"))
    private void effectoverload$hurt(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    *///?} else {
    @Inject(method = "hurt", at = @At("RETURN"))
    private void effectoverload$hurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?}
        LivingEntity self = (LivingEntity) (Object) this;
        HitTracker.exitHurt(self, source);
        if (cir.getReturnValueZ()) HitTracker.recordHurt(self, source.getEntity()); // idempotent: Player.hurt records too
    }
}
