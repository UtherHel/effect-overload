package dev.utherhel.effectoverload.fabric;

//? if fabric {
import net.fabricmc.api.ClientModInitializer;

/** From 1.20.2 the stack packets arrive through Fabric API's networking (up to 1.20.1 a client mixin reads them). */
public final class EffectOverloadFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        //? if >=1.20.5 {
        /*net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
            dev.utherhel.effectoverload.network.StackPackets.Payload.TYPE,
            (payload, context) -> dev.utherhel.effectoverload.client.ClientStacks.handle(payload.bytes()));
        *///?} else if >=1.20.2 {
        /*net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
            dev.utherhel.effectoverload.network.StackPackets.CHANNEL,
            (client, handler, buf, sender) -> {
                dev.utherhel.effectoverload.network.StackPackets.Message message =
                    dev.utherhel.effectoverload.network.StackPackets.Message.tryRead(buf);
                if (message != null) dev.utherhel.effectoverload.client.ClientStacks.handle(message);
            });
        *///?}
    }
}
//?}
