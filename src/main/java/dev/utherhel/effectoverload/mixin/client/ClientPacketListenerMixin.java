package dev.utherhel.effectoverload.mixin.client;

import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import dev.utherhel.effectoverload.client.ClientStacks;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if <1.20.2 {
import dev.utherhel.effectoverload.network.StackPackets;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
//?}

/**
 * On a server with Effect Overload the client takes its effects from the mod's packets only: vanilla's per-effect
 * packets carry one instance per effect and would overwrite the stacks. The server sends every player their stacks right
 * after vanilla's join packets, so the first stack packet marks the connection ({@link ClientStacks}); until then, and on
 * a server without the mod, vanilla's packets are applied as usual.
 *
 * <p>Up to 1.20.1 the stack packets are plain custom payloads read here (on the network thread; the copy of the buffer
 * vanilla's handler would have released is released here). From 1.20.2 the loader's networking API delivers them.
 */
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleUpdateMobEffect", at = @At("HEAD"), cancellable = true)
    private void effectoverload$dropVanillaUpdate(ClientboundUpdateMobEffectPacket packet, CallbackInfo ci) {
        if (ClientStacks.serverHasMod(this)) ci.cancel();
    }

    @Inject(method = "handleRemoveMobEffect", at = @At("HEAD"), cancellable = true)
    private void effectoverload$dropVanillaRemove(ClientboundRemoveMobEffectPacket packet, CallbackInfo ci) {
        if (ClientStacks.serverHasMod(this)) ci.cancel();
    }

    //? if <1.20.2 {
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void effectoverload$stacks(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        ResourceLocation channel = ((CustomPayloadPacketAccessor) packet).effectoverload$channel();
        if (!channel.equals(StackPackets.CHANNEL)) return;
        ci.cancel();
        FriendlyByteBuf data = packet.getData();
        try {
            StackPackets.Message message = StackPackets.Message.tryRead(data);
            if (message != null) ClientStacks.handle(message);
        } finally {
            data.release();
        }
    }
    //?}
}
