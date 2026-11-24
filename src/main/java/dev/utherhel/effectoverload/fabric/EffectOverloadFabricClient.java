package dev.utherhel.effectoverload.fabric;

//? if fabric {
import net.fabricmc.api.ClientModInitializer;

/** From 1.20.2 the dose packets arrive through Fabric API's networking (up to 1.20.1 a client mixin reads them). */
public final class EffectOverloadFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        //? if >=1.20.5 {
        /*net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
            dev.utherhel.effectoverload.network.DosePackets.Payload.TYPE,
            (payload, context) -> dev.utherhel.effectoverload.client.ClientDoses.handle(payload.bytes()));
        *///?} else if >=1.20.2 {
        /*net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
            dev.utherhel.effectoverload.network.DosePackets.CHANNEL,
            (client, handler, buf, sender) -> dev.utherhel.effectoverload.client.ClientDoses.handle(
                dev.utherhel.effectoverload.network.DosePackets.Message.read(buf)));
        *///?}
    }
}
//?}
