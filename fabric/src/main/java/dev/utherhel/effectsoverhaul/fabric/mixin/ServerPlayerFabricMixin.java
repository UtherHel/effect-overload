package dev.utherhel.effectsoverhaul.fabric.mixin;

import dev.utherhel.effectsoverhaul.effect.ParallelEffectsAccess;
import dev.utherhel.effectsoverhaul.network.EffectPackets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fabric-specific re-sync of parallel effects after dimension change. Fabric keeps the
 * vanilla {@code ServerPlayer.changeDimension(ServerLevel)} signature.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerFabricMixin {

    @Inject(method = "changeDimension(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;",
            at = @At("RETURN"))
    private void effectsoverhaul$resyncAfterDimensionChange(ServerLevel target, CallbackInfoReturnable<Entity> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (self.connection == null) return;
        self.connection.send(EffectPackets.syncAll(self.getId(),
                ParallelEffectsAccess.of(self).effectsoverhaul$getHolder().getInstances()));
    }
}
