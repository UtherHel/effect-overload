package dev.utherhel.effectoverload.forge;

//? if forge && >=1.20.2 {
/*import dev.utherhel.effectoverload.client.ClientStacks;
import dev.utherhel.effectoverload.network.StackPackets;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.EventNetworkChannel;
import net.minecraftforge.network.NetworkDirection;

// Forge 1.20.2+: the stack channel, optional (a missing mod shows up as a registry mismatch instead). Forge does not encode a
// vanilla custom payload it does not know, so the server builds the packets through this channel too.
final class ForgeNetwork {
    private static EventNetworkChannel channel;

    private ForgeNetwork() {
    }

    static void register() {
        channel = ChannelBuilder.named(StackPackets.CHANNEL).optional().eventNetworkChannel();
        channel.addListener((CustomPayloadEvent event) -> {
            FriendlyByteBuf buf = event.getPayload();
            if (buf == null || !event.getSource().isClientSide()) return;
            StackPackets.Message message = StackPackets.Message.read(buf);
            event.getSource().enqueueWork(() -> ClientStacks.handle(message));
            event.getSource().setPacketHandled(true);
        });
    }

    static Packet<?> packet(FriendlyByteBuf buf) {
        //? if >=1.20.5 {
        /^return NetworkDirection.PLAY_TO_CLIENT.buildPacket(channel, buf);
        ^///?} else {
        return NetworkDirection.PLAY_TO_CLIENT.buildPacket(buf, StackPackets.CHANNEL).getThis();
        //?}
    }
}
*///?}
