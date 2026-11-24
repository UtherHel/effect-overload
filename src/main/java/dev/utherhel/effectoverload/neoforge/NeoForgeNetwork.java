package dev.utherhel.effectoverload.neoforge;

//? if neoforge && <1.20.5 {
/*import dev.utherhel.effectoverload.EffectOverload;
import dev.utherhel.effectoverload.client.ClientDoses;
import dev.utherhel.effectoverload.network.DosePackets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;

// NeoForge 20.4: the dose channel, optional so vanilla clients and servers still connect.
final class NeoForgeNetwork {
    private NeoForgeNetwork() {
    }

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlerEvent event) -> event.registrar(EffectOverload.MOD_ID).optional()
            .play(DosePackets.CHANNEL, DosePackets.Payload::new,
                handler -> handler.client((payload, context) -> ClientDoses.handle(payload.bytes()))));
    }
}
*///?}

//? if neoforge && >=1.20.5 {
/*import dev.utherhel.effectoverload.client.ClientDoses;
import dev.utherhel.effectoverload.network.DosePackets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

// NeoForge 20.5+: the dose channel, optional so vanilla clients and servers still connect.
final class NeoForgeNetwork {
    private NeoForgeNetwork() {
    }

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").optional()
            .playToClient(DosePackets.Payload.TYPE, DosePackets.Payload.CODEC,
                (payload, context) -> ClientDoses.handle(payload.bytes())));
    }
}
*///?}
