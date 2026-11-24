package dev.utherhel.dosage.mixin.client;

import dev.utherhel.dosage.Dosage;
import dev.utherhel.dosage.client.ClientDoses;
import dev.utherhel.dosage.network.DosePackets;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On a server with Dosage the client takes its effects from Dosage's packets only: vanilla's per-effect packets carry
 * one instance per effect and would overwrite the doses. The server sends every player their doses right after
 * vanilla's join packets, so the first Dosage packet marks the connection; until then (and on a server without the
 * mod) vanilla's packets are applied as usual. Dosage's payloads are read on the network thread (and their buffer
 * released, which vanilla's handler would have done) and applied on the client thread.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Unique private volatile boolean dosage$serverHasDosage;

    @Inject(method = "handleUpdateMobEffect", at = @At("HEAD"), cancellable = true)
    private void dosage$dropVanillaUpdate(ClientboundUpdateMobEffectPacket packet, CallbackInfo ci) {
        if (dosage$serverHasDosage) ci.cancel();
    }

    @Inject(method = "handleRemoveMobEffect", at = @At("HEAD"), cancellable = true)
    private void dosage$dropVanillaRemove(ClientboundRemoveMobEffectPacket packet, CallbackInfo ci) {
        if (dosage$serverHasDosage) ci.cancel();
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void dosage$doses(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        ResourceLocation type = packet.getIdentifier();
        if (!type.getNamespace().equals(Dosage.MOD_ID)) return;
        if (!type.equals(DosePackets.DOSE) && !type.equals(DosePackets.REMOVED) && !type.equals(DosePackets.ALL)) return;
        ci.cancel();
        dosage$serverHasDosage = true;
        FriendlyByteBuf data = packet.getData();
        try {
            ClientDoses.handle(DosePackets.Message.read(type, data));
        } finally {
            data.release();
        }
    }
}
