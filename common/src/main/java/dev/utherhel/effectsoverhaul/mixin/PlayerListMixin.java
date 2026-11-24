package dev.utherhel.effectsoverhaul.mixin;

import dev.utherhel.effectsoverhaul.effect.ParallelEffectsAccess;
import dev.utherhel.effectsoverhaul.network.EffectPackets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sends the parallel-effects bulk sync to a player as soon as they finish joining.
 * The vanilla per-effect packets that {@code placeNewPlayer} dispatches are silently
 * dropped on the client (see {@link ClientPacketListenerMixin}).
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {

    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void effectsoverhaul$syncOnJoin(Connection connection, ServerPlayer player, CallbackInfo ci) {
        player.connection.send(EffectPackets.syncAll(player.getId(),
                ParallelEffectsAccess.of(player).effectsoverhaul$getHolder().getInstances()));
    }
}
