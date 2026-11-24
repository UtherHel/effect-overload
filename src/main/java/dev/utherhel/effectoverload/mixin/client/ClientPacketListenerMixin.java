package dev.utherhel.effectoverload.mixin.client;

import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.client.ClientDoses;
import dev.utherhel.effectoverload.network.DosePackets;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceLocation;
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On a server with Effect Overload the client takes its effects from Effect Overload's packets only: vanilla's per-effect packets carry
 * one instance per effect and would overwrite the doses. The server sends every player their doses right after
 * vanilla's join packets, so the first Effect Overload packet marks the connection; until then (and on a server without the
 * mod) vanilla's packets are applied as usual. Effect Overload's payloads are read on the network thread (and their buffer
 * released, which vanilla's handler would have done) and applied on the client thread.
 */
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Unique private volatile boolean effectoverload$serverHasEffectOverload;

    @Inject(method = "handleUpdateMobEffect", at = @At("HEAD"), cancellable = true)
    private void effectoverload$dropVanillaUpdate(ClientboundUpdateMobEffectPacket packet, CallbackInfo ci) {
        if (effectoverload$serverHasEffectOverload) ci.cancel();
    }

    @Inject(method = "handleRemoveMobEffect", at = @At("HEAD"), cancellable = true)
    private void effectoverload$dropVanillaRemove(ClientboundRemoveMobEffectPacket packet, CallbackInfo ci) {
        if (effectoverload$serverHasEffectOverload) ci.cancel();
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void effectoverload$doses(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        ResourceLocation type = ((CustomPayloadPacketAccessor) packet).effectoverload$channel();
        if (!type.getNamespace().equals(EffectOverload.MOD_ID)) return;
        if (!type.equals(DosePackets.DOSE) && !type.equals(DosePackets.REMOVED) && !type.equals(DosePackets.ALL)) return;
        ci.cancel();
        effectoverload$serverHasEffectOverload = true;
        FriendlyByteBuf data = packet.getData();
        try {
            ClientDoses.handle(DosePackets.Message.read(type, data));
        } finally {
            data.release();
        }
    }
}
