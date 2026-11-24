package dev.utherhel.effectsoverhaul.forge.mixin;

import dev.utherhel.effectsoverhaul.effect.ParallelEffectsAccess;
import dev.utherhel.effectsoverhaul.network.EffectPackets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.util.ITeleporter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge-specific re-sync of parallel effects after dimension change. Forge changes the
 * {@code ServerPlayer.changeDimension} signature to {@code (ServerLevel, ITeleporter)},
 * which is why this mixin lives in the Forge module rather than common.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerForgeMixin {

    @Inject(method = "changeDimension(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraftforge/common/util/ITeleporter;)Lnet/minecraft/world/entity/Entity;",
            at = @At("RETURN"),
            remap = false)
    private void effectsoverhaul$resyncAfterDimensionChange(ServerLevel target, ITeleporter teleporter, CallbackInfoReturnable<Entity> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (self.connection == null) return;
        self.connection.send(EffectPackets.syncAll(self.getId(),
                ParallelEffectsAccess.of(self).effectsoverhaul$getHolder().getInstances()));
    }
}
