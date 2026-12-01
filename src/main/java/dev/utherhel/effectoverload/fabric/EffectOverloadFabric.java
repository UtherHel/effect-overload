package dev.utherhel.effectoverload.fabric;

//? if fabric {
import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.platform.EffectOverloadPlatform;
import java.nio.file.Path;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class EffectOverloadFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        EffectOverload.init(new EffectOverloadPlatform() {
            @Override
            public Path configDir() {
                return FabricLoader.getInstance().getConfigDir();
            }

            //? if >=1.20.2 <1.20.5 {
            /*// Fabric API 1.20.2 - 1.20.4 hands a receiver only its own payload objects: a vanilla packet carrying the mod's
            // Payload never reaches it on an in-memory connection (single player, the LAN host), where nothing is encoded
            @Override
            public net.minecraft.network.protocol.Packet<?> stackPacket(net.minecraft.network.FriendlyByteBuf buf) {
                return net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.createS2CPacket(
                    dev.utherhel.effectoverload.network.StackPackets.CHANNEL, buf);
            }
            *///?}

            //? if >=1.20.5 {
            /*@Override
            public boolean canReceiveStacks(net.minecraft.server.level.ServerPlayer player) {
                return net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player,
                    dev.utherhel.effectoverload.network.StackPackets.Payload.TYPE);
            }
            *///?} else if >=1.20.2 {
            /*@Override
            public boolean canReceiveStacks(net.minecraft.server.level.ServerPlayer player) {
                return net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player,
                    dev.utherhel.effectoverload.network.StackPackets.CHANNEL);
            }
            *///?}
        });
        EffectOverload.registerContent();
        //? if >=26.1 {
        /*net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(
            dev.utherhel.effectoverload.network.StackPackets.Payload.TYPE, dev.utherhel.effectoverload.network.StackPackets.Payload.CODEC);
        *///?} else if >=1.20.5 {
        /*net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(
            dev.utherhel.effectoverload.network.StackPackets.Payload.TYPE, dev.utherhel.effectoverload.network.StackPackets.Payload.CODEC);
        *///?}
    }
}
//?}
