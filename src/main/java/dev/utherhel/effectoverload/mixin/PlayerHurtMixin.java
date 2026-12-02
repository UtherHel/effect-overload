package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.stack.HitTracker;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.21.2 {
/*import net.minecraft.server.level.ServerLevel;
*///?}

/**
 * The window "inside hurt" of {@code stack_same_source} ({@link HitTracker}) for players: Player overrides
 * {@code hurt} (up to 1.21.1) / {@code hurtServer} (from 1.21.2), and on Forge it fires the player's LivingAttackEvent
 * there before its super call, outside {@code LivingEntityHurtMixin}. The super call then adds a second entry, which
 * its own end removes (HitTracker matches the damage source by identity); recordHurt is idempotent, so a dealt blow
 * counts once. ServerPlayer's override only checks invulnerability and PvP before calling this one.
 */
@Mixin(Player.class)
public abstract class PlayerHurtMixin {
    //? if >=1.21.2 {
    /*@Inject(method = "hurtServer", at = @At("HEAD"))
    private void effectoverload$playerEnterHurt(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    *///?} else {
    @Inject(method = "hurt", at = @At("HEAD"))
    private void effectoverload$playerEnterHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?}
        HitTracker.enterHurt((LivingEntity) (Object) this, source);
    }

    //? if >=1.21.2 {
    /*@Inject(method = "hurtServer", at = @At("RETURN"))
    private void effectoverload$playerHurt(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    *///?} else {
    @Inject(method = "hurt", at = @At("RETURN"))
    private void effectoverload$playerHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?}
        LivingEntity self = (LivingEntity) (Object) this;
        HitTracker.exitHurt(self, source);
        if (cir.getReturnValueZ()) HitTracker.recordHurt(self, source.getEntity());
    }
}
