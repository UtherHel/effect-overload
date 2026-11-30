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
