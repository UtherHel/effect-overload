package dev.utherhel.effectoverload.mixin;

import dev.utherhel.effectoverload.stack.StackHolder;
import dev.utherhel.effectoverload.network.StackPackets;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sends a player their own stacks whenever the client gets a new local player: on joining, on respawning and after a
 * dimension change ({@code sendAllPlayerInfo}, which both loaders' {@code changeDimension} call).
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    //? if >=1.20.2 {
    /*private void effectoverload$joined(Connection connection, ServerPlayer player,
                                       net.minecraft.server.network.CommonListenerCookie cookie, CallbackInfo ci) {
    *///?} else {
    private void effectoverload$joined(Connection connection, ServerPlayer player, CallbackInfo ci) {
    //?}
        effectoverload$sync(player);
    }

    @Inject(method = "respawn", at = @At("RETURN"))
    private void effectoverload$respawned(CallbackInfoReturnable<ServerPlayer> cir) {
        effectoverload$sync(cir.getReturnValue());
    }

    @Inject(method = "sendAllPlayerInfo", at = @At("TAIL"))
    private void effectoverload$playerInfo(ServerPlayer player, CallbackInfo ci) {
        effectoverload$sync(player);
    }

    private static void effectoverload$sync(ServerPlayer player) {
        if (player != null && player.connection != null) {
            player.connection.send(StackPackets.all(player, StackHolder.of(player).effectoverload$stacks().all()));
        }
    }
}
