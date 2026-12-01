package dev.utherhel.effectoverload.neoforge;

//? if neoforge && <1.20.5 {
/*import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.client.ClientStacks;
import dev.utherhel.effectoverload.network.StackPackets;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;

// NeoForge 20.4: the stack channel, optional (a missing mod shows up as a registry mismatch instead).
final class NeoForgeNetwork {
    private NeoForgeNetwork() {
    }

    static void register(IEventBus modBus) {
        // registrar() takes the namespace here, the protocol version is versioned()
        modBus.addListener((RegisterPayloadHandlerEvent event) -> event.registrar(EffectOverload.MOD_ID)
            .versioned(StackPackets.PROTOCOL).optional()
            .play(StackPackets.CHANNEL, StackPackets.Payload::new,
                handler -> handler.client((payload, context) -> ClientStacks.handle(payload.bytes()))));
    }

    static boolean canSend(ServerPlayer player) {
        return player.connection.isConnected(StackPackets.CHANNEL);
    }
}
*///?}

//? if neoforge && >=1.20.5 {
/*import dev.utherhel.effectoverload.client.ClientStacks;
import dev.utherhel.effectoverload.network.StackPackets;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

// NeoForge 20.5+: the stack channel, optional (a missing mod shows up as a registry mismatch instead).
final class NeoForgeNetwork {
    private NeoForgeNetwork() {
    }

    static void register(IEventBus modBus) {
        // registrar() takes the protocol version
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(StackPackets.PROTOCOL).optional()
            .playToClient(StackPackets.Payload.TYPE, StackPackets.Payload.CODEC,
                (payload, context) -> ClientStacks.handle(payload.bytes())));
    }

    static boolean canSend(ServerPlayer player) {
        return player.connection.hasChannel(StackPackets.Payload.TYPE);
    }
}
*///?}
