package dev.utherhel.effectsoverhaul.mixin.client;

import dev.utherhel.effectsoverhaul.EffectsOverhaul;
import dev.utherhel.effectsoverhaul.client.ClientEffectHandler;
import dev.utherhel.effectsoverhaul.network.EffectPackets;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts vanilla mob-effect packets on the client (and silently drops them, since
 * the parallel system replaces them) and routes our own custom payloads to the
 * {@link ClientEffectHandler}.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    /** Drop vanilla update-effect packets — parallel pipeline owns the state. */
    @Inject(method = "handleUpdateMobEffect", at = @At("HEAD"), cancellable = true)
    private void effectsoverhaul$cancelVanillaUpdate(ClientboundUpdateMobEffectPacket packet, CallbackInfo ci) {
        ci.cancel();
    }

    /** Drop vanilla remove-effect packets — parallel pipeline owns the state. */
    @Inject(method = "handleRemoveMobEffect", at = @At("HEAD"), cancellable = true)
    private void effectsoverhaul$cancelVanillaRemove(ClientboundRemoveMobEffectPacket packet, CallbackInfo ci) {
        ci.cancel();
    }

    /** Route parallel-effect custom payloads to the client-side handler. */
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void effectsoverhaul$routeCustomPayload(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        ResourceLocation id = packet.getIdentifier();
        if (id.getNamespace().equals(EffectsOverhaul.MOD_ID)) {
            FriendlyByteBuf data = packet.getData();
            ClientPacketListener self = (ClientPacketListener) (Object) this;
            if (id.equals(EffectsOverhaul.PACKET_ADD_EFFECT)) {
                ClientEffectHandler.handleAddOrUpdate(self, EffectPackets.readAddOrUpdate(data), false);
            } else if (id.equals(EffectsOverhaul.PACKET_UPDATE_EFFECT)) {
                ClientEffectHandler.handleAddOrUpdate(self, EffectPackets.readAddOrUpdate(data), true);
            } else if (id.equals(EffectsOverhaul.PACKET_REMOVE_EFFECT)) {
                ClientEffectHandler.handleRemove(self, EffectPackets.readRemove(data));
            } else if (id.equals(EffectsOverhaul.PACKET_SYNC_ALL)) {
                ClientEffectHandler.handleSyncAll(self, EffectPackets.readSyncAll(data));
            } else {
                return;
            }
            ci.cancel();
        }
    }
}
