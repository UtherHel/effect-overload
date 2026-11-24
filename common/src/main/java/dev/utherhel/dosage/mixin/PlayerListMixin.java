package dev.utherhel.dosage.mixin;

import dev.utherhel.dosage.dose.DoseHolder;
import dev.utherhel.dosage.network.DosePackets;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sends a player their own doses whenever the client gets a new local player: on joining, on respawning and after a
 * dimension change ({@code sendAllPlayerInfo}, which both loaders' {@code changeDimension} call).
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void dosage$joined(Connection connection, ServerPlayer player, CallbackInfo ci) {
        dosage$sync(player);
    }

    @Inject(method = "respawn", at = @At("RETURN"))
    private void dosage$respawned(CallbackInfoReturnable<ServerPlayer> cir) {
        dosage$sync(cir.getReturnValue());
    }

    @Inject(method = "sendAllPlayerInfo", at = @At("TAIL"))
    private void dosage$playerInfo(ServerPlayer player, CallbackInfo ci) {
        dosage$sync(player);
    }

    private static void dosage$sync(ServerPlayer player) {
        if (player != null && player.connection != null) {
            player.connection.send(DosePackets.all(player, DoseHolder.of(player).dosage$doses().all()));
        }
    }
}
