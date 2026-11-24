package dev.utherhel.effectsoverhaul.mixin;

import dev.utherhel.effectsoverhaul.effect.ParallelEffectsAccess;
import dev.utherhel.effectsoverhaul.network.EffectPackets;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * When a {@link ServerEntity} starts being tracked by a player, push the full parallel
 * effects state to that player so they don't see a stale view.
 */
@Mixin(ServerEntity.class)
public abstract class ServerEntityMixin {

    @Inject(method = "addPairing", at = @At("RETURN"))
    private void effectsoverhaul$pushParallelStateOnPair(ServerPlayer player, CallbackInfo ci) {
        Entity entity = ((ServerEntityAccessor) this).effectsoverhaul$entity();
        if (entity instanceof LivingEntity living) {
            player.connection.send(EffectPackets.syncAll(living.getId(),
                    ParallelEffectsAccess.of(living).effectsoverhaul$getHolder().getInstances()));
        }
    }
}
