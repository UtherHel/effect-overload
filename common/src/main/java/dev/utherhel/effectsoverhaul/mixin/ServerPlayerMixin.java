package dev.utherhel.effectsoverhaul.mixin;

import dev.utherhel.effectsoverhaul.effect.ParallelEffectsAccess;
import dev.utherhel.effectsoverhaul.network.EffectPackets;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Suppresses vanilla {@link ClientboundUpdateMobEffectPacket} and
 * {@link ClientboundRemoveMobEffectPacket} dispatch from {@link ServerPlayer}'s
 * {@code onEffectAdded/Updated/Removed} hooks. The parallel pipeline already
 * broadcasts authoritative parallel-effect packets via the LivingEntity mixin,
 * so the legacy single-effect packets would just confuse the client.
 *
 * <p>Note: dimension-change re-sync is handled by platform-specific mixins because
 * Forge changes the {@code changeDimension} signature to take an extra
 * {@code ITeleporter} argument.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    /** Drop vanilla per-effect update/remove packets sent from the {@code onEffect*} hooks. */
    @Redirect(
            method = {
                    "onEffectAdded(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)V",
                    "onEffectUpdated(Lnet/minecraft/world/effect/MobEffectInstance;ZLnet/minecraft/world/entity/Entity;)V",
                    "onEffectRemoved(Lnet/minecraft/world/effect/MobEffectInstance;)V"
            },
            at = @At(value = "INVOKE",
                     target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V")
    )
    private void effectsoverhaul$dropVanillaEffectPackets(ServerGamePacketListenerImpl connection, Packet<?> packet) {
        if (packet instanceof ClientboundUpdateMobEffectPacket || packet instanceof ClientboundRemoveMobEffectPacket) {
            return;
        }
        connection.send(packet);
    }

    /** When mounting a living entity, replace vanilla per-effect bulk send with a parallel sync. */
    @Inject(method = "startRiding", at = @At("RETURN"))
    private void effectsoverhaul$resyncMountedEffects(Entity entity, boolean force, CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue())) return;
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (entity instanceof LivingEntity living) {
            self.connection.send(EffectPackets.syncAll(living.getId(),
                    ParallelEffectsAccess.of(living).effectsoverhaul$getHolder().getInstances()));
        }
    }
}
